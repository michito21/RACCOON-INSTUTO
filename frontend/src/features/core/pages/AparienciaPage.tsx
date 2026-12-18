import { TOKENS_INSTITUCIONALES } from '../../../shared/theme/tokensInstitucionales'
import { useState, type FormEvent } from 'react'
import { Alert, Box, Button, Card, CardContent, CircularProgress, Divider, Stack, TextField, Typography } from '@mui/material'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import RecursoVisualCard from '../components/RecursoVisualCard'
import { colorTexto } from '../../../shared/theme/temaInstitucionalContext'
import {
  APARIENCIA_QUERY_KEY, COLOR_RGB, RECURSOS_VISUALES_QUERY_KEY, getApariencia, getRecursosVisuales,
  guardarApariencia, restaurarApariencia, recursoVisualUrl, type DatosApariencia, type TipoRecursoVisual, type RecursoVisualMetadata,
} from '../api/aparienciaApi'

const colores = [
  { campo: 'colorPrincipal', etiqueta: 'Color principal', defecto: TOKENS_INSTITUCIONALES.colores.principal },
  { campo: 'colorSecundario', etiqueta: 'Color secundario', defecto: TOKENS_INSTITUCIONALES.colores.secundario },
  { campo: 'colorMenuLateral', etiqueta: 'Menú lateral', defecto: TOKENS_INSTITUCIONALES.colores.menuLateral },
] as const
const tipos: TipoRecursoVisual[] = ['LOGOTIPO', 'LOGOTIPO_OSCURO', 'FAVICON']

function IdentidadPrevia({ url, nombre, oscuro }: { url?: string; nombre: string; oscuro: boolean }) {
  const [fallo, setFallo] = useState(false)
  if (!url || fallo) return <Typography sx={{ fontWeight: 700 }}>{nombre}</Typography>
  return <Box component="img" src={url} alt={`Logotipo de ${nombre}`} onError={() => setFallo(true)}
    sx={{ display: 'block', maxWidth: '100%', maxHeight: 72, objectFit: 'contain', bgcolor: oscuro ? '#0F172A' : '#FFFFFF', borderRadius: 1 }} />
}

function VistaPrevia({ datos, recursos }: { datos: DatosApariencia; recursos: RecursoVisualMetadata[] }) {
  const logo = recursos.find(r => r.tipo === 'LOGOTIPO') ?? recursos.find(r => r.tipo === 'LOGOTIPO_OSCURO')
  const url = logo ? recursoVisualUrl(logo.tipo, logo.fechaActualizacion) : undefined
  const [principal, secundario, lateral] = colores.map(({ campo, defecto }) => COLOR_RGB.test(datos[campo]) ? datos[campo] : defecto)
  return (
    <Card variant="outlined">
      <CardContent>
        <Stack spacing={2}>
          <Typography variant="h6">Vista previa de colores</Typography>
          <Typography variant="body2" color="text.secondary">Los cambios de esta muestra solo se aplican al tema general después de guardarlos.</Typography>
          <Box sx={{ border: '1px solid', borderColor: 'divider', borderRadius: 2, overflow: 'hidden' }}>
            <Box sx={{ bgcolor: '#FFFFFF', color: '#0F172A', p: 2, overflowWrap: 'anywhere' }}>
              <IdentidadPrevia key={url ?? 'predeterminado'} url={url} nombre={datos.nombrePlataforma.trim() || TOKENS_INSTITUCIONALES.identidad.nombrePlataforma} oscuro={logo?.tipo === 'LOGOTIPO_OSCURO'} />
              <Typography variant="caption">{datos.tituloNavegador.trim() || TOKENS_INSTITUCIONALES.identidad.tituloNavegador}</Typography>
            </Box>
            <Box sx={{ display: 'flex', flexDirection: { xs: 'column', sm: 'row' }, minHeight: 180 }}>
              <Stack spacing={1} sx={{ bgcolor: lateral, color: colorTexto(lateral), p: 2, minWidth: 120 }}>
                <Box sx={{ bgcolor: principal, color: colorTexto(principal), p: 1, borderRadius: 1 }}>Inicio</Box>
                <Typography variant="body2">Configuración</Typography>
                <Typography variant="body2">Institución</Typography>
              </Stack>
              <Stack spacing={2} sx={{ flex: 1, bgcolor: '#F1F5F9', color: '#0F172A', p: 2, minWidth: 0 }}>
                <Typography variant="h6">Panel principal</Typography>
                <Box sx={{ bgcolor: '#FFFFFF', p: 2, borderRadius: 1, borderLeft: `4px solid ${secundario}` }}>Gestión institucional</Box>
                <Box sx={{ bgcolor: principal, color: colorTexto(principal), p: 1, borderRadius: 1, textAlign: 'center' }}>Acción principal</Box>
                <Box sx={{ bgcolor: secundario, color: colorTexto(secundario), p: 1, borderRadius: 1, textAlign: 'center' }}>Acción secundaria</Box>
              </Stack>
            </Box>
          </Box>
        </Stack>
      </CardContent>
    </Card>
  )
}

