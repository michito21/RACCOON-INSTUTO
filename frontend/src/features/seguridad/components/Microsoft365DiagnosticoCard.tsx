import { useRef, useState } from 'react'
import { useRegionalizacion } from '../../../shared/regionalizacion/regionalizacionContext'
import { Alert, Button, Card, CardContent, Chip, CircularProgress, Divider, Stack, Typography } from '@mui/material'
import MonitorHeartIcon from '@mui/icons-material/MonitorHeart'
import { getDiagnosticoMicrosoft365, type Microsoft365Diagnostico } from '../api/microsoft365Api'

export default function Microsoft365DiagnosticoCard({ bloqueado }: { bloqueado: boolean }) {
  const { fechaHora } = useRegionalizacion()
  const [resultado, setResultado] = useState<Microsoft365Diagnostico | null>(null)
  const [pendiente, setPendiente] = useState(false)
  const [error, setError] = useState('')
  const ocupado = useRef(false)

  async function ejecutar() {
    if (ocupado.current || bloqueado) return
    ocupado.current = true
    setPendiente(true)
    setError('')
    setResultado(null)
    try { setResultado(await getDiagnosticoMicrosoft365()) }
    catch (e) { setError(e instanceof Error ? e.message : 'No se pudo ejecutar el diagnóstico.') }
    finally { ocupado.current = false; setPendiente(false) }
  }

  const correctas = resultado?.comprobaciones.filter(c => c.estado === 'CORRECTO').length ?? 0
  const revisar = resultado?.comprobaciones.filter(c => c.estado === 'REVISAR').length ?? 0
  const noVerificadas = resultado?.comprobaciones.filter(c => c.estado === 'NO_VERIFICADO').length ?? 0

  return <Card variant="outlined"><CardContent><Stack spacing={2}>
    <Typography variant="h6">Diagnóstico de integración</Typography><Divider />
    <Typography variant="body2" color="text.secondary">Comprueba la lectura administrativa de Keycloak, la configuración guardada y el acceso a los metadatos públicos de Microsoft desde el backend. No modifica ninguna credencial.</Typography>
    <Button variant="outlined" startIcon={pendiente ? <CircularProgress size={18} /> : <MonitorHeartIcon />}
      disabled={pendiente || bloqueado} onClick={() => void ejecutar()} sx={{ alignSelf: 'flex-start' }}>
      {pendiente ? 'Ejecutando diagnóstico…' : 'Ejecutar diagnóstico'}
    </Button>
    {error && <Alert severity="error">{error}</Alert>}
    {resultado && <Stack spacing={2}>
      <Typography variant="caption" color="text.secondary">Consulta: {fechaHora(resultado.fecha)}</Typography>
      <Stack direction="row" sx={{ gap: 1, flexWrap: 'wrap' }}>
        <Chip size="small" color="success" variant="outlined" label={`${correctas} correctas`} />
        <Chip size="small" color={revisar ? 'warning' : 'default'} variant="outlined" label={`${revisar} por revisar`} />
        <Chip size="small" variant="outlined" label={`${noVerificadas} no verificadas`} />
      </Stack>
      {resultado.comprobaciones.map(c => <Stack key={c.codigo} spacing={0.5} sx={{ borderBottom: '1px solid', borderColor: 'divider', pb: 1 }}>
        <Stack direction="row" spacing={1} sx={{ alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap' }}>
          <Typography variant="body2" sx={{ fontWeight: 600 }}>{c.etiqueta}</Typography>
          <Chip size="small" variant="outlined" color={c.estado === 'CORRECTO' ? 'success' : c.estado === 'REVISAR' ? 'warning' : 'default'}
            label={c.estado === 'CORRECTO' ? 'Correcto' : c.estado === 'REVISAR' ? 'Revisar' : 'No verificado'} />
        </Stack>
        <Typography variant="caption" color="text.secondary">{c.detalle}</Typography>
      </Stack>)}
    </Stack>}
    <Alert severity="info">La consulta pública no confirma el Client Secret, los permisos de la aplicación en Entra ni la conectividad desde Keycloak. Verifica un inicio de sesión real por separado.</Alert>
  </Stack></CardContent></Card>
}
