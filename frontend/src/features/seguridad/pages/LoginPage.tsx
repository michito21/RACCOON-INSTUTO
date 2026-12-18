import { useVariablesInstitucionales } from '../../../shared/theme/useVariablesInstitucionales'
import { useEffect, useMemo, useState } from 'react'
import {
  Alert, Box, Button, Card, CardContent, CircularProgress, Stack, Typography,
} from '@mui/material'
import { createTheme, ThemeProvider, useTheme } from '@mui/material/styles'
import ShieldIcon from '@mui/icons-material/Shield'
import LoginIcon from '@mui/icons-material/Login'
import { useQuery } from '@tanstack/react-query'
import {
  APARIENCIA_PUBLICA_QUERY_KEY, getAparienciaPublica, recursoPublicoUrl,
} from '../../core/api/aparienciaPublicaApi'
import {
  aparienciaInstitucional, colorTexto,
} from '../../../shared/theme/temaInstitucionalContext'
import { useIdentidadNavegador } from '../../../shared/theme/useIdentidadNavegador'

const ACCESO_NORMAL = '/oauth2/authorization/keycloak'
const ACCESO_EMERGENCIA = '/oauth2/authorization/keycloak?modo=emergencia'

function IdentidadAcceso({ url, nombre, fondo }: { url?: string; nombre: string; fondo: string }) {
  const [fallo, setFallo] = useState(false)
  if (!url || fallo) return (
    <>
      <ShieldIcon color="primary" sx={{ fontSize: 56 }} />
      <Typography variant="h4" sx={{ fontWeight: 700, overflowWrap: 'anywhere' }}>{nombre}</Typography>
    </>
  )
  return (
    <Box
      component="img"
      src={url}
      alt={`Logotipo de ${nombre}`}
      onError={() => setFallo(true)}
      sx={{ display: 'block', width: '100%', maxWidth: 290, maxHeight: 100, objectFit: 'contain', bgcolor: fondo, borderRadius: 1 }}
    />
  )
}

export default function LoginPage() {
  const ruta = window.location.pathname
  const emergencia = ruta === '/acceso-emergencia'
  const sesionCerrada = ruta === '/sesion-cerrada'
  const loginError = new URLSearchParams(window.location.search).has('loginError')

  const base = useTheme()
  const consulta = useQuery({
    queryKey: APARIENCIA_PUBLICA_QUERY_KEY,
    queryFn: ({ signal }) => getAparienciaPublica(signal),
    retry: false,
    staleTime: 0,
    refetchOnWindowFocus: false,
  })
  const apariencia = aparienciaInstitucional(consulta.data?.apariencia)
  useVariablesInstitucionales(apariencia)
  const recursos = consulta.data?.recursos ?? []
  const logotipo = recursos.find(r => r.tipo === 'LOGOTIPO') ?? recursos.find(r => r.tipo === 'LOGOTIPO_OSCURO')
  const favicon = recursos.find(r => r.tipo === 'FAVICON')
  const logoUrl = logotipo ? recursoPublicoUrl(logotipo) : '/logo-ip-blue.png'
  useIdentidadNavegador(apariencia.tituloNavegador, favicon ? recursoPublicoUrl(favicon) : undefined)

  const { colorPrincipal, colorSecundario, colorMenuLateral, nombrePlataforma } = apariencia
  const tema = useMemo(() => {
    const paleta = createTheme({ palette: {
      primary: { main: colorPrincipal, contrastText: colorTexto(colorPrincipal) },
      secondary: { main: colorSecundario, contrastText: colorTexto(colorSecundario) },
    } }).palette
    return createTheme(base, { palette: { primary: paleta.primary, secondary: paleta.secondary } })
  }, [base, colorPrincipal, colorSecundario])

  // La lectura de la marca nunca bloquea ni modifica el flujo OIDC.
  useEffect(() => {
    if (loginError || sesionCerrada) return
    window.location.replace(emergencia ? ACCESO_EMERGENCIA : ACCESO_NORMAL)
  }, [emergencia, loginError, sesionCerrada])

  return (
    <ThemeProvider theme={tema}>
      <Box sx={{
        minHeight: '100vh', display: 'grid', placeItems: 'center',
        bgcolor: colorMenuLateral === '#FFFFFF' ? '#004D82' : colorMenuLateral, p: 3,
      }}>
        <Card sx={{ width: '100%', maxWidth: 440 }}>
          <CardContent sx={{ p: { xs: 3, sm: 4 } }}>
            <Stack spacing={3} sx={{ textAlign: 'center', alignItems: 'center' }}>
              <IdentidadAcceso key={logoUrl ?? 'predeterminado'} url={logoUrl} nombre={nombrePlataforma} fondo={logotipo?.tipo === 'LOGOTIPO_OSCURO' ? '#0F172A' : '#FFFFFF'} />
              <Typography color="text.secondary">Plataforma de gestión institucional</Typography>

              {loginError ? (
                <>
                  <Alert severity="error" sx={{ width: '100%' }}>
                    No se pudo completar la autenticación.
                  </Alert>
                  <Button component="a" href="/" variant="contained" fullWidth startIcon={<LoginIcon />}>
                    Reintentar
                  </Button>
                </>
              ) : sesionCerrada ? (
                <>
                  <Alert severity="success" sx={{ width: '100%' }}>
                    Tu sesión ha finalizado.
                  </Alert>
                  <Button component="a" href="/" variant="contained" fullWidth startIcon={<LoginIcon />}>
                    Volver a ingresar
                  </Button>
                </>
              ) : (
                <>
                  <CircularProgress size={32} />
                  <Typography color="text.secondary">
                    {emergencia ? 'Abriendo acceso de emergencia...' : 'Conectando con el proveedor de identidad...'}
                  </Typography>
                </>
              )}
              <Typography variant="caption" color="text.secondary">
                Acceso seguro · RACCOON
              </Typography>
            </Stack>
          </CardContent>
        </Card>
      </Box>
    </ThemeProvider>
  )
}
