import { useState, type FormEvent } from 'react'
import { Accordion, AccordionDetails, AccordionSummary, Alert, Autocomplete, Box, Button, Card, CardContent, Chip, CircularProgress, Dialog, DialogActions, DialogContent, DialogTitle, Divider, MenuItem, Stack, TextField, Typography } from '@mui/material'
import useMediaQuery from '@mui/material/useMediaQuery'
import { useTheme } from '@mui/material/styles'
import BusinessIcon from '@mui/icons-material/Business'
import ExpandMoreIcon from '@mui/icons-material/ExpandMore'
import NavegacionInfra, { type VistaDirectorio } from '../components/NavegacionInfra'
import AvisoOperacion from '../components/AvisoOperacion'
import { TiposAmbientePage } from './InfraestructuraPage'
import { useMutation, useQueries, useQuery, useQueryClient } from '@tanstack/react-query'
import { eliminarSede, getSedes, modificarSede, SEDES_QUERY_KEY, type DatosSedeEntrada, type OperacionSede, type Sede } from '../api/sedesApi'
import { CATALOGOS_REGIONALES_QUERY_KEY, getCatalogosRegionales, type OpcionRegional } from '../api/regionalizacionApi'
import LocalesPage from './LocalesPage'
import { getLocales, localesKey } from '../api/localesApi'
import { useRegionalizacion } from '../../../shared/regionalizacion/regionalizacionContext'