function Formulario({ inicial, recursos }: { inicial: DatosApariencia; recursos: RecursoVisualMetadata[] }) {
  const cliente = useQueryClient()
  const [datos, setDatos] = useState(inicial)
  const [guardados, setGuardados] = useState(inicial)
  const [mensaje, setMensaje] = useState('')
  const [error, setError] = useState('')
  const mutacion = useMutation({
    mutationFn: (accion: { datos: DatosApariencia } | { restaurar: true }) => 'datos' in accion ? guardarApariencia(accion.datos) : restaurarApariencia(),
    onSuccess: async (resultado, accion) => {
      await cliente.cancelQueries({ queryKey: APARIENCIA_QUERY_KEY })
      cliente.setQueryData(APARIENCIA_QUERY_KEY, resultado)
      setDatos(resultado)
      setGuardados(resultado)
      setMensaje('restaurar' in accion ? 'Parámetros restaurados. Las imágenes se conservan.' : 'Apariencia guardada correctamente.')
      await cliente.invalidateQueries({ queryKey: APARIENCIA_QUERY_KEY })
    },
  })
  const modificado = JSON.stringify(datos) !== JSON.stringify(guardados)
  const valido = colores.every(({ campo }) => COLOR_RGB.test(datos[campo])) && datos.nombrePlataforma.length <= 150 && datos.tituloNavegador.length <= 150
  function cambiar(campo: keyof DatosApariencia, valor: string) {
    setDatos(anterior => ({ ...anterior, [campo]: valor }))
    setMensaje('')
    setError('')
    mutacion.reset()
  }
  function guardar(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    if (mutacion.isPending) return
    setMensaje('')
    if (!valido) { setError('Revisa las longitudes y los colores hexadecimales de seis dígitos.'); return }
    setError('')
    mutacion.mutate({ datos: { ...datos, nombrePlataforma: datos.nombrePlataforma.trim(), tituloNavegador: datos.tituloNavegador.trim() } })
  }
  return (
    <Stack spacing={3}>
      <Alert severity="info">Al guardar, se actualizan el tema, el nombre y el título del panel administrativo. Los recursos gráficos se aplican al guardar cada imagen. La pantalla de acceso también utiliza la apariencia guardada. Si hay un logotipo, sustituye visualmente al nombre de la plataforma.</Alert>
      {modificado && <Alert severity="warning">Tienes cambios de apariencia sin guardar.</Alert>}
      {mensaje && <Alert severity="success">{mensaje}</Alert>}
      {error && <Alert severity="error">{error}</Alert>}
      {mutacion.isError && <Alert severity="error">{mutacion.error.message}</Alert>}
      <form onSubmit={guardar}>
        <Stack spacing={3}>
          <Card variant="outlined"><CardContent><Stack spacing={2}>
            <Typography variant="h6">Identidad visual</Typography><Divider />
            <TextField label="Nombre de la plataforma" value={datos.nombrePlataforma} disabled={mutacion.isPending} onChange={e => cambiar('nombrePlataforma', e.target.value)} error={datos.nombrePlataforma.length > 150} helperText={`${datos.nombrePlataforma.length}/150 · vacío para usar el nombre predeterminado; se muestra cuando no hay logotipo`} fullWidth />
            <TextField label="Título del navegador" value={datos.tituloNavegador} disabled={mutacion.isPending} onChange={e => cambiar('tituloNavegador', e.target.value)} error={datos.tituloNavegador.length > 150} helperText={`${datos.tituloNavegador.length}/150 · vacío para usar el título predeterminado`} fullWidth />
          </Stack></CardContent></Card>
          <Card variant="outlined"><CardContent><Stack spacing={2}>
            <Typography variant="h6">Colores institucionales</Typography><Divider />
            {colores.map(({ campo, etiqueta, defecto }) => (
              <Stack key={campo} direction="row" spacing={2} sx={{ alignItems: 'center' }}>
                <input type="color" aria-label={`Seleccionar ${etiqueta}`} value={COLOR_RGB.test(datos[campo]) ? datos[campo] : defecto} disabled={mutacion.isPending} onChange={e => cambiar(campo, e.target.value.toUpperCase())} style={{ width: 58, height: 48, flexShrink: 0 }} />
                <TextField label={etiqueta} value={datos[campo]} disabled={mutacion.isPending} onChange={e => cambiar(campo, e.target.value)} error={!COLOR_RGB.test(datos[campo])} helperText="Formato #RRGGBB" fullWidth />
              </Stack>
            ))}
          </Stack></CardContent></Card>
          <VistaPrevia datos={datos} recursos={recursos} />
          <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2} sx={{ justifyContent: 'flex-end' }}>
            <Button variant="outlined" disabled={mutacion.isPending || !modificado} onClick={() => { setDatos(guardados); setError(''); setMensaje(''); mutacion.reset() }}>Descartar cambios</Button>
            <Button color="warning" variant="outlined" disabled={mutacion.isPending} onClick={() => {
              if (!window.confirm('¿Restaurar nombres y colores predeterminados? Las imágenes no se eliminarán.')) return
              setMensaje(''); setError(''); mutacion.mutate({ restaurar: true })
            }}>Restaurar parámetros</Button>
            <Button type="submit" variant="contained" disabled={mutacion.isPending || !valido || !modificado}>{mutacion.isPending ? 'Procesando…' : 'Guardar apariencia'}</Button>
          </Stack>
        </Stack>
      </form>
    </Stack>
  )
}

