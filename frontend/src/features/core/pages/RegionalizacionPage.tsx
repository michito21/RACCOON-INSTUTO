import { useState, type FormEvent } from 'react'
import {
  Alert, Autocomplete, Box, Button, Card, CardContent, CircularProgress, Divider,
  MenuItem, Stack, TextField, Typography,
} from '@mui/material'
import LanguageIcon from '@mui/icons-material/Language'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  CATALOGOS_REGIONALES_QUERY_KEY, REGIONALIZACION_QUERY_KEY, getCatalogosRegionales,
  getRegionalizacion, guardarRegionalizacion, regionalizacionValida,
  type CatalogosRegionales, type DatosRegionalizacion, type OpcionRegional,
  type FormatoFecha, type FormatoHora,
} from '../api/regionalizacionApi'
import { vistaPreviaRegional } from '../../../shared/regionalizacion/formatosRegionales'

const VACIA: DatosRegionalizacion = {
  pais: '', locale: '', moneda: '', zonaHoraria: '', formatoFecha: 'yyyy-MM-dd', formatoHora: 24,
}
const etiqueta = (o: OpcionRegional) => `${o.nombre} (${o.codigo})`
function Selector({ titulo, opciones, codigo, cambiar, bloqueado }: {
  titulo: string; opciones: OpcionRegional[]; codigo: string; cambiar: (v: string) => void; bloqueado: boolean
}) {
  const valor = opciones.find(o => o.codigo === codigo) ?? null
  return <Autocomplete
    options={opciones} value={valor} disabled={bloqueado}
    getOptionLabel={etiqueta} getOptionKey={o => o.codigo}
    isOptionEqualToValue={(a, b) => a.codigo === b.codigo}
    onChange={(_, v) => cambiar(v?.codigo ?? '')} noOptionsText="Sin coincidencias"
    renderInput={params => <TextField {...params} label={titulo} required
      error={!!codigo && !valor} helperText={codigo && !valor ? `Valor guardado no disponible: ${codigo}. Selecciona otro.` : undefined} />}
  />
}
function VistaPrevia({ datos, valido, instante }: { datos: DatosRegionalizacion; valido: boolean; instante: Date }) {
  let resultado: ReturnType<typeof vistaPreviaRegional> | undefined
  if (valido) {
    try { resultado = vistaPreviaRegional(datos, instante) } catch { /* El navegador puede tener un catálogo diferente al JDK. */ }
  }
  return <Card variant="outlined"><CardContent><Stack spacing={2}>
    <Typography variant="h6">Vista previa de formatos</Typography><Divider />
    {!valido ? <Typography color="text.secondary">Selecciona todos los valores para ver la muestra.</Typography>
      : !resultado ? <Alert severity="warning">El navegador no admite alguno de los formatos seleccionados. Revisa la selección.</Alert>
      : <>
        {!resultado.localeReconocido && <Alert severity="warning">El navegador utilizará un formato regional alternativo para esta muestra.</Alert>}
        <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, 1fr)' }, gap: 2 }}>
          {[['Fecha', resultado.fecha], ['Hora', resultado.hora], ['Importe de ejemplo', resultado.importe], ['Número decimal', resultado.numero]].map(([nombre, valor]) =>
            <Box key={nombre} sx={{ border: '1px solid', borderColor: 'divider', borderRadius: 2, p: 2, overflowWrap: 'anywhere' }}>
              <Typography variant="caption" color="text.secondary">{nombre}</Typography>
              <Typography variant="h6">{valor}</Typography>
            </Box>)}
        </Box>
      </>}
    <Typography variant="body2" color="text.secondary">Muestra de la fecha y hora al abrir el formulario. Cambia los formatos para comparar. No convierte importes ni modifica datos existentes.</Typography>
  </Stack></CardContent></Card>
}
function Formulario({ inicial, catalogos }: { inicial: DatosRegionalizacion | null; catalogos: CatalogosRegionales }) {
  const cliente = useQueryClient()
  const [guardados, setGuardados] = useState(inicial)
  const [datos, setDatos] = useState(inicial ?? VACIA)
  const [instante] = useState(() => new Date())
  const [mensaje, setMensaje] = useState('')
  const mutacion = useMutation({
    mutationFn: guardarRegionalizacion, retry: false,
    onSuccess: async resultado => {
      await cliente.cancelQueries({ queryKey: REGIONALIZACION_QUERY_KEY })
      cliente.setQueryData(REGIONALIZACION_QUERY_KEY, resultado)
      setGuardados(resultado)
      setDatos(resultado)
      setMensaje('Configuración regional guardada correctamente.')
    },
  })
  const valido = regionalizacionValida(datos, catalogos)
  const modificado = JSON.stringify(datos) !== JSON.stringify(guardados ?? VACIA)
  const bloqueado = mutacion.isPending
  function cambiar<K extends keyof DatosRegionalizacion>(campo: K, valor: DatosRegionalizacion[K]) {
    setDatos(actual => ({ ...actual, [campo]: valor }))
    setMensaje('')
    mutacion.reset()
  }
  function guardar(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    if (!valido || !modificado || bloqueado) return
    if (guardados && datos.moneda !== guardados.moneda && !window.confirm('¿Cambiar la moneda institucional? No se convertirán importes existentes.')) return
    setMensaje('')
    mutacion.mutate(datos)
  }
  return <form onSubmit={guardar}><Stack spacing={3}>
    <Alert severity={guardados ? 'info' : 'warning'}>{guardados ? 'Preferencias regionales configuradas. La aplicación general de formatos se incorporará en la siguiente etapa.' : 'Aún no hay preferencias regionales guardadas. Selecciona los valores de tu institución.'}</Alert>
    {modificado && <Alert severity="warning">Tienes cambios sin guardar.</Alert>}
    {mensaje && <Alert severity="success">{mensaje}</Alert>}
    {mutacion.isError && <Alert severity="error">{mutacion.error.message}</Alert>}
    <Card variant="outlined"><CardContent><Stack spacing={3}>
      <Typography variant="h6">Ubicación y configuración regional</Typography><Divider />
      <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: 'repeat(2, minmax(0, 1fr))' }, gap: 3 }}>
        <Selector titulo="País" opciones={catalogos.paises} codigo={datos.pais} cambiar={v => cambiar('pais', v)} bloqueado={bloqueado} />
        <Selector titulo="Configuración regional" opciones={catalogos.locales} codigo={datos.locale} cambiar={v => cambiar('locale', v)} bloqueado={bloqueado} />
        <Selector titulo="Moneda institucional" opciones={catalogos.monedas} codigo={datos.moneda} cambiar={v => cambiar('moneda', v)} bloqueado={bloqueado} />
        <Autocomplete options={catalogos.zonasHorarias} value={catalogos.zonasHorarias.includes(datos.zonaHoraria) ? datos.zonaHoraria : null}
          disabled={bloqueado} noOptionsText="Sin coincidencias" onChange={(_, v) => cambiar('zonaHoraria', v ?? '')}
          renderInput={params => <TextField {...params} required label="Zona horaria" error={!!datos.zonaHoraria && !catalogos.zonasHorarias.includes(datos.zonaHoraria)}
            helperText={datos.zonaHoraria && !catalogos.zonasHorarias.includes(datos.zonaHoraria) ? `Valor guardado no disponible: ${datos.zonaHoraria}` : undefined} />} />
      </Box>
      <Typography variant="body2" color="text.secondary">El locale define los formatos, no traduce la interfaz. Los catálogos pueden incluir monedas históricas y alias de zonas horarias.</Typography>
    </Stack></CardContent></Card>
    <Card variant="outlined"><CardContent><Stack spacing={2}>
      <Typography variant="h6">Formatos de fecha y hora</Typography><Divider />
      <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, minmax(0, 1fr))' }, gap: 2 }}>
        <TextField select label="Formato de fecha" value={datos.formatoFecha} disabled={bloqueado} onChange={e => cambiar('formatoFecha', e.target.value as FormatoFecha)}>
          {catalogos.formatosFecha.map(f => <MenuItem key={f} value={f}>{f}</MenuItem>)}
        </TextField>
        <TextField select label="Formato de hora" value={datos.formatoHora} disabled={bloqueado} onChange={e => cambiar('formatoHora', Number(e.target.value) as FormatoHora)}>
          {catalogos.formatosHora.map(h => <MenuItem key={h} value={h}>{h} horas</MenuItem>)}
        </TextField>
      </Box>
    </Stack></CardContent></Card>
    <VistaPrevia datos={datos} valido={valido} instante={instante} />
    <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2} sx={{ justifyContent: 'flex-end' }}>
      <Button variant="outlined" disabled={bloqueado || !modificado} onClick={() => { setDatos(guardados ?? VACIA); setMensaje(''); mutacion.reset() }}>Descartar cambios</Button>
      <Button type="submit" variant="contained" disabled={!valido || !modificado || bloqueado}>{bloqueado ? 'Guardando…' : 'Guardar configuración'}</Button>
    </Stack>
  </Stack></form>
}
export default function RegionalizacionPage() {
  const regional = useQuery({ queryKey: REGIONALIZACION_QUERY_KEY, queryFn: ({ signal }) => getRegionalizacion(signal), retry: false, refetchOnWindowFocus: false, refetchOnReconnect: false })
  const catalogos = useQuery({ queryKey: CATALOGOS_REGIONALES_QUERY_KEY, queryFn: ({ signal }) => getCatalogosRegionales(signal), retry: false, staleTime: Infinity, refetchOnWindowFocus: false })
  return <Stack spacing={3}>
    <Box>
      <Typography variant="overline" color="text.secondary">ADMINISTRACIÓN / CONFIGURACIÓN / REGIONALIZACIÓN</Typography>
      <Stack direction="row" spacing={1} sx={{ alignItems: 'center' }}><LanguageIcon color="primary" fontSize="large" /><Typography variant="h4">Regionalización</Typography></Stack>
      <Typography color="text.secondary" sx={{ mt: 1 }}>Administra las preferencias regionales de tu institución.</Typography>
      <Button component="a" href="/configuracion" sx={{ mt: 1 }}>Volver a configuración</Button>
    </Box>
    {regional.isError || catalogos.isError ? <Alert severity="error" action={<Button color="inherit" onClick={() => { void regional.refetch(); void catalogos.refetch() }}>Reintentar</Button>}>
      {regional.error?.message ?? catalogos.error?.message ?? 'No se pudieron consultar las preferencias.'}
    </Alert> : regional.isPending || catalogos.isPending ? <Box sx={{ textAlign: 'center', p: 4 }}><CircularProgress /></Box>
      : <Formulario inicial={regional.data} catalogos={catalogos.data} />}
  </Stack>
}
