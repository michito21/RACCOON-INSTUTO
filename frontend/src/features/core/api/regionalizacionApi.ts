import { getSesion } from '../../seguridad/api/sesionApi'

const BASE = '/api/v1/core/regionalizacion'
export const REGIONALIZACION_QUERY_KEY = ['core', 'regionalizacion'] as const
export const CATALOGOS_REGIONALES_QUERY_KEY = ['core', 'catalogos-regionales'] as const
export type FormatoFecha = 'dd/MM/yyyy' | 'MM/dd/yyyy' | 'yyyy-MM-dd'
export type FormatoHora = 12 | 24
export interface DatosRegionalizacion {
  pais: string
  locale: string
  moneda: string
  zonaHoraria: string
  formatoFecha: FormatoFecha
  formatoHora: FormatoHora
}
export interface OpcionRegional { codigo: string; nombre: string }
export interface CatalogosRegionales {
  paises: OpcionRegional[]
  locales: OpcionRegional[]
  monedas: OpcionRegional[]
  zonasHorarias: string[]
  formatosFecha: FormatoFecha[]
  formatosHora: FormatoHora[]
}
const esFecha = (v: unknown): v is FormatoFecha => v === 'dd/MM/yyyy' || v === 'MM/dd/yyyy' || v === 'yyyy-MM-dd'
const esHora = (v: unknown): v is FormatoHora => v === 12 || v === 24
function objeto(v: unknown): Record<string, unknown> {
  if (typeof v !== 'object' || v === null || Array.isArray(v)) throw new Error('Respuesta regional no válida.')
  return v as Record<string, unknown>
}
function lista<T>(v: unknown, comprobar: (x: unknown) => x is T): T[] {
  if (!Array.isArray(v) || !v.length || !v.every(comprobar)) throw new Error('Catálogo regional incompleto.')
  return v
}
function esOpcion(v: unknown): v is OpcionRegional {
  if (typeof v !== 'object' || v === null) return false
  const o = v as Record<string, unknown>
  return typeof o.codigo === 'string' && !!o.codigo && typeof o.nombre === 'string'
}
const esTexto = (v: unknown): v is string => typeof v === 'string' && !!v
export function interpretarDatos(v: unknown): DatosRegionalizacion {
  const { pais, locale, moneda, zonaHoraria, formatoFecha, formatoHora } = objeto(v)
  if (!esTexto(pais) || !esTexto(locale) || !esTexto(moneda) || !esTexto(zonaHoraria) || !esFecha(formatoFecha) || !esHora(formatoHora)) {
    throw new Error('Preferencias regionales incompletas o no válidas.')
  }
  return { pais, locale, moneda, zonaHoraria, formatoFecha, formatoHora }
}
export function interpretarCatalogos(v: unknown): CatalogosRegionales {
  const d = objeto(v)
  return {
    paises: lista(d.paises, esOpcion), locales: lista(d.locales, esOpcion), monedas: lista(d.monedas, esOpcion),
    zonasHorarias: lista(d.zonasHorarias, esTexto), formatosFecha: lista(d.formatosFecha, esFecha), formatosHora: lista(d.formatosHora, esHora),
  }
}
export function regionalizacionValida(d: DatosRegionalizacion, c: CatalogosRegionales): boolean {
  return c.paises.some(o => o.codigo === d.pais) && c.locales.some(o => o.codigo === d.locale)
    && c.monedas.some(o => o.codigo === d.moneda) && c.zonasHorarias.includes(d.zonaHoraria)
    && c.formatosFecha.includes(d.formatoFecha) && c.formatosHora.includes(d.formatoHora)
}
async function solicitar(url: string, init: RequestInit = {}): Promise<Response> {
  let r: Response
  try { r = await fetch(url, { credentials: 'same-origin', cache: 'no-store', ...init }) }
  catch (e) {
    if (init.signal?.aborted) throw e
    throw new Error(init.method === 'PUT' ? 'No se confirmó el guardado. Consulta de nuevo antes de reintentar.' : 'No se pudo conectar con el servidor.')
  }
  if (r.ok) return r
  switch (r.status) {
    case 400: throw new Error('Revisa los valores regionales seleccionados.')
    case 401: throw new Error('La sesión ha finalizado. Inicia sesión nuevamente.')
    case 403: throw new Error('No tienes autorización o la sesión de seguridad no es válida.')
    case 409: throw new Error('Primero configura la institución o revisa su estado.')
    default: throw new Error(`No se confirmó la operación (HTTP ${r.status}).`)
  }
}
export async function getRegionalizacion(signal?: AbortSignal): Promise<DatosRegionalizacion | null> {
  const r = await solicitar(BASE, { signal, headers: { Accept: 'application/json' } })
  return r.status === 204 ? null : interpretarDatos(await r.json())
}
export async function getCatalogosRegionales(signal?: AbortSignal): Promise<CatalogosRegionales> {
  const r = await solicitar(BASE + '/catalogos', { signal, headers: { Accept: 'application/json' } })
  return interpretarCatalogos(await r.json())
}
export async function guardarRegionalizacion(datos: DatosRegionalizacion): Promise<DatosRegionalizacion> {
  const sesion = await getSesion()
  if (!sesion?.autorizado || !sesion.csrfToken) throw new Error('Se requiere una sesión administrativa válida.')
  const r = await solicitar(BASE, {
    method: 'PUT', headers: { Accept: 'application/json', 'Content-Type': 'application/json', 'X-CSRF-TOKEN': sesion.csrfToken },
    body: JSON.stringify(datos),
  })
  return interpretarDatos(await r.json())
}
