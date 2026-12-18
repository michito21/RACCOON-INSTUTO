import { Box, Button, Card, CardContent, Chip, Stack, Typography } from '@mui/material'
import BusinessIcon from '@mui/icons-material/Business'
import PaletteIcon from '@mui/icons-material/Palette'
import CloudIcon from '@mui/icons-material/Cloud'
import SecurityIcon from '@mui/icons-material/Security'
import LanguageIcon from '@mui/icons-material/Language'
import MailIcon from '@mui/icons-material/Mail'
import AppsIcon from '@mui/icons-material/Apps'
import MonitorHeartIcon from '@mui/icons-material/MonitorHeart'
import { RUTA_CATALOGOS } from '../../../shared/navigation/rutasCatalogos'

const opciones = [
  { nombre: 'Datos institucionales', descripcion: 'Razón social, RUC y contacto.', icon: BusinessIcon, ruta: '/institucion' },
  { nombre: 'Sedes institucionales', descripcion: 'Directorio, sede principal y estados.', icon: BusinessIcon, ruta: '/sedes' },
  { nombre: 'Apariencia', descripcion: 'Logotipo, colores y nombre de la plataforma.', icon: PaletteIcon, ruta: '/configuracion/apariencia' },
  { nombre: 'Microsoft 365', descripcion: 'Configuración de la integración institucional.', icon: CloudIcon, ruta: '/configuracion/microsoft365' },
  { nombre: 'Identidad y acceso', descripcion: 'Proveedores de identidad y contingencia.', icon: SecurityIcon, ruta: '/configuracion/identidad-acceso' },
  { nombre: 'Regionalización', descripcion: 'País, formatos, moneda y zona horaria.', icon: LanguageIcon, ruta: '/configuracion/regionalizacion' },
  { nombre: 'Catálogos institucionales', descripcion: 'Clasificaciones y datos reutilizables por todas las sedes.', icon: AppsIcon, ruta: RUTA_CATALOGOS },
  { nombre: 'Correo y notificaciones', descripcion: 'Parámetros de notificaciones.', icon: MailIcon, ruta: null },
  { nombre: 'Personalizar menú', descripcion: 'Elige los accesos visibles en este navegador.', icon: AppsIcon, ruta: '/configuracion/preferencias-menu' },
  { nombre: 'Módulos', descripcion: 'Funcionalidades habilitadas.', icon: AppsIcon, ruta: null },
  { nombre: 'Estado del sistema', descripcion: 'Consulta del estado actual de los servicios.', icon: MonitorHeartIcon, ruta: '/' },
]

export default function ConfiguracionPage() {
  return (
    <Stack spacing={3}>
      <Box>
        <Typography variant="overline" color="text.secondary">ADMINISTRACIÓN / CONFIGURACIÓN</Typography>
        <Typography variant="h4">Configuración general</Typography>
        <Typography color="text.secondary" sx={{ mt: 1 }}>
          Administra los parámetros de esta instalación.
        </Typography>
      </Box>
      <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, 1fr)', lg: 'repeat(3, 1fr)' }, gap: 2 }}>
        {opciones.map(({ nombre, descripcion, icon: Icon, ruta }) => (
          <Card key={nombre} variant="outlined">
            <CardContent>
              <Stack spacing={2}>
                <Icon color="primary" fontSize="large" />
                <Typography variant="h6">{nombre}</Typography>
                <Typography color="text.secondary">{descripcion}</Typography>
                {ruta ? (
                  <Button component="a" href={ruta} variant="outlined">Abrir</Button>
                ) : (
                  <Box><Chip label="Pendiente" size="small" /></Box>
                )}
              </Stack>
            </CardContent>
          </Card>
        ))}
      </Box>
    </Stack>
  )
}