export default function AparienciaPage() {
  const apariencia = useQuery({ queryKey: APARIENCIA_QUERY_KEY, queryFn: ({ signal }) => getApariencia(signal), retry: false, refetchOnWindowFocus: false })
  const recursos = useQuery({ queryKey: RECURSOS_VISUALES_QUERY_KEY, queryFn: ({ signal }) => getRecursosVisuales(signal), retry: false, refetchOnWindowFocus: false })
  return (
    <Stack spacing={3}>
      <Box><Typography variant="overline" color="text.secondary">ADMINISTRACIÓN / CONFIGURACIÓN / APARIENCIA</Typography>
        <Typography variant="h4">Apariencia e identidad visual</Typography>
        <Typography color="text.secondary" sx={{ mt: 1 }}>Personaliza los parámetros visuales de la instalación.</Typography>
        <Button component="a" href="/configuracion" sx={{ mt: 1 }}>Volver a configuración</Button>
      </Box>
      {apariencia.isPending ? <Box sx={{ p: 3, textAlign: 'center' }}><CircularProgress /></Box> : apariencia.isError ? (
        <Stack spacing={1}><Alert severity="error">{apariencia.error.message}</Alert><Button onClick={() => void apariencia.refetch()}>Reintentar</Button></Stack>
      ) : <Formulario inicial={apariencia.data} recursos={recursos.data ?? []} />}
      <Divider />
      <Typography variant="h5">Recursos gráficos</Typography>
      <Alert severity="info">Cada imagen se guarda por separado. Restaurar los colores no elimina las imágenes. El servidor comprueba el contenido y las dimensiones.</Alert>
      {recursos.isPending ? <Box sx={{ p: 3, textAlign: 'center' }}><CircularProgress /></Box> : recursos.isError ? (
        <Stack spacing={1}><Alert severity="error">{recursos.error.message}</Alert><Button onClick={() => void recursos.refetch()}>Reintentar</Button></Stack>
      ) : <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', lg: 'repeat(3, minmax(0, 1fr))' }, gap: 2 }}>
        {tipos.map(tipo => <RecursoVisualCard key={tipo} tipo={tipo} recurso={recursos.data.find(r => r.tipo === tipo)} />)}
      </Box>}
    </Stack>
  )
}
