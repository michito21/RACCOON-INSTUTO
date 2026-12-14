import { Box, Button, Card, CardContent, Stack, Typography } from '@mui/material'
import AppsIcon from '@mui/icons-material/Apps'
import { RUTA_CATALOGOS, RUTA_TIPOS_AMBIENTE } from '../../../shared/navigation/rutasCatalogos'
import { TiposAmbientePage } from './InfraestructuraPage'

export default function CatalogosPage() {
  return <Stack spacing={3}>
    <Box>
      <Typography variant="overline" color="text.secondary">CONFIGURACIÓN / CATÁLOGOS</Typography>
      <Typography variant="h4">Catálogos institucionales</Typography>
      <Typography color="text.secondary">Clasificaciones compartidas por todas las sedes. Configúralas una vez y reutilízalas en la gestión diaria.</Typography>
    </Box>
    <Button sx={{ alignSelf: 'flex-start' }} href="/configuracion">Volver a configuración</Button>
    <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, minmax(0, 1fr))', lg: 'repeat(3, minmax(0, 1fr))' }, gap: 2 }}>
      <Card variant="outlined"><CardContent><Stack spacing={2}>
        <AppsIcon color="primary" fontSize="large" />
        <Typography variant="h6">Tipos de ambiente</Typography>
        <Typography color="text.secondary">Clasifica los espacios institucionales: aula, laboratorio, oficina, taller y otros.</Typography>
        <Button variant="outlined" href={RUTA_TIPOS_AMBIENTE}>Administrar tipos de ambiente</Button>
      </Stack></CardContent></Card>
    </Box>
  </Stack>
}

export function TiposAmbienteCatalogoPage() {
  return <Stack spacing={2}>
    <Button sx={{ alignSelf: 'flex-start' }} href={RUTA_CATALOGOS}>Volver a catálogos institucionales</Button>
    <TiposAmbientePage />
  </Stack>
}
