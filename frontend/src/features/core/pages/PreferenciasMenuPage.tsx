import { useState } from 'react'
import {
  Alert, Box, Button, Card, CardContent, Divider,
  FormControlLabel, Stack, Switch, Typography,
} from '@mui/material'
import { accesosOpcionales, guardarMenuOculto, leerMenuOculto } from '../../../shared/navigation/preferenciasMenu'

export default function PreferenciasMenuPage({ claveMenu }: { claveMenu: string }) {
  const [ocultos, setOcultos] = useState(() => leerMenuOculto(claveMenu))
  const [mensaje, setMensaje] = useState<'guardado' | 'error' | null>(null)

  function cambiar(id: string, visible: boolean) {
    setMensaje(null)
    setOcultos(actual => visible ? actual.filter(x => x !== id) : [...new Set([...actual, id])])
  }

  function guardar() {
    try {
      guardarMenuOculto(claveMenu, ocultos)
      setMensaje('guardado')
    } catch {
      setMensaje('error')
    }
  }

  return (
    <Stack spacing={3}>
      <Box>
        <Typography variant="overline" color="text.secondary">ADMINISTRACIÓN / CONFIGURACIÓN / PERSONALIZAR MENÚ</Typography>
        <Typography variant="h4">Personalizar menú</Typography>
        <Typography color="text.secondary" sx={{ mt: 1 }}>
          Elige los accesos que deseas ver en la barra lateral.
        </Typography>
        <Button component="a" href="/configuracion" sx={{ mt: 1 }}>Volver a configuración</Button>
      </Box>
      <Alert severity="info">
        Preferencias personales de este navegador. Ocultar un acceso no modifica tus permisos ni deshabilita el módulo.
      </Alert>
      <Card variant="outlined">
        <CardContent>
          <Stack spacing={2}>
            <Typography variant="h6">Accesos visibles</Typography>
            <Typography color="text.secondary">Inicio y Configuración siempre permanecen visibles.</Typography>
            {['Administración', 'Módulos institucionales'].map(grupo => (
              <Box key={grupo}>
                <Divider sx={{ mb: 2 }} />
                <Typography variant="subtitle2" color="text.secondary">{grupo}</Typography>
                <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, 1fr)' }, gap: 1 }}>
                  {accesosOpcionales.filter(a => a.grupo === grupo).map(a => (
                    <FormControlLabel key={a.id}
                      control={<Switch checked={!ocultos.includes(a.id)} onChange={event => cambiar(a.id, event.target.checked)} />}
                      label={a.nombre} />
                  ))}
                </Box>
              </Box>
            ))}
            <Typography variant="body2" color="text.secondary">
              {accesosOpcionales.length - ocultos.length} de {accesosOpcionales.length} accesos opcionales visibles. Los módulos pendientes seguirán sin estar habilitados.
            </Typography>
            {mensaje === 'guardado' && <Alert severity="success">Preferencias guardadas en este navegador.</Alert>}
            {mensaje === 'error' && <Alert severity="error">No se pudieron guardar las preferencias en el navegador.</Alert>}
            <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
              <Button variant="outlined" onClick={() => { setOcultos([]); setMensaje(null) }}>Mostrar todos</Button>
              <Button variant="contained" onClick={guardar}>Guardar preferencias</Button>
            </Stack>
          </Stack>
        </CardContent>
      </Card>
    </Stack>
  )
}
