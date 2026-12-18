import { useLayoutEffect } from 'react'
import type { DatosApariencia } from '../../features/core/api/aparienciaApi'
import { TOKENS_INSTITUCIONALES } from './tokensInstitucionales'

export function useVariablesInstitucionales(
  apariencia: DatosApariencia,
) {
  const {
    colorPrincipal,
    colorSecundario,
    colorMenuLateral,
  } = apariencia

  useLayoutEffect(() => {
    const tokens = TOKENS_INSTITUCIONALES
    const raiz = document.documentElement

    const variables: Record<string, string> = {
      '--raccoon-color-primary': colorPrincipal,
      '--raccoon-color-primary-dark': tokens.colores.principalOscuro,
      '--raccoon-color-secondary': colorSecundario,
      '--raccoon-color-sidebar': colorMenuLateral,
      '--raccoon-color-background': tokens.colores.fondo,
      '--raccoon-color-surface': tokens.colores.superficie,
      '--raccoon-color-text': tokens.colores.textoPrincipal,
      '--raccoon-color-text-secondary': tokens.colores.textoSecundario,
      '--raccoon-color-success': tokens.colores.exito,
      '--raccoon-color-warning': tokens.colores.advertencia,
      '--raccoon-color-error': tokens.colores.error,
      '--raccoon-font-family': tokens.tipografia.familia,
      '--raccoon-border-radius': `${tokens.forma.radioBorde}px`,
    }

    const anteriores = Object.keys(variables).map(nombre => ({
      nombre,
      valor: raiz.style.getPropertyValue(nombre),
      prioridad: raiz.style.getPropertyPriority(nombre),
    }))

    for (const [nombre, valor] of Object.entries(variables)) {
      raiz.style.setProperty(nombre, valor)
    }

    return () => {
      for (const anterior of anteriores) {
        if (anterior.valor) {
          raiz.style.setProperty(
            anterior.nombre,
            anterior.valor,
            anterior.prioridad,
          )
        } else {
          raiz.style.removeProperty(anterior.nombre)
        }
      }
    }
  }, [colorPrincipal, colorSecundario, colorMenuLateral])
}
