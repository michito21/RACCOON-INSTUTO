import { Box, Card, CardActionArea, Stack, Typography } from '@mui/material'
import BusinessIcon from '@mui/icons-material/Business'
import PaletteIcon from '@mui/icons-material/Palette'
import CloudIcon from '@mui/icons-material/Cloud'
import SecurityIcon from '@mui/icons-material/Security'
import LanguageIcon from '@mui/icons-material/Language'
import AppsIcon from '@mui/icons-material/Apps'
import MonitorHeartIcon from '@mui/icons-material/MonitorHeart'
import ChevronRightIcon from '@mui/icons-material/ChevronRight'
import LocationOnIcon from '@mui/icons-material/LocationOn'
import { RUTA_CATALOGOS } from '../../../shared/navigation/rutasCatalogos'

const grupos = [
  { titulo: 'Institución', opciones: [
    { nombre: 'Datos institucionales', descripcion: 'Razón social, RUC y contacto', icon: BusinessIcon, ruta: '/institucion' },
    { nombre: 'Sedes y locales', descripcion: 'Infraestructura institucional', icon: LocationOnIcon, ruta: '/sedes' },
    { nombre: 'Catálogos institucionales', descripcion: 'Clasificaciones y datos reutilizables', icon: AppsIcon, ruta: RUTA_CATALOGOS },
    { nombre: 'Regionalización', descripcion: 'País, moneda y formatos', icon: LanguageIcon, ruta: '/configuracion/regionalizacion' },
  ] },
  { titulo: 'Identidad y seguridad', opciones: [
    { nombre: 'Apariencia', descripcion: 'Identidad visual', icon: PaletteIcon, ruta: '/configuracion/apariencia' },
    { nombre: 'Identidad y acceso', descripcion: 'Autenticación y contingencia', icon: SecurityIcon, ruta: '/configuracion/identidad-acceso' },
    { nombre: 'Microsoft 365', descripcion: 'Integración institucional', icon: CloudIcon, ruta: '/configuracion/microsoft365' },
  ] },
  { titulo: 'Sistema', opciones: [
    { nombre: 'Preferencias del menú', descripcion: 'Personalización de accesos', icon: AppsIcon, ruta: '/configuracion/preferencias-menu' },
    { nombre: 'Estado del sistema', descripcion: 'Servicios y disponibilidad', icon: MonitorHeartIcon, ruta: '/' },
  ] },
]

export default function ConfiguracionPage() {
  return (
    <Stack spacing={2.5} sx={{ maxWidth: 1200 }}>
      <Box>
        <Typography variant="h4">Configuración</Typography>
        <Typography variant="body2" color="text.secondary">Parámetros institucionales</Typography>
      </Box>
      {grupos.map(({ titulo, opciones }) => (
        <Box component="section" key={titulo}>
          <Typography component="h2" variant="subtitle1" sx={{ fontWeight: 600, mb: 1 }}>{titulo}</Typography>
          <Box sx={{ display: 'grid', gridTemplateColumns: { xs: 'minmax(0, 1fr)', md: 'repeat(2, minmax(0, 1fr))' }, gap: 1 }}>
            {opciones.map(({ nombre, descripcion, icon: Icon, ruta }) => (
              <Card key={ruta} variant="outlined">
                <CardActionArea component="a" href={ruta} sx={{ p: 1.5, height: '100%', display: 'flex', alignItems: 'center', justifyContent: 'flex-start', gap: 1.5 }}>
                  <Box sx={{ display: 'grid', placeItems: 'center', width: 36, height: 36, flexShrink: 0, borderRadius: 1, bgcolor: 'action.hover', color: 'primary.main' }}><Icon fontSize="small" /></Box>
                  <Box sx={{ flex: 1, minWidth: 0 }}>
                    <Typography variant="body2" sx={{ fontWeight: 600 }}>{nombre}</Typography>
                    <Typography variant="caption" color="text.secondary" sx={{ display: 'block' }}>{descripcion}</Typography>
                  </Box>
                  <ChevronRightIcon fontSize="small" color="action" />
                </CardActionArea>
              </Card>
            ))}
          </Box>
        </Box>
      ))}
    </Stack>
  )
}
