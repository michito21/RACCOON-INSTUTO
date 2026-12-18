import { TOKENS_INSTITUCIONALES } from './tokensInstitucionales'
import { createContext, useContext } from 'react'
import type { DatosApariencia, RecursoVisualMetadata } from '../../features/core/api/aparienciaApi'

export const APARIENCIA_PREDETERMINADA: DatosApariencia = {
  nombrePlataforma: TOKENS_INSTITUCIONALES.identidad.nombrePlataforma,
  tituloNavegador: TOKENS_INSTITUCIONALES.identidad.tituloNavegador,
  colorPrincipal: TOKENS_INSTITUCIONALES.colores.principal,
  colorSecundario: TOKENS_INSTITUCIONALES.colores.secundario,
  colorMenuLateral: TOKENS_INSTITUCIONALES.colores.menuLateral,
}

export function aparienciaInstitucional(datos?: DatosApariencia) {
  // El servidor devuelve estos valores de fábrica incluso antes de personalizar el tema.
  if (!datos || (datos.nombrePlataforma === 'RACCOON INSTITUTO' &&
    datos.tituloNavegador === 'RACCOON | Instituto' && datos.colorPrincipal === '#1D4ED8' &&
    datos.colorSecundario === '#06B6D4' && datos.colorMenuLateral === '#0F172A')) {
    return APARIENCIA_PREDETERMINADA
  }
  return datos
}

export function colorTexto(hex: string): '#000000' | '#FFFFFF' {
  const [r, g, b] = [1, 3, 5].map(i => {
    const c = Number.parseInt(hex.slice(i, i + 2), 16) / 255
    return c <= 0.04045 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4
  })
  return 0.2126 * r + 0.7152 * g + 0.0722 * b > 0.1791287847 ? '#000000' : '#FFFFFF'
}

interface EstadoTema {
  apariencia: DatosApariencia
  recursos: RecursoVisualMetadata[]
}

export const TemaInstitucionalContext = createContext<EstadoTema>({
  apariencia: APARIENCIA_PREDETERMINADA,
  recursos: [],
})

export function useTemaInstitucional() {
  return useContext(TemaInstitucionalContext)
}