type FormularioSede = { codigo: string; nombre: string; pais: string; localidad: string }
function iniciar(sede: Sede | null, pais: string): FormularioSede {
  const d = sede?.datos
  return { codigo: d?.codigo ?? '', nombre: d?.nombre ?? '', pais: d?.pais ?? pais, localidad: d?.localidad ?? '' }
}
function preparar(f: FormularioSede, paises: OpcionRegional[], nueva: boolean): DatosSedeEntrada {
  const nombre = f.nombre.trim(), localidad = f.localidad.trim()
  if (!nombre || nombre.length > 255 || !paises.some(p => p.codigo === f.pais)) throw new Error('Indica nombre y país.')
  if (localidad.length > 150) throw new Error('La ciudad admite hasta 150 caracteres.')
  if (nueva && !/\p{L}/u.test(localidad || nombre)) throw new Error('Indica un nombre o ciudad con letras para generar el código.')
  return { nombre, pais: f.pais, localidad: localidad || null }
}
const columnas = { display: 'grid', gridTemplateColumns: { xs: '1fr', md: 'repeat(2, minmax(0, 1fr))' }, gap: 2 }
function Editor({ sede, paises, pais, ocupado, guardando, guardar, cerrar }: { sede: Sede | null; paises: OpcionRegional[]; pais: string; ocupado: boolean; guardando: boolean; guardar: (o: OperacionSede) => void; cerrar: () => void }) {
  const [f, setF] = useState(() => iniciar(sede, pais))
  const [error, setError] = useState('')
  const cambiar = (c: keyof FormularioSede, v: string) => { setF(a => ({ ...a, [c]: v })); setError('') }
  function enviar(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    if (ocupado) return
    try { const datos = preparar(f, paises, !sede); guardar(sede ? { tipo: 'editar', id: sede.idSede, datos } : { tipo: 'crear', datos }) }
    catch (e) { setError(e instanceof Error ? e.message : 'Revisa el formulario.') }
  }
  return <form onSubmit={enviar}><Stack spacing={3}>
    {error && <Alert severity="warning">{error}</Alert>}
    <Typography sx={{ fontWeight: 600 }}>Información general</Typography>
    <Box sx={columnas}>
      <TextField label="Código de sede" value={sede ? f.codigo : 'Automático al guardar'} disabled helperText={sede ? 'El código asignado se conserva.' : 'Prefijo de ciudad o nombre y correlativo institucional.'} />
      <TextField required label="Nombre" value={f.nombre} onChange={e => cambiar('nombre', e.target.value)} disabled={ocupado} slotProps={{ htmlInput: { maxLength: 255 } }} />
    </Box>
    <Divider /><Typography sx={{ fontWeight: 600 }}>Referencia organizativa</Typography>
    <Autocomplete options={paises} value={paises.find(p => p.codigo === f.pais) ?? null} disabled={ocupado}
      getOptionLabel={p => `${p.nombre} (${p.codigo})`} getOptionKey={p => p.codigo} isOptionEqualToValue={(a, b) => a.codigo === b.codigo}
      onChange={(_, p) => cambiar('pais', p?.codigo ?? '')} renderInput={p => <TextField {...p} required label="País" />} />
    <TextField fullWidth label="Ciudad / Pueblo de referencia (opcional)" value={f.localidad} disabled={ocupado}
      onChange={e => cambiar('localidad', e.target.value)} slotProps={{ htmlInput: { maxLength: 150 } }}
      helperText="Si se omite, el código se deriva del nombre de la sede." />
    <Alert severity="info">Una sede puede operar sin locales físicos. Las direcciones, distritos, coordenadas y contactos se administrarán en Locales.</Alert>
    <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2} sx={{ justifyContent: 'flex-end' }}>
      <Button disabled={guardando} variant="outlined" onClick={cerrar}>Cancelar</Button>
      <Button disabled={ocupado} type="submit" variant="contained">{guardando ? 'Guardando…' : 'Guardar sede'}</Button>
    </Stack>
  </Stack></form>
}
function DirectorioSedes() {
  const tema = useTheme()
  const pantallaCompleta = useMediaQuery(tema.breakpoints.down('sm'))
  const cliente = useQueryClient()
  const { consulta, fechaHora, numero } = useRegionalizacion()
  const listado = useQuery({ queryKey: SEDES_QUERY_KEY, queryFn: ({ signal }) => getSedes(signal), retry: false })
  const catalogos = useQuery({ queryKey: CATALOGOS_REGIONALES_QUERY_KEY, queryFn: ({ signal }) => getCatalogosRegionales(signal), retry: false, staleTime: Infinity })
  const [busqueda, setBusqueda] = useState(''), [estado, setEstado] = useState('todos')
  const [editor, setEditor] = useState<Sede | 'nuevo' | null>(null)
  const [porEliminar, setPorEliminar] = useState<Sede | null>(null)
  const [mensaje, setMensaje] = useState('')
  const [aviso, setAviso] = useState<string | null>(null)
  const [reconsultar, setReconsultar] = useState(false)
  const mutacion = useMutation({ mutationFn: modificarSede, retry: false,
    onSuccess: async (sedeGuardada, o) => {
      if (o.tipo === 'crear' || o.tipo === 'editar') setEditor(null)
      setMensaje(o.tipo === 'crear' ? `Sede registrada con código ${sedeGuardada.datos.codigo}.` : 'Operación realizada correctamente.')
      await cliente.invalidateQueries({ queryKey: SEDES_QUERY_KEY })
    }, onError: (error) => { setEditor(null); setReconsultar(true); setAviso(error.message) } })
  const baja = useMutation({ mutationFn: eliminarSede, retry: false,
    onSuccess: async () => {
      setPorEliminar(null)
      setMensaje('Sede eliminada del directorio. Se conserva su historial.')
      await cliente.invalidateQueries({ queryKey: SEDES_QUERY_KEY })
    }, onError: (error) => { setPorEliminar(null); setReconsultar(true); setAviso(error.message) } })
  const sedes = listado.data ?? [], activas = sedes.filter(s => s.activo).length
  const consultasLocales = useQueries({ queries: sedes.map(s => ({ queryKey: localesKey(s.idSede), queryFn: ({ signal }: { signal: AbortSignal }) => getLocales(s.idSede, signal), retry: false })) })
  const localesPorSede = new Map(sedes.map((s, i) => [s.idSede, consultasLocales[i]]))
  const visibles = sedes.filter(s => `${s.datos.codigo} ${s.datos.nombre} ${s.datos.localidad ?? ''}`.toLocaleLowerCase().includes(busqueda.trim().toLocaleLowerCase()) && (estado === 'todos' || (estado === 'activas' ? s.activo : !s.activo)))
  const ocupado = mutacion.isPending || baja.isPending || listado.isFetching || reconsultar || listado.isError
  function operar(o: OperacionSede) { if (ocupado) return; setMensaje(''); mutacion.mutate(o) }
  function abrir(s: Sede | 'nuevo') { setMensaje(''); mutacion.reset(); setEditor(s) }
  async function actualizar() { const r = await listado.refetch(); await cliente.invalidateQueries({ queryKey: ['core', 'locales'] }); if (r.isSuccess) { setReconsultar(false); baja.reset(); mutacion.reset() } }
  function accion(s: Sede, tipo: 'estado' | 'principal') {
    if (!window.confirm(tipo === 'principal' ? `¿Designar ${s.datos.nombre} como sede principal? Se sustituirá la anterior.` : `¿${s.activo ? 'Desactivar' : 'Activar'} ${s.datos.nombre}?`)) return
    operar(tipo === 'principal' ? { tipo, id: s.idSede } : { tipo, id: s.idSede, activo: !s.activo })
  }
  return <Stack spacing={3}>
    <Box><Typography variant="overline" color="text.secondary">ADMINISTRACIÓN / SEDES</Typography><Stack direction="row" spacing={1} sx={{ alignItems: 'center' }}><BusinessIcon color="primary" fontSize="large" /><Typography variant="h4">Sedes institucionales</Typography></Stack><Typography color="text.secondary">Administra el directorio, la sede principal y los estados operativos.</Typography></Box>
    {mensaje && <Alert severity="success">{mensaje}</Alert>}
    <AvisoOperacion mensaje={aviso} cerrar={() => { setAviso(null); if (reconsultar) void actualizar() }} />
    {reconsultar && !aviso && <Alert severity="warning">Actualiza el listado si la consulta no se ha completado.</Alert>}
    <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: 'repeat(3, minmax(0, 1fr))' }, gap: 2 }}>
      {([['Total de sedes', sedes.length], ['Activas', activas], ['Inactivas', sedes.length - activas]] as const).map(([t, v]) => <Card key={t} variant="outlined"><CardContent><Typography color="text.secondary">{t}</Typography><Typography variant="h4">{listado.isSuccess ? numero(v) : '—'}</Typography></CardContent></Card>)}
    </Box>
    <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}><Button variant="outlined" disabled={listado.isFetching || mutacion.isPending || baja.isPending} onClick={() => void actualizar()}>Actualizar listado</Button><Button variant="contained" disabled={ocupado || !listado.isSuccess || !catalogos.isSuccess || editor !== null} onClick={() => abrir('nuevo')}>Nueva sede</Button></Stack>
    {catalogos.isError && <Alert severity="error" action={<Button onClick={() => void catalogos.refetch()}>Reintentar</Button>}>No se pudo consultar el catálogo de países.</Alert>}
    {editor !== null && catalogos.isSuccess && <Dialog open fullWidth maxWidth="md" fullScreen={pantallaCompleta} scroll="paper" aria-labelledby="editor-sede-titulo" onClose={(_, motivo) => { if (!mutacion.isPending && motivo !== 'backdropClick') setEditor(null) }}>
      <DialogTitle id="editor-sede-titulo">{editor === 'nuevo' ? 'Registrar sede' : 'Editar sede'}</DialogTitle>
      <DialogContent dividers>
        <Stack spacing={2}>
          {mutacion.isError && <Alert severity="error">{mutacion.error.message} Cierra el formulario y actualiza el directorio antes de reintentar.</Alert>}
          <Editor key={editor === 'nuevo' ? 'nuevo' : editor.idSede} sede={editor === 'nuevo' ? null : editor} paises={catalogos.data.paises} pais={consulta.data?.pais ?? ''} ocupado={ocupado} guardando={mutacion.isPending} guardar={operar} cerrar={() => setEditor(null)} />
        </Stack>
      </DialogContent>
    </Dialog>}
    {porEliminar && <Dialog open fullWidth maxWidth="xs" aria-labelledby="eliminar-sede-titulo" onClose={() => { if (!baja.isPending) setPorEliminar(null) }}>
      <DialogTitle id="eliminar-sede-titulo">Eliminar sede</DialogTitle>
      <DialogContent dividers><Stack spacing={2}>
        <Typography sx={{ overflowWrap: 'anywhere' }}>¿Eliminar {porEliminar.datos.nombre} ({porEliminar.datos.codigo}) del directorio?</Typography>
        <Alert severity="warning">Se conservarán el código y el historial. No podrás recuperar esta sede desde el directorio.</Alert>
      </Stack></DialogContent>
      <DialogActions>
        <Button autoFocus disabled={baja.isPending} onClick={() => setPorEliminar(null)}>Cancelar</Button>
        <Button color="error" variant="contained" disabled={ocupado} onClick={() => { setMensaje(''); baja.mutate(porEliminar.idSede) }}>{baja.isPending ? 'Eliminando…' : 'Eliminar sede'}</Button>
      </DialogActions>
    </Dialog>}
    <Card variant="outlined"><CardContent><Stack spacing={2}>
      <Typography variant="h6">Directorio institucional</Typography>
      {listado.isPending ? <CircularProgress size={24} /> : listado.isError ? <Alert severity="error">{listado.error.message}</Alert> : <>
        <Box sx={columnas}><TextField label="Buscar por código, nombre o localidad" value={busqueda} onChange={e => setBusqueda(e.target.value)} /><TextField select label="Estado" value={estado} onChange={e => setEstado(e.target.value)}>{[['todos', 'Todas'], ['activas', 'Activas'], ['inactivas', 'Inactivas']].map(([v, t]) => <MenuItem key={v} value={v}>{t}</MenuItem>)}</TextField></Box>
        {!visibles.length && <Typography color="text.secondary">{sedes.length ? 'No se encontraron coincidencias.' : 'Todavía no hay sedes registradas.'}</Typography>}
        {visibles.map(s => { const q = localesPorSede.get(s.idSede); const total = q?.isSuccess ? q.data.length : null; const activos = q?.isSuccess ? q.data.filter(l => l.activo).length : null; return <Box key={s.idSede}><Divider sx={{ mb: 2 }} /><Stack spacing={1}>
          <Stack direction="row" spacing={1} sx={{ alignItems: 'center', flexWrap: 'wrap', overflowWrap: 'anywhere' }}><Typography variant="h6" sx={{ flexGrow: 1 }}>{s.datos.nombre}</Typography>{s.principal && <Chip size="small" color="primary" label="Principal" />}<Chip size="small" color={s.activo ? 'success' : 'default'} label={s.activo ? 'Activa' : 'Inactiva'} /></Stack>
          <Typography color="text.secondary">{s.datos.codigo} · {catalogos.data?.paises.find(p => p.codigo === s.datos.pais)?.nombre ?? s.datos.pais}{s.datos.localidad ? ` · ${s.datos.localidad}` : ''}</Typography>
          <Typography variant="caption" color="text.secondary">Actualización: {fechaHora(s.fechaActualizacion)} · Usuario {numero(s.actualizadoPor)}</Typography>
          <Typography color="text.secondary" variant="body2">{total === null ? (q?.isError ? 'Locales: no disponibles' : 'Consultando locales…') : `${numero(total)} locales vigentes · ${numero(activos ?? 0)} activos`}</Typography>
          <Accordion disableGutters variant="outlined"><AccordionSummary expandIcon={<ExpandMoreIcon />}><Typography variant="body2">Ver locales ({total === null ? '—' : numero(total)})</Typography></AccordionSummary><AccordionDetails><Stack spacing={1}>
            {q?.isSuccess ? q.data.length ? q.data.map(l => <Box key={l.idLocal} sx={{ pl: 2, borderLeft: '2px solid', borderColor: 'divider' }}><Stack direction="row" spacing={1} sx={{ alignItems: 'center', flexWrap: 'wrap' }}><Button href={`/sedes?locales=${s.idSede}&infraestructura=${l.idLocal}`} sx={{ textTransform: 'none', textAlign: 'left' }}>{l.datos.nombre} ({l.datos.direccion})</Button><Chip size="small" label={l.activo ? 'Activo' : 'Inactivo'} color={l.activo ? 'success' : 'default'} /></Stack></Box>) : <Typography color="text.secondary">Sin locales registrados.</Typography> : <Typography color="text.secondary">Locales sin confirmar.</Typography>}
          </Stack></AccordionDetails></Accordion>
          <Stack direction="row" spacing={1} sx={{ flexWrap: 'wrap', rowGap: 1 }}>
            <Button size="small" variant="contained" href={`/sedes?locales=${s.idSede}`}>Administrar locales</Button>
            <Button size="small" variant="outlined" disabled={ocupado || editor !== null || !catalogos.isSuccess} onClick={() => abrir(s)}>Editar</Button>
            <Button size="small" disabled={ocupado || editor !== null || s.principal || !s.activo} onClick={() => accion(s, 'principal')}>Designar principal</Button>
            <Button size="small" color={s.activo ? 'warning' : 'primary'} disabled={ocupado || editor !== null} onClick={() => { if (s.principal || (s.activo && (activos === null || activos > 0))) { setAviso(s.principal ? 'Designa otra sede principal primero.' : activos === null ? 'No se han podido confirmar los locales. Actualiza el listado.' : `No se puede desactivar ${s.datos.nombre}: tiene ${numero(activos)} locales activos.`); return } accion(s, 'estado') }}>{s.activo ? 'Desactivar' : 'Activar'}</Button>
            <Button size="small" color="error" disabled={ocupado || editor !== null || porEliminar !== null} onClick={() => { if (s.activo || s.principal || total === null || total > 0) { setAviso(total === null ? 'No se han podido confirmar los locales. Actualiza el listado.' : total > 0 ? `No se puede eliminar ${s.datos.nombre}: tiene ${numero(total)} locales vigentes.` : 'Desactiva la sede y retira su condición de principal primero.'); return } baja.reset(); setMensaje(''); setPorEliminar(s) }}>Eliminar</Button>
          </Stack>
          {activos !== null && activos > 0 && <Typography variant="caption" color="text.secondary">Desactiva primero los locales activos de esta sede.</Typography>}
          {total !== null && total > 0 && <Typography variant="caption" color="text.secondary">Para eliminar la sede, elimina antes sus locales vigentes.</Typography>}
          {s.principal && <Typography variant="caption" color="text.secondary">Designa otra sede principal antes de desactivar o eliminar esta.</Typography>}
        </Stack></Box>})}
        <Typography variant="caption">{numero(visibles.length)} de {numero(sedes.length)} sedes</Typography>
      </>}
    </Stack></CardContent></Card>
  </Stack>
}

