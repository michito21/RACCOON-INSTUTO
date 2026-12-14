import { getSesion } from '../../seguridad/api/sesionApi'

export const INFRA_QUERY_KEY = ['core', 'infraestructura'] as const
export type ClaseInfra = 'edificio' | 'nivel' | 'ambiente' | 'tipo'
export type EstadoInfra = 'ACTIVO' | 'INACTIVO' | 'MANTENIMIENTO'
export interface RecursoInfra { clase: ClaseInfra; ruta: string; padre?: number; porLocal?: boolean }
export interface RegistroInfra {
  id: number; codigo: string; nombre: string; descripcion: string | null; estado: EstadoInfra
  orden: number | null; idTipoAmbiente: number | null; aforoMaximo: number | null; capacidadAcademica: number | null
  esAutomatico: boolean; idNivel?: number; nombreTipo?: string; ubicacion?: string
  fechaCreacion: string; fechaActualizacion: string; creadoPor: number; actualizadoPor: number
}
export type DatosInfra = { nombre: string; descripcion: string | null; codigo?: string; orden?: number; idTipoAmbiente?: number; aforoMaximo?: number | null; capacidadAcademica?: number | null; idNivel?: number | null }
export type OperacionInfra = { tipo: 'crear'; datos: DatosInfra } | { tipo: 'editar'; id: number; datos: DatosInfra } | { tipo: 'estado'; id: number; estado: EstadoInfra } | { tipo: 'eliminar'; id: number }
const BASE = '/api/v1/core'
const ids = { edificio: 'idEdificio', nivel: 'idNivel', ambiente: 'idAmbiente', tipo: 'idTipoAmbiente' } as const
const padres = { edificio: 'idLocal', nivel: 'idEdificio', ambiente: 'idNivel' } as const
function id(v: unknown): number {
  if (typeof v !== 'number' || !Number.isSafeInteger(v) || v < 1) throw new Error('Identificador no válido.')
  return v
}
export const tiposInfra: RecursoInfra = { clase: 'tipo', ruta: `${BASE}/tipos-ambiente` }
export function edificiosInfra(sede: number, local: number): RecursoInfra {
  return { clase: 'edificio', ruta: `${BASE}/sedes/${id(sede)}/locales/${id(local)}/edificios`, padre: local }
}
export function ambientesLocalInfra(sede: number, local: number): RecursoInfra {
  return { clase: 'ambiente', ruta: `${BASE}/sedes/${id(sede)}/locales/${id(local)}/ambientes`, porLocal: true, padre: local }
}
export function hijosInfra(r: RecursoInfra, padre: number): RecursoInfra | null {
  if (r.clase === 'edificio') return { clase: 'nivel', ruta: `${r.ruta}/${id(padre)}/niveles`, padre }
  if (r.clase === 'nivel') return { clase: 'ambiente', ruta: `${r.ruta}/${id(padre)}/ambientes`, padre }
  return null
}
export const infraKey = (r: RecursoInfra) => [...INFRA_QUERY_KEY, r.ruta] as const
function objeto(v: unknown): Record<string, unknown> {
  if (!v || typeof v !== 'object' || Array.isArray(v)) throw new Error('Respuesta de infraestructura no válida.')
  return v as Record<string, unknown>
}
function texto(v: unknown): string {
  if (typeof v !== 'string' || !v.trim()) throw new Error('Datos de infraestructura incompletos.')
  return v
}
function entero(v: unknown): number {
  if (typeof v !== 'number' || !Number.isInteger(v) || v < -2147483648 || v > 2147483647) throw new Error('Número entero fuera de rango.')
  return v
}
function opcional(v: unknown): number | null { return v == null ? null : entero(v) }
export function interpretarInfra(v: unknown, r: RecursoInfra): RegistroInfra {
  if (r.porLocal) {
    const contexto = objeto(v), ambiente = objeto(contexto.ambiente)
    const nivel = id(ambiente.idNivel)
    id(contexto.idEdificio)
    if (typeof contexto.esAutomatico !== 'boolean') throw new Error('Ubicación de ambiente no válida.')
    const nombreEdificio = texto(contexto.nombreEdificio), nombreNivel = texto(contexto.nombreNivel)
    return { ...interpretarInfra(ambiente, { clase: 'ambiente', ruta: r.ruta, padre: nivel }),
      esAutomatico: contexto.esAutomatico, idNivel: nivel, nombreTipo: texto(contexto.nombreTipo),
      ubicacion: contexto.esAutomatico ? 'Sin ubicación interna especificada' : `${nombreEdificio} / ${nombreNivel}` }
  }
  const d = objeto(v), c = r.clase
  if (c !== 'tipo' && id(d[padres[c]]) !== r.padre) throw new Error('Pertenencia de infraestructura no válida.')
  let estado: EstadoInfra
  if (c === 'ambiente') {
    if (d.estado !== 'ACTIVO' && d.estado !== 'INACTIVO' && d.estado !== 'MANTENIMIENTO') throw new Error('Estado de ambiente no válido.')
    estado = d.estado
  } else {
    if (typeof d.activo !== 'boolean') throw new Error('Estado de infraestructura no válido.')
    estado = d.activo ? 'ACTIVO' : 'INACTIVO'
  }
  const aforoMaximo = c === 'ambiente' ? opcional(d.aforoMaximo) : null
  const capacidadAcademica = c === 'ambiente' ? opcional(d.capacidadAcademica) : null
  if ((aforoMaximo !== null && aforoMaximo <= 0) || (capacidadAcademica !== null && capacidadAcademica < 0) || (aforoMaximo !== null && capacidadAcademica !== null && capacidadAcademica > aforoMaximo)) throw new Error('Capacidades no válidas.')
  if ((c === 'edificio' || c === 'nivel') && typeof d.esAutomatico !== 'boolean') throw new Error('Ubicación de infraestructura no válida.')
  return { esAutomatico: d.esAutomatico === true, id: id(d[ids[c]]), codigo: texto(d.codigo), nombre: texto(d.nombre), descripcion: d.descripcion == null ? null : texto(d.descripcion), estado,
    orden: c === 'nivel' ? entero(d.orden) : null, idTipoAmbiente: c === 'ambiente' ? id(d.idTipoAmbiente) : null, aforoMaximo, capacidadAcademica,
    fechaCreacion: texto(d.fechaCreacion), fechaActualizacion: texto(d.fechaActualizacion), creadoPor: id(d.creadoPor), actualizadoPor: id(d.actualizadoPor) }
}
export class ConflictoInfra extends Error {
  constructor() { super('El servidor rechazó la operación por una regla de integridad.'); this.name = 'ConflictoInfra' }
}
async function solicitar(url: string, init: RequestInit = {}): Promise<unknown> {
  let r: Response
  try { r = await fetch(url, { credentials: 'same-origin', cache: 'no-store', ...init }) }
  catch (e) { if (init.signal?.aborted) throw e; throw new Error('No se confirmó la operación. Actualiza el listado antes de reintentar.') }
  if (!r.ok) {
    switch (r.status) {
      case 400: throw new Error('Revisa los datos y formatos ingresados.')
      case 401: throw new Error('La sesión ha finalizado. Inicia sesión nuevamente.')
      case 403: throw new Error('No tienes autorización o la sesión de seguridad no es válida.')
      case 404: throw new Error('El registro o su entidad padre ya no están disponibles.')
      case 409: throw new ConflictoInfra()
      default: throw new Error(`No se confirmó la operación (HTTP ${r.status}).`)
    }
  }
  return r.status === 204 ? null : r.json()
}
export async function getInfra(r: RecursoInfra, signal?: AbortSignal): Promise<RegistroInfra[]> {
  const datos = await solicitar(r.ruta, { signal, headers: { Accept: 'application/json' } })
  if (!Array.isArray(datos)) throw new Error('Listado de infraestructura no válido.')
  return datos.map(d => interpretarInfra(d, r))
}
export async function modificarInfra(r: RecursoInfra, o: OperacionInfra): Promise<RegistroInfra | null> {
  const s = await getSesion()
  if (!s?.autorizado || !s.csrfToken) throw new Error('Se requiere una sesión administrativa válida.')
  const ruta = o.tipo === 'crear' ? r.ruta : `${r.ruta}/${id(o.id)}${o.tipo === 'estado' ? '/estado' : ''}`
  const datos = o.tipo === 'crear' || o.tipo === 'editar' ? o.datos : o.tipo === 'estado' ? (r.clase === 'ambiente' ? { estado: o.estado } : { activo: o.estado === 'ACTIVO' }) : undefined
  const resultado = await solicitar(ruta, { method: o.tipo === 'crear' ? 'POST' : o.tipo === 'eliminar' ? 'DELETE' : 'PUT', headers: { Accept: 'application/json', 'Content-Type': 'application/json', 'X-CSRF-TOKEN': s.csrfToken }, ...(datos === undefined ? {} : { body: JSON.stringify(datos) }) })
  if (o.tipo === 'eliminar') { if (resultado !== null) throw new Error('No se confirmó la eliminación.'); return null }
  const registro = interpretarInfra(resultado, r)
  if (o.tipo !== 'crear' && registro.id !== o.id) throw new Error('Respuesta de operación no válida.')
  return registro
}
