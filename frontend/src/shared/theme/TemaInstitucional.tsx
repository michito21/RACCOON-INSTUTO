import { useVariablesInstitucionales } from './useVariablesInstitucionales'
import { useMemo, type ReactNode } from 'react'
import { Alert } from '@mui/material'
import { useIdentidadNavegador } from './useIdentidadNavegador'
import { createTheme, ThemeProvider, useTheme } from '@mui/material/styles'
import { useQuery } from '@tanstack/react-query'
import {
  APARIENCIA_QUERY_KEY, RECURSOS_VISUALES_QUERY_KEY,
  getApariencia, getRecursosVisuales, recursoVisualUrl,
} from '../../features/core/api/aparienciaApi'
import {
  APARIENCIA_PREDETERMINADA, TemaInstitucionalContext, colorTexto, aparienciaInstitucional,
} from './temaInstitucionalContext'

// Montar exclusivamente despues de comprobar la autorizacion administrativa.
export default function TemaInstitucional({ children }: { children: ReactNode }) {
  const base = useTheme()
  const consulta = useQuery({
    queryKey: APARIENCIA_QUERY_KEY, queryFn: ({ signal }) => getApariencia(signal),
    retry: false, refetchOnWindowFocus: false,
  })
  const imagenes = useQuery({
    queryKey: RECURSOS_VISUALES_QUERY_KEY, queryFn: ({ signal }) => getRecursosVisuales(signal),
    retry: false, refetchOnWindowFocus: false,
  })
  const apariencia = aparienciaInstitucional(consulta.data)
  useVariablesInstitucionales(apariencia)
  const recursos = imagenes.data ?? []
  const { colorPrincipal, colorSecundario, tituloNavegador } = apariencia
  const favicon = recursos.find(r => r.tipo === 'FAVICON')
  useIdentidadNavegador(tituloNavegador || APARIENCIA_PREDETERMINADA.tituloNavegador,
    favicon ? recursoVisualUrl(favicon.tipo, favicon.fechaActualizacion) : undefined)

  const tema = useMemo(() => {
    // Generar light/dark/contrastText para los nuevos colores y conservar
    // tipografia, espaciado, breakpoints y componentes del tema exterior.
    const paleta = createTheme({ palette: {
      primary: { main: colorPrincipal, contrastText: colorTexto(colorPrincipal) },
      secondary: { main: colorSecundario, contrastText: colorTexto(colorSecundario) },
    } }).palette
    return createTheme(base, { palette: { primary: paleta.primary, secondary: paleta.secondary } })
  }, [base, colorPrincipal, colorSecundario])

  return (
    <TemaInstitucionalContext.Provider value={{ apariencia, recursos }}>
      <ThemeProvider theme={tema}>
        {consulta.isError && !consulta.data && (
          <Alert severity="warning">No se pudo cargar la apariencia. Se utiliza el tema predeterminado.</Alert>
        )}
        {children}
      </ThemeProvider>
    </TemaInstitucionalContext.Provider>
  )
}
