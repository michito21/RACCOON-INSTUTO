import {
  Alert, Box, Button, CircularProgress, Stack, Typography,
} from '@mui/material'
import LogoutIcon from '@mui/icons-material/Logout'
import AdminLayout from './layouts/AdminLayout'
import TemaInstitucional from './shared/theme/TemaInstitucional'
import RegionalizacionInstitucional, { AvisoRegional } from './shared/regionalizacion/RegionalizacionInstitucional'
import SedesPage from './features/core/pages/SedesPage'
import DashboardPage from './features/core/pages/DashboardPage'
import InstitucionPage from './features/core/pages/InstitucionPage'
import ConfiguracionPage from './features/core/pages/ConfiguracionPage'
import CatalogosPage, { TiposAmbienteCatalogoPage } from './features/core/pages/CatalogosPage'
import { RUTA_CATALOGOS, RUTA_TIPOS_AMBIENTE, resolverRutaCatalogos } from './shared/navigation/rutasCatalogos'
import AparienciaPage from './features/core/pages/AparienciaPage'
import Microsoft365Page from './features/seguridad/pages/Microsoft365Page'
import IdentidadAccesoPage from './features/seguridad/pages/IdentidadAccesoPage'
import RegionalizacionPage from './features/core/pages/RegionalizacionPage'
import PreferenciasMenuPage from './features/core/pages/PreferenciasMenuPage'
import { clavePreferenciasMenu } from './shared/navigation/preferenciasMenu'
import LoginPage from './features/seguridad/pages/LoginPage'
import { useSesion } from './features/seguridad/hooks/useSesion'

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
        <AdminLayout key={claveMenu} ruta={ruta} claveMenu={claveMenu}>
          <Stack spacing={2}>
            <Box sx={{
              display: 'flex', alignItems: 'center', justifyContent: 'space-between',
              flexWrap: 'wrap', gap: 2,
            }}>
              <Box>
                <Typography variant="body2">Sesión iniciada</Typography>
                <Typography sx={{ fontWeight: 600 }}>{nombre}</Typography>
              </Box>
              {cerrarSesion}
            </Box>
            <AvisoRegional />
            {pagina}
          </Stack>
        </AdminLayout>
      </RegionalizacionInstitucional>
    </TemaInstitucional>
  )
}
