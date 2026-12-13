import { getSesion } from '../../seguridad/api/sesionApi'

export const LOCALES_QUERY_KEY = ['core', 'locales'] as const
export const localesKey = (sede: number) => [...LOCALES_QUERY_KEY, sede] as const
export const camposTextoOpcional = ['divisionAdministrativa1', 'divisionAdministrativa2', 'referencia', 'codigoPostal', 'sistemaCodigoUbicacion', 'codigoUbicacion', 'telefono', 'correo'] as const
export type DatosLocal = { nombre: string; pais: string; localidad: string; distrito: string; direccion: string; latitud: number | null; longitud: number | null } & Record<typeof camposTextoOpcional[number], string | null>
export interface Local { idLocal: number; idSede: number; codigo: string; datos: DatosLocal; activo: boolean; fechaCreacion: string; fechaActualizacion: string; creadoPor: number; actualizadoPor: number }
export type OperacionLocal = { tipo: 'crear'; datos: DatosLocal } | { tipo: 'editar'; id: number; datos: DatosLocal } | { tipo: 'estado'; id: number; activo: boolean } | { tipo: 'eliminar'; id: number }
function objeto(v: unknown): Record<string, unknown> {
  if (!v || typeof v !== 'object' || Array.isArray(v)) throw new Error('Respuesta de locales no válida.')
  return v as Record<string, unknown>
}
function id(v: unknown): number {
  if (typeof v !== 'number' || !Number.isSafeInteger(v) || v < 1) throw new Error('Identificador no válido.')
  return v
}
function texto(v: unknown): string {
  if (typeof v !== 'string' || !v.trim()) throw new Error('Datos del local incompletos.')
  return v
}
function coordenada(v: unknown, limite: number): number | null {
  if (v == null) return null
  if (typeof v !== 'number' || !Number.isFinite(v) || Math.abs(v) > limite) throw new Error('Coordenada no válida.')
  return v
}
export function interpretarLocal(v: unknown, sede: number): Local {
  const l = objeto(v), d = objeto(l.datos)
  if (id(l.idSede) !== sede || typeof l.activo !== 'boolean') throw new Error('Estado o pertenencia del local no válidos.')
  const datos = { nombre: texto(d.nombre), pais: texto(d.pais), localidad: texto(d.localidad), distrito: texto(d.distrito), direccion: texto(d.direccion), latitud: coordenada(d.latitud, 90), longitud: coordenada(d.longitud, 180) } as DatosLocal
  for (const campo of camposTextoOpcional) datos[campo] = d[campo] == null ? null : texto(d[campo])
  return { idLocal: id(l.idLocal), idSede: sede, codigo: texto(l.codigo), datos, activo: l.activo, fechaCreacion: texto(l.fechaCreacion), fechaActualizacion: texto(l.fechaActualizacion), creadoPor: id(l.creadoPor), actualizadoPor: id(l.actualizadoPor) }
}
async function solicitar(sede: number, ruta: string, init: RequestInit = {}): Promise<unknown> {
  let r: Response
  try { r = await fetch(`/api/v1/core/sedes/${id(sede)}/locales${ruta}`, { credentials: 'same-origin', cache: 'no-store', ...init }) }
  catch (e) { if (init.signal?.aborted) throw e; throw new Error('No se confirmó la consulta u operación. Actualiza el listado antes de reintentar.') }
  if (!r.ok) {
    switch (r.status) {
      case 400: throw new Error('Revisa los datos y formatos del local.')
      case 401: throw new Error('La sesión ha finalizado. Inicia sesión nuevamente.')
      case 403: throw new Error('No tienes autorización o la sesión de seguridad no es válida.')
      case 404: throw new Error('La sede o el local ya no están disponibles.')
      case 409: throw new Error('Conflicto: revisa el estado del local y de su sede.')
      default: throw new Error(`No se confirmó la operación (HTTP ${r.status}).`)
    }
  }
  return r.status === 204 ? null : r.json()
}
export async function getLocales(sede: number, signal?: AbortSignal): Promise<Local[]> {
  const r = await solicitar(sede, '', { signal, headers: { Accept: 'application/json' } })
  if (!Array.isArray(r)) throw new Error('Listado de locales no válido.')
  return r.map(x => interpretarLocal(x, sede))
}
export async function modificarLocal(sede: number, o: OperacionLocal): Promise<Local | null> {
  const s = await getSesion()
  if (!s?.autorizado || !s.csrfToken) throw new Error('Se requiere una sesión administrativa válida.')
  const ruta = o.tipo === 'crear' ? '' : `/${id(o.id)}${o.tipo === 'estado' ? '/estado' : ''}`
  const datos = o.tipo === 'crear' || o.tipo === 'editar' ? o.datos : o.tipo === 'estado' ? { activo: o.activo } : undefined
  const r = await solicitar(sede, ruta, { method: o.tipo === 'crear' ? 'POST' : o.tipo === 'eliminar' ? 'DELETE' : 'PUT', headers: { Accept: 'application/json', 'Content-Type': 'application/json', 'X-CSRF-TOKEN': s.csrfToken }, ...(datos === undefined ? {} : { body: JSON.stringify(datos) }) })
  if (o.tipo === 'eliminar') { if (r !== null) throw new Error('No se confirmó la eliminación.'); return null }
  return interpretarLocal(r, sede)
}
