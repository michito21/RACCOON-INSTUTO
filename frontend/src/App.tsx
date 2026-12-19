import { lazy, Suspense } from 'react'
import {
  Alert, Box, Button, CircularProgress, Stack, Typography,
} from '@mui/material'
import LogoutIcon from '@mui/icons-material/Logout'
import AdminLayout from './layouts/AdminLayout'
import TemaInstitucional from './shared/theme/TemaInstitucional'
import RegionalizacionInstitucional, { AvisoRegional } from './shared/regionalizacion/RegionalizacionInstitucional'





import { RUTA_CATALOGOS, RUTA_TIPOS_AMBIENTE, resolverRutaCatalogos } from './shared/navigation/rutasCatalogos'





import { clavePreferenciasMenu } from './shared/navigation/preferenciasMenu'
import LoginPage from './features/seguridad/pages/LoginPage'
import { useSesion } from './features/seguridad/hooks/useSesion'

const SedesPage = lazy(() => import('./features/core/pages/SedesPage'))
const DashboardPage = lazy(() => import('./features/core/pages/DashboardPage'))
const InstitucionPage = lazy(() => import('./features/core/pages/InstitucionPage'))
const ConfiguracionPage = lazy(() => import('./features/core/pages/ConfiguracionPage'))
const AparienciaPage = lazy(() => import('./features/core/pages/AparienciaPage'))
const Microsoft365Page = lazy(() => import('./features/seguridad/pages/Microsoft365Page'))
const IdentidadAccesoPage = lazy(() => import('./features/seguridad/pages/IdentidadAccesoPage'))
const RegionalizacionPage = lazy(() => import('./features/core/pages/RegionalizacionPage'))
const PreferenciasMenuPage = lazy(() => import('./features/core/pages/PreferenciasMenuPage'))
const CatalogosPage = lazy(() => import('./features/core/pages/CatalogosPage'))
const TiposAmbienteCatalogoPage = lazy(() => import('./features/core/pages/CatalogosPage').then(m => ({ default: m.TiposAmbienteCatalogoPage })))

export default function App() {
  const sesion = useSesion()

  if (sesion.isPending) {
    return (
      <Box sx={{ minHeight: '100vh', display: 'grid', placeItems: 'center' }}>
        <CircularProgress />
      </Box>
    )
  }

  if (sesion.isError) {
    return (
      <Box sx={{ minHeight: '100vh', display: 'grid', placeItems: 'center', p: 3 }}>
        <Stack spacing={2}>
          <Alert severity="error">
            No se pudo verificar la sesión. Comprueba que el backend esté operativo.
          </Alert>
          <Button variant="contained" onClick={() => void sesion.refetch()}>
            Reintentar
          </Button>
        </Stack>
      </Box>
    )
  }

  if (!sesion.data) {
    return <LoginPage />
  }

  const usuario = sesion.data
  const nombre = usuario.nombreCompleto || usuario.usuario
  const cerrarSesion = (
    <form method="post" action="/logout">
      <input type="hidden" name={usuario.csrfParameterName} value={usuario.csrfToken} />
      <Button type="submit" variant="outlined" startIcon={<LogoutIcon />}>
        Cerrar sesión
      </Button>
    </form>
  )

  if (!usuario.autorizado) {
    return (
      <Box sx={{
        minHeight: '100vh', display: 'grid', placeItems: 'center',
        bgcolor: '#0F172A', p: 3,
      }}>
        <Box sx={{ bgcolor: 'background.paper', borderRadius: 3, p: 4,
          width: '100%', maxWidth: 460 }}>
          <Stack spacing={3}>
            <Typography variant="h4" sx={{ fontWeight: 700 }}>RACCOON</Typography>
            <Typography variant="h6">Acceso pendiente de autorización</Typography>
            <Typography>{nombre}</Typography>
            <Alert severity="warning">
              Tu identidad ha sido verificada, pero todavía no tienes autorización
              para acceder al panel administrativo.
            </Alert>
            <Typography color="text.secondary">
              Comunícate con el administrador de tu institución.
            </Typography>
            <Box sx={{ '& button': { width: '100%' } }}>{cerrarSesion}</Box>
          </Stack>
        </Box>
      </Box>
    )
  }

  const ruta = resolverRutaCatalogos(window.location.pathname, window.location.search)
  const claveMenu = clavePreferenciasMenu(usuario.emisor, usuario.sujeto)
  const pagina = ruta === '/institucion' ? <InstitucionPage />
    : ruta === '/configuracion' ? <ConfiguracionPage />
    : ruta === RUTA_CATALOGOS ? <CatalogosPage />
    : ruta === RUTA_TIPOS_AMBIENTE ? <TiposAmbienteCatalogoPage />
    : ruta === '/configuracion/apariencia' ? <AparienciaPage />
    : ruta === '/configuracion/microsoft365' ? <Microsoft365Page />
    : ruta === '/configuracion/identidad-acceso' ? <IdentidadAccesoPage />
    : ruta === '/configuracion/regionalizacion' ? <RegionalizacionPage />
    : ruta === '/configuracion/preferencias-menu' ? <PreferenciasMenuPage key={claveMenu} claveMenu={claveMenu} />
    : ruta === '/sedes' ? <SedesPage />
    : <DashboardPage />

  return (
    <TemaInstitucional>
      <RegionalizacionInstitucional key={claveMenu}>
        <AdminLayout key={claveMenu} ruta={ruta} claveMenu={claveMenu} nombreUsuario={nombre} salida={cerrarSesion}>
          <Stack spacing={2}>
            <AvisoRegional />
            <Suspense fallback={
              <Box sx={{ display: 'grid', placeItems: 'center', minHeight: 180 }}>
                <CircularProgress />
              </Box>
            }>
              {pagina}
            </Suspense>
          </Stack>
        </AdminLayout>
      </RegionalizacionInstitucional>
    </TemaInstitucional>
  )
}
