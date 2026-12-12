import type { DatosApariencia, TipoRecursoVisual } from './aparienciaApi'

export interface RecursoPublico {
  tipo: TipoRecursoVisual
  version: string
}

export interface AparienciaPublica {
  apariencia: DatosApariencia
  recursos: RecursoPublico[]
}

export const APARIENCIA_PUBLICA_QUERY_KEY = ['publico', 'apariencia'] as const
const BASE = '/api/v1/publico/apariencia'
const RGB = /^#[0-9A-Fa-f]{6}$/

function esTipo(valor: unknown): valor is TipoRecursoVisual {
  return valor === 'LOGOTIPO' || valor === 'LOGOTIPO_OSCURO' || valor === 'FAVICON'
}

export function recursoPublicoUrl(recurso: RecursoPublico): string {
  return `${BASE}/recursos/${recurso.tipo}?v=${encodeURIComponent(recurso.version)}`
}

export async function getAparienciaPublica(signal?: AbortSignal): Promise<AparienciaPublica> {
  const respuesta = await fetch(BASE, {
    method: 'GET',
    credentials: 'omit',
    cache: 'no-store',
    headers: { Accept: 'application/json' },
    signal,
  })
  if (!respuesta.ok) throw new Error(`Apariencia pública HTTP ${respuesta.status}`)
  const valor: unknown = await respuesta.json()
  if (typeof valor !== 'object' || valor === null) throw new Error('Respuesta pública inválida.')
  const { apariencia, recursos } = valor as Record<string, unknown>
  if (typeof apariencia !== 'object' || apariencia === null || !Array.isArray(recursos)) {
    throw new Error('Respuesta pública incompleta.')
  }
  const { nombrePlataforma, tituloNavegador, colorPrincipal, colorSecundario, colorMenuLateral } =
    apariencia as Record<string, unknown>
  if (typeof nombrePlataforma !== 'string' || !nombrePlataforma.trim() || nombrePlataforma.length > 150 ||
      typeof tituloNavegador !== 'string' || !tituloNavegador.trim() || tituloNavegador.length > 150 ||
      typeof colorPrincipal !== 'string' || !RGB.test(colorPrincipal) ||
      typeof colorSecundario !== 'string' || !RGB.test(colorSecundario) ||
      typeof colorMenuLateral !== 'string' || !RGB.test(colorMenuLateral)) {
    throw new Error('Parámetros visuales públicos inválidos.')
  }
  const tipos = new Set<TipoRecursoVisual>()
  const imagenes: RecursoPublico[] = []
  for (const recurso of recursos) {
    if (typeof recurso !== 'object' || recurso === null) throw new Error('Recurso público inválido.')
    const { tipo, version } = recurso as Record<string, unknown>
    if (!esTipo(tipo) || tipos.has(tipo) || typeof version !== 'string' || !version.trim() || version.length > 100) {
      throw new Error('Metadatos públicos inválidos.')
    }
    tipos.add(tipo)
    imagenes.push({ tipo, version })
  }
  return {
    apariencia: { nombrePlataforma, tituloNavegador, colorPrincipal, colorSecundario, colorMenuLateral },
    recursos: imagenes,
  }
}
