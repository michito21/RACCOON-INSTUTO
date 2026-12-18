import { useVariablesInstitucionales } from '../../../shared/theme/useVariablesInstitucionales'
import { useTemaDinamico } from '../../../shared/theme/useTemaDinamico'
import { useEffect, useState } from 'react'
import {
  Alert, Box, Button, Card, CardContent, CircularProgress, Stack, Typography,
} from '@mui/material'
import { ThemeProvider } from '@mui/material/styles'
import ShieldIcon from '@mui/icons-material/Shield'
import LoginIcon from '@mui/icons-material/Login'
import { useQuery } from '@tanstack/react-query'
import {
  APARIENCIA_PUBLICA_QUERY_KEY, getAparienciaPublica, recursoPublicoUrl,
} from '../../core/api/aparienciaPublicaApi'
import {
  aparienciaInstitucional,
} from '../../../shared/theme/temaInstitucionalContext'
import { useIdentidadNavegador } from '../../../shared/theme/useIdentidadNavegador'
import { resolverLogotipo, resolverFavicon } from '../../../shared/theme/identidadInstitucional'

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
  const { url: logoUrl, fondo: fondoLogo } = resolverLogotipo(recursos, recursoPublicoUrl)
  useIdentidadNavegador(apariencia.tituloNavegador, resolverFavicon(recursos, recursoPublicoUrl))

  const { colorMenuLateral, nombrePlataforma } = apariencia
  const tema = useTemaDinamico(apariencia)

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
              <IdentidadAcceso key={logoUrl} url={logoUrl} nombre={nombrePlataforma} fondo={fondoLogo} />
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