export default function SedesPage() {
  const p = new URLSearchParams(window.location.search)
  const valor = p.get('locales'), local = p.get('infraestructura')
  const idSede = valor === null ? undefined : Number(valor)
  const idLocal = local === null ? undefined : Number(local)
  const valido = (v: string | null, n: number | undefined) => v === null || (/^[1-9][0-9]*$/.test(v) && Number.isSafeInteger(n))
  if (!valido(valor, idSede) || !valido(local, idLocal)) return <Alert severity="warning" action={<Button href="/sedes">Volver a sedes</Button>}>Identificador no válido.</Alert>
  const vista: VistaDirectorio = p.get('tiposAmbiente') === '1' ? 'tipos' : local !== null || p.get('vista') === 'edificios' ? 'edificios' : valor !== null || p.get('vista') === 'locales' ? 'locales' : 'sedes'
  return <Stack spacing={2}>
    <NavegacionInfra vista={vista} idSede={idSede} idLocal={idLocal} />
    {vista === 'sedes' ? <DirectorioSedes /> : vista === 'tipos' ? <TiposAmbientePage /> : idSede === undefined ? <Alert severity="info">Selecciona una sede para continuar.</Alert> : vista === 'edificios' && idLocal === undefined ? <Alert severity="info">Selecciona un local para consultar sus edificios y ambientes.</Alert> : <LocalesPage key={`${idSede}/${idLocal ?? ''}`} idSede={idSede} />}
  </Stack>
}
