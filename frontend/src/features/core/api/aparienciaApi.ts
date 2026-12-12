import { getSesion } from '../../seguridad/api/sesionApi'

export interface DatosApariencia {
  nombrePlataforma: string
  tituloNavegador: string
  colorPrincipal: string
  colorSecundario: string
  colorMenuLateral: string
}

export type TipoRecursoVisual = 'LOGOTIPO' | 'LOGOTIPO_OSCURO' | 'FAVICON'

export interface RecursoVisualMetadata {
  tipo: TipoRecursoVisual
  tipoMime: string
  tamanoBytes: number
  ancho: number
  alto: number
  fechaActualizacion: string
}

export const APARIENCIA_QUERY_KEY = ['core', 'apariencia'] as const
export const RECURSOS_VISUALES_QUERY_KEY = ['core', 'recursos-visuales'] as const
export const COLOR_RGB = /^#[0-9a-fA-F]{6}$/
const BASE = '/api/v1/core/apariencia'

export function recursoVisualUrl(tipo: TipoRecursoVisual, version?: string): string {
  const url = `${BASE}/recursos/${tipo}`
  return version ? `${url}?v=${encodeURIComponent(version)}` : url
}

function mensajeError(status: number): string {
  switch (status) {
    case 400: return 'Los datos o la imagen no cumplen las validaciones del servidor.'
    case 401: return 'La sesión ha finalizado. Inicia sesión nuevamente.'
    case 403: return 'No tienes autorización o la sesión de seguridad no es válida.'
    case 404: return 'El recurso solicitado no existe.'
    case 409: return 'Primero debes configurar la institución.'
    case 413: return 'La imagen supera el tamaño permitido.'
    case 415: return 'El formato de imagen no está permitido o no coincide con su contenido.'
    default: return `No se pudo completar la operación (HTTP ${status}).`
  }
}

async function solicitar(url: string, init: RequestInit = {}): Promise<Response> {
  let respuesta: Response
  try {
    respuesta = await fetch(url, { ...init, credentials: 'same-origin', cache: 'no-store' })
  } catch (error) {
    if (init.signal?.aborted) throw error
    throw new Error('No se recibió respuesta del servidor. Comprueba la conexión y los límites de carga.')
  }
  if (!respuesta.ok) throw new Error(mensajeError(respuesta.status))
  return respuesta
}

async function cabecerasEscritura(tipoMime?: string): Promise<Headers> {
  const sesion = await getSesion()
  if (!sesion) throw new Error('La sesión ha finalizado. Inicia sesión nuevamente.')
  if (!sesion.autorizado) throw new Error('No tienes autorización para esta operación.')
  const headers = new Headers({ Accept: 'application/json', 'X-CSRF-TOKEN': sesion.csrfToken })
  if (tipoMime) headers.set('Content-Type', tipoMime)
  return headers
}

function interpretarApariencia(valor: unknown): DatosApariencia {
  if (typeof valor !== 'object' || valor === null) throw new Error('Respuesta de apariencia no válida.')
  const d = valor as Record<string, unknown>
  const { nombrePlataforma, tituloNavegador, colorPrincipal, colorSecundario, colorMenuLateral } = d
  if (typeof nombrePlataforma !== 'string' || typeof tituloNavegador !== 'string' ||
    typeof colorPrincipal !== 'string' || !COLOR_RGB.test(colorPrincipal) ||
    typeof colorSecundario !== 'string' || !COLOR_RGB.test(colorSecundario) ||
    typeof colorMenuLateral !== 'string' || !COLOR_RGB.test(colorMenuLateral)) {
    throw new Error('Respuesta de apariencia incompleta o no válida.')
  }
  return { nombrePlataforma, tituloNavegador, colorPrincipal, colorSecundario, colorMenuLateral }
}

function interpretarRecurso(valor: unknown): RecursoVisualMetadata {
  if (typeof valor !== 'object' || valor === null) throw new Error('Metadatos de imagen no válidos.')
  const { tipo, tipoMime, tamanoBytes, ancho, alto, fechaActualizacion } = valor as Record<string, unknown>
  if ((tipo !== 'LOGOTIPO' && tipo !== 'LOGOTIPO_OSCURO' && tipo !== 'FAVICON') ||
      (tipoMime !== 'image/png' && tipoMime !== 'image/jpeg') ||
      typeof tamanoBytes !== 'number' || !Number.isInteger(tamanoBytes) || tamanoBytes < 1 ||
      typeof ancho !== 'number' || !Number.isInteger(ancho) || ancho < 1 ||
      typeof alto !== 'number' || !Number.isInteger(alto) || alto < 1 ||
      typeof fechaActualizacion !== 'string') throw new Error('Metadatos de imagen incompletos.')
  return { tipo, tipoMime, tamanoBytes, ancho, alto, fechaActualizacion }
}

export async function getApariencia(signal?: AbortSignal): Promise<DatosApariencia> {
  return interpretarApariencia(await (await solicitar(BASE, { signal, headers: { Accept: 'application/json' } })).json())
}

export async function guardarApariencia(datos: DatosApariencia): Promise<DatosApariencia> {
  return interpretarApariencia(await (await solicitar(BASE, {
    method: 'PUT', headers: await cabecerasEscritura('application/json'), body: JSON.stringify(datos),
  })).json())
}

export async function restaurarApariencia(): Promise<DatosApariencia> {
  return interpretarApariencia(await (await solicitar(BASE, {
    method: 'DELETE', headers: await cabecerasEscritura(),
  })).json())
}

export async function getRecursosVisuales(signal?: AbortSignal): Promise<RecursoVisualMetadata[]> {
  const data: unknown = await (await solicitar(`${BASE}/recursos`, { signal, headers: { Accept: 'application/json' } })).json()
  if (!Array.isArray(data)) throw new Error('Lista de recursos no válida.')
  return data.map(interpretarRecurso)
}

export async function guardarRecursoVisual(tipo: TipoRecursoVisual, archivo: File): Promise<RecursoVisualMetadata> {
  return interpretarRecurso(await (await solicitar(recursoVisualUrl(tipo), {
    method: 'PUT', headers: await cabecerasEscritura(archivo.type), body: archivo,
  })).json())
}

export async function eliminarRecursoVisual(tipo: TipoRecursoVisual): Promise<void> {
  await solicitar(recursoVisualUrl(tipo), { method: 'DELETE', headers: await cabecerasEscritura() })
}
