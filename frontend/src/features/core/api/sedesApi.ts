import { getSesion } from '../../seguridad/api/sesionApi'

const BASE = '/api/v1/core/sedes'
export const SEDES_QUERY_KEY = ['core', 'sedes'] as const
export const camposOpcionales = ['divisionAdministrativa1', 'divisionAdministrativa2', 'localidad', 'direccion', 'codigoPostal', 'sistemaCodigoUbicacion', 'codigoUbicacion', 'telefono', 'correo'] as const
export type CampoOpcional = typeof camposOpcionales[number]
export type DatosSede = { codigo: string; nombre: string; pais: string; latitud: number | null; longitud: number | null } & Record<CampoOpcional, string | null>
export type DatosSedeEntrada = Pick<DatosSede, 'nombre' | 'pais' | 'localidad'>
export interface Sede {
  idSede: number; idInstitucion: number; datos: DatosSede; principal: boolean; activo: boolean
  fechaCreacion: string; fechaActualizacion: string; creadoPor: number; actualizadoPor: number
}
export type OperacionSede = { tipo: 'crear'; datos: DatosSedeEntrada }
  | { tipo: 'editar'; id: number; datos: DatosSedeEntrada }
  | { tipo: 'estado'; id: number; activo: boolean }
  | { tipo: 'principal'; id: number }

function objeto(v: unknown): Record<string, unknown> {
  if (!v || typeof v !== 'object' || Array.isArray(v)) throw new Error('Respuesta de sedes no válida.')
  return v as Record<string, unknown>
}
function id(v: unknown): number {
  if (typeof v !== 'number' || !Number.isSafeInteger(v) || v < 1) throw new Error('Identificador de sede no válido.')
  return v
}
function texto(v: unknown): string {
  if (typeof v !== 'string' || !v.trim()) throw new Error('Datos de sede incompletos.')
  return v
}
function opcional(v: unknown): string | null {
  return v == null ? null : texto(v)
}
function coordenada(v: unknown, limite: number): number | null {
  if (v == null) return null
  if (typeof v !== 'number' || !Number.isFinite(v) || Math.abs(v) > limite) throw new Error('Coordenada no válida.')
  return v
}
export function interpretarSede(v: unknown): Sede {
  const s = objeto(v), d = objeto(s.datos)
  if (typeof s.principal !== 'boolean' || typeof s.activo !== 'boolean' || (s.principal && !s.activo)) throw new Error('Estado de sede no válido.')
  const datos = { codigo: texto(d.codigo), nombre: texto(d.nombre), pais: texto(d.pais), latitud: coordenada(d.latitud, 90), longitud: coordenada(d.longitud, 180) } as DatosSede
  for (const campo of camposOpcionales) datos[campo] = opcional(d[campo])
  return { idSede: id(s.idSede), idInstitucion: id(s.idInstitucion), datos, principal: s.principal, activo: s.activo,
    fechaCreacion: texto(s.fechaCreacion), fechaActualizacion: texto(s.fechaActualizacion), creadoPor: id(s.creadoPor), actualizadoPor: id(s.actualizadoPor) }
}
async function solicitar(ruta: string, init: RequestInit = {}): Promise<unknown> {
  let r: Response
  try { r = await fetch(BASE + ruta, { credentials: 'same-origin', cache: 'no-store', ...init }) }
  catch (e) {
    if (init.signal?.aborted) throw e
    throw new Error(init.method ? 'No se confirmó la operación. Actualiza el listado antes de reintentar.' : 'No se pudo conectar con el servidor.')
  }
  if (!r.ok) {
    switch (r.status) {
      case 400: throw new Error('Revisa los datos de la sede y sus formatos.')
      case 401: throw new Error('La sesión ha finalizado. Inicia sesión nuevamente.')
      case 403: throw new Error('No tienes autorización o la sesión de seguridad no es válida.')
      case 404: throw new Error('La sede ya no está disponible. Actualiza el listado.')
      case 409: throw new Error('Conflicto: revisa el código, el estado de la sede y la configuración institucional.')
      default: throw new Error(`No se confirmó la operación (HTTP ${r.status}). Actualiza el listado antes de reintentar.`)
    }
  }
  if (r.status === 204) return null
  return r.json()
}
export async function getSedes(signal?: AbortSignal): Promise<Sede[]> {
  const r = await solicitar('', { signal, headers: { Accept: 'application/json' } })
  if (!Array.isArray(r)) throw new Error('Listado de sedes no válido.')
  return r.map(interpretarSede)
}
export async function modificarSede(o: OperacionSede): Promise<Sede> {
  const s = await getSesion()
  if (!s?.autorizado || !s.csrfToken) throw new Error('Se requiere una sesión administrativa válida.')
  const ruta = o.tipo === 'crear' ? '' : `/${id(o.id)}${o.tipo === 'estado' ? '/estado' : o.tipo === 'principal' ? '/principal' : ''}`
  const datos = o.tipo === 'crear' || o.tipo === 'editar' ? o.datos : o.tipo === 'estado' ? { activo: o.activo } : undefined
  const r = await solicitar(ruta, { method: o.tipo === 'crear' ? 'POST' : 'PUT',
    headers: { Accept: 'application/json', 'Content-Type': 'application/json', 'X-CSRF-TOKEN': s.csrfToken },
    ...(datos === undefined ? {} : { body: JSON.stringify(datos) }) })
  return interpretarSede(r)
}

export async function eliminarSede(idSede: number): Promise<void> {
  const s = await getSesion()
  if (!s?.autorizado || !s.csrfToken) throw new Error('Se requiere una sesión administrativa válida.')
  const r = await solicitar(`/${id(idSede)}`, { method: 'DELETE', headers: { 'X-CSRF-TOKEN': s.csrfToken } })
  if (r !== null) throw new Error('No se confirmó la eliminación. Actualiza el listado antes de reintentar.')
}

export interface OpcionUbigeo { codigo: string; nombre: string }
export const UBIGEO_QUERY_KEY = ['core', 'sedes', 'ubigeo-pe'] as const
export async function getUbigeos(signal?: AbortSignal): Promise<OpcionUbigeo[]> {
  const r = await solicitar('/ubigeo', { signal, headers: { Accept: 'application/json' } })
  if (!Array.isArray(r) || !r.length) throw new Error('Catálogo territorial no válido.')
  return r.map(v => {
    const o = objeto(v), codigo = texto(o.codigo), nombre = texto(o.nombre)
    if (!/^[0-9]{6}$/.test(codigo)) throw new Error('Código territorial no válido.')
    return { codigo, nombre }
  })
}
