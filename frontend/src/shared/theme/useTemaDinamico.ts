import { useMemo } from 'react'
import { createTheme, useTheme } from '@mui/material/styles'
import type { DatosApariencia } from '../../features/core/api/aparienciaApi'
import { colorTexto } from './temaInstitucionalContext'

export function useTemaDinamico(apariencia: DatosApariencia) {
  const base = useTheme()
  const { colorPrincipal, colorSecundario } = apariencia

  return useMemo(() => {
    const paleta = createTheme({ palette: {
      primary: { main: colorPrincipal, contrastText: colorTexto(colorPrincipal) },
      secondary: { main: colorSecundario, contrastText: colorTexto(colorSecundario) },
    } }).palette
    return createTheme(base, { palette: { primary: paleta.primary, secondary: paleta.secondary } })
  }, [base, colorPrincipal, colorSecundario])
}
