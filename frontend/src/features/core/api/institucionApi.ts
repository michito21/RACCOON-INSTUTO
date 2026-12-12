import { getSesion } from '../../seguridad/api/sesionApi'

export interface DatosInstitucion {
  razonSocial: string
  nombreComercial: string
  nombreAbreviado: string | null
  ruc: string
  direccion: string | null
  telefono: string | null
  correoInstitucional: string | null
  sitioWeb: string | null
}

export const INSTITUCION_QUERY_KEY = ['core', 'institucion'] as const

function mensajeError(status: number): string {
  switch (status) {
    case 400: return 'Revisa los datos institucionales ingresados.'
    case 401: return 'La sesión ha finalizado. Inicia sesión nuevamente.'
    case 403: return 'No tienes autorización o la sesión de seguridad no es válida.'
    case 409: return 'Existe una inconsistencia en el estado de instalación.'
    default: return `Error al consultar el servidor (HTTP ${status}).`
  }
}

function interpretarDatos(data: unknown): DatosInstitucion {
  if (typeof data !== 'object' || data === null) {
    throw new Error('Respuesta institucional no válida.')
  }
  const d = data as Record<string, unknown>
  const razonSocial = d.razonSocial
  const nombreComercial = d.nombreComercial
  const ruc = d.ruc
  if (typeof razonSocial !== 'string' || typeof nombreComercial !== 'string' || typeof ruc !== 'string') {
    throw new Error('Respuesta institucional incompleta.')
  }
  function opcional(campo: string): string | null {
    const valor = d[campo]
    if (valor === null || valor === undefined) return null
    if (typeof valor === 'string') return valor
    throw new Error('Respuesta institucional no válida.')
  }
  return {
    razonSocial, nombreComercial, ruc,
    nombreAbreviado: opcional('nombreAbreviado'),
    direccion: opcional('direccion'),
    telefono: opcional('telefono'),
    correoInstitucional: opcional('correoInstitucional'),
    sitioWeb: opcional('sitioWeb'),
  }
}

export async function getInstitucion(signal?: AbortSignal): Promise<DatosInstitucion | null> {
  const response = await fetch('/api/v1/core/institucion', {
    method: 'GET', credentials: 'same-origin', cache: 'no-store',
    headers: { Accept: 'application/json' }, signal,
  })
  if (response.status === 204) return null
  if (!response.ok) throw new Error(mensajeError(response.status))
  return interpretarDatos(await response.json())
}

export async function guardarInstitucion(datos: DatosInstitucion): Promise<DatosInstitucion> {
  const sesion = await getSesion()
  if (!sesion) throw new Error('La sesión ha finalizado. Inicia sesión nuevamente.')
  if (!sesion.autorizado) throw new Error('No tienes autorización para realizar esta operación.')
  const response = await fetch('/api/v1/core/institucion', {
    method: 'PUT', credentials: 'same-origin', cache: 'no-store',
    headers: {
      Accept: 'application/json',
      'Content-Type': 'application/json',
      'X-CSRF-TOKEN': sesion.csrfToken,
    },
    body: JSON.stringify(datos),
  })
  if (!response.ok) throw new Error(mensajeError(response.status))
  return interpretarDatos(await response.json())
}
