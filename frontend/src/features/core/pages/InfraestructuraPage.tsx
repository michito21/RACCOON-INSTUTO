import { useState, type FormEvent } from 'react'
import AvisoOperacion from '../components/AvisoOperacion'
import { Alert, Box, Button, Card, CardContent, Chip, CircularProgress, Dialog, DialogActions, DialogContent, DialogTitle, Divider, MenuItem, Stack, TextField, Typography } from '@mui/material'
import useMediaQuery from '@mui/material/useMediaQuery'
import { useTheme } from '@mui/material/styles'
import { useMutation, useQueries, useQuery, useQueryClient } from '@tanstack/react-query'
import { ConflictoInfra, ambientesLocalInfra, edificiosInfra, getInfra, hijosInfra, infraKey, INFRA_QUERY_KEY, modificarInfra, tiposInfra, type ClaseInfra, type DatosInfra, type EstadoInfra, type OperacionInfra, type RecursoInfra, type RegistroInfra } from '../api/infraestructuraApi'
import { getLocales, localesKey } from '../api/localesApi'
import { getSedes, SEDES_QUERY_KEY } from '../api/sedesApi'
import { useRegionalizacion } from '../../../shared/regionalizacion/regionalizacionContext'

const etiquetas = {
  edificio: { uno: 'edificio', varios: 'Edificios', nuevo: 'Nuevo edificio' },
  nivel: { uno: 'nivel', varios: 'Niveles', nuevo: 'Nuevo nivel' },
  ambiente: { uno: 'ambiente', varios: 'Ambientes', nuevo: 'Nuevo ambiente' },
  tipo: { uno: 'tipo de ambiente', varios: 'Tipos de ambiente', nuevo: 'Nuevo tipo' },
}
const estadoTexto: Record<EstadoInfra, string> = { ACTIVO: 'Activo', INACTIVO: 'Inactivo', MANTENIMIENTO: 'Mantenimiento' }
const columnas = { display: 'grid', gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, minmax(0, 1fr))' }, gap: 2 }
function numeroEntero(v: string, minimo: number, requerido: boolean): number | null {
  if (!v.trim() && !requerido) return null
  if (!/^-?\d+$/.test(v.trim()) || !Number.isInteger(Number(v)) || Number(v) < minimo || Number(v) > 2147483647) throw new Error('Indica un número entero dentro del rango permitido.')
  return Number(v)
}
type Ubicacion = { id: number; nombre: string }
function Editor({ clase, actual, tipos, ocupado, guardando, guardar, cerrar, ubicaciones }: { clase: ClaseInfra; actual: RegistroInfra | null; tipos: RegistroInfra[]; ocupado: boolean; guardando: boolean; guardar: (datos: DatosInfra) => void; cerrar: () => void; ubicaciones?: Ubicacion[] }) {
  const [nivel, setNivel] = useState('')
  const [avanzado, setAvanzado] = useState(false)
  const [nombre, setNombre] = useState(actual?.nombre ?? '')
  const [descripcion, setDescripcion] = useState(actual?.descripcion ?? '')
  const [codigo, setCodigo] = useState(actual?.codigo ?? '')
  const [orden, setOrden] = useState(String(actual?.orden ?? 0))
  const [tipo, setTipo] = useState(String(actual?.idTipoAmbiente ?? ''))
  const [aforo, setAforo] = useState(actual?.aforoMaximo?.toString() ?? '')
  const [capacidad, setCapacidad] = useState(actual?.capacidadAcademica?.toString() ?? '')
  const [error, setError] = useState('')
  const maxNombre = clase === 'tipo' ? 150 : 255
  function enviar(e: FormEvent<HTMLFormElement>) {
    e.preventDefault(); if (ocupado) return
    try {
      if (!nombre.trim() || nombre.trim().length > maxNombre || descripcion.trim().length > 500) throw new Error('Revisa el nombre y la descripción.')
      const datos: DatosInfra = { nombre: nombre.trim(), descripcion: descripcion.trim() || null }
      if (clase === 'tipo' && !actual) { if (!/^[A-Z0-9]{1,10}$/.test(codigo)) throw new Error('El código debe tener de 1 a 10 caracteres alfanuméricos.'); datos.codigo = codigo }
      if (clase === 'nivel') datos.orden = numeroEntero(orden, -2147483648, true) ?? 0
      if (clase === 'ambiente') {
        const idTipo = actual?.idTipoAmbiente ?? Number(tipo)
        if (!idTipo || (!actual && !tipos.some(t => t.id === idTipo && t.estado === 'ACTIVO'))) throw new Error('Selecciona un tipo de ambiente activo.')
        datos.idTipoAmbiente = idTipo
        datos.aforoMaximo = numeroEntero(aforo, 1, false)
        datos.capacidadAcademica = numeroEntero(capacidad, 0, false)
        if (datos.aforoMaximo !== null && datos.capacidadAcademica !== null && datos.capacidadAcademica > datos.aforoMaximo) throw new Error('La capacidad académica no puede superar el aforo máximo.')
      }
      if (ubicaciones && !actual) {
        if (nivel && !ubicaciones.some(u => u.id === Number(nivel))) throw new Error('Selecciona una ubicación disponible.')
        datos.idNivel = nivel ? Number(nivel) : null
      }
      setError(''); guardar(datos)
    } catch (e) { setError(e instanceof Error ? e.message : 'Revisa el formulario.') }
  }
  return <form onSubmit={enviar}><Stack spacing={2}>
    {error && <Alert severity="warning">{error}</Alert>}
    {(!ubicaciones || actual) && <TextField label="Código" value={clase === 'tipo' && !actual ? codigo : actual?.codigo ?? 'Automático al guardar'} required={clase === 'tipo' && !actual} disabled={ocupado || clase !== 'tipo' || !!actual} onChange={e => setCodigo(e.target.value.toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 10))} helperText={clase === 'tipo' && !actual ? 'Prefijo de los ambientes asociados. No se podrá cambiar.' : 'Código inmutable.'} />}
    <TextField required label="Nombre" value={nombre} disabled={ocupado} onChange={e => setNombre(e.target.value)} slotProps={{ htmlInput: { maxLength: maxNombre } }} />
    <TextField label="Descripción (opcional)" multiline minRows={2} value={descripcion} disabled={ocupado} onChange={e => setDescripcion(e.target.value)} slotProps={{ htmlInput: { maxLength: 500 } }} />
    {clase === 'nivel' && <TextField required label="Orden" value={orden} disabled={ocupado} onChange={e => setOrden(e.target.value)} helperText="Negativo: sótano; 0: planta baja; positivo: niveles superiores." />}
    {clase === 'ambiente' && <>
      {actual ? <TextField label="Tipo de ambiente" disabled value={tipos.find(t => t.id === actual.idTipoAmbiente)?.nombre ?? `Tipo ${actual.idTipoAmbiente}`} helperText="El tipo se conserva al editar." /> : <TextField select required label="Tipo de ambiente" value={tipo} disabled={ocupado} onChange={e => setTipo(e.target.value)}><MenuItem value="">Seleccionar</MenuItem>{tipos.filter(t => t.estado === 'ACTIVO').map(t => <MenuItem key={t.id} value={String(t.id)}>{t.codigo} — {t.nombre}</MenuItem>)}</TextField>}
      {ubicaciones && (actual ? <TextField label="Ubicación interna" value={actual.ubicacion ?? ''} disabled helperText="La ubicación se conserva al editar." /> : <>
        <Button size="small" variant="text" onClick={() => { setAvanzado(v => !v); setNivel('') }} disabled={ocupado}>{avanzado ? 'Ocultar ubicación avanzada' : 'Especificar edificio y piso (opcional)'}</Button>
        {avanzado && <TextField select label="Ubicación interna" value={nivel} disabled={ocupado} onChange={e => setNivel(e.target.value)} helperText="Solo aparecen edificios y pisos activos confirmados."><MenuItem value="">Sin ubicación especificada</MenuItem>{ubicaciones.map(u => <MenuItem key={u.id} value={String(u.id)}>{u.nombre}</MenuItem>)}</TextField>}
      </>)}
      <Box sx={columnas}><TextField label="Aforo máximo (opcional)" value={aforo} disabled={ocupado} onChange={e => setAforo(e.target.value)} slotProps={{ htmlInput: { inputMode: 'numeric' } }} /><TextField label="Capacidad académica (opcional)" value={capacidad} disabled={ocupado} onChange={e => setCapacidad(e.target.value)} slotProps={{ htmlInput: { inputMode: 'numeric' } }} /></Box>
      <Typography variant="caption" color="text.secondary">Los valores vacíos quedan sin definir; cero es válido solamente para la capacidad académica.</Typography>
    </>}
    <Stack direction="row" spacing={2} sx={{ justifyContent: 'flex-end' }}><Button disabled={guardando} onClick={cerrar}>Cancelar</Button><Button type="submit" variant="contained" disabled={ocupado}>Guardar</Button></Stack>
  </Stack></form>
}

type Confirmacion = { registro: RegistroInfra; estado: EstadoInfra | 'ELIMINAR' }
function Directorio({ recurso, padreActivo, tipos, tiposDisponibles, bloqueado = false, ubicaciones }: { recurso: RecursoInfra; padreActivo: boolean; tipos: RegistroInfra[]; tiposDisponibles: boolean; bloqueado?: boolean; ubicaciones?: Ubicacion[] }) {
  const cliente = useQueryClient(), { numero, fechaHora } = useRegionalizacion()
  const tema = useTheme(), pantallaCompleta = useMediaQuery(tema.breakpoints.down('sm'))
  const clase = recurso.clase, etiqueta = etiquetas[clase]
  const listado = useQuery({ queryKey: infraKey(recurso), queryFn: ({ signal }) => getInfra(recurso, signal), retry: false })
  const registros = (listado.data ?? []).filter(r => clase !== 'edificio' && clase !== 'nivel' || !r.esAutomatico)
  const dependencias = useQueries({ queries: registros.map(registro => {
    const hijo = hijosInfra(recurso, registro.id)
    return { queryKey: hijo ? infraKey(hijo) : [...INFRA_QUERY_KEY, 'sin-hijos', recurso.ruta, registro.id], queryFn: ({ signal }: { signal: AbortSignal }) => hijo ? getInfra(hijo, signal) : Promise.resolve([]), enabled: hijo !== null, retry: false }
  }) })
  const [busqueda, setBusqueda] = useState(''), [filtro, setFiltro] = useState('TODOS'), [filtroTipo, setFiltroTipo] = useState('TODOS')
  const [editor, setEditor] = useState<RegistroInfra | 'nuevo' | null>(null)
  const [confirmacion, setConfirmacion] = useState<Confirmacion | null>(null)
  const [expandido, setExpandido] = useState<number | null>(null)
  const [aviso, setAviso] = useState<string | null>(null)
  const [mensaje, setMensaje] = useState(''), [reconsultar, setReconsultar] = useState(false)
  const mutacion = useMutation({ mutationFn: (o: OperacionInfra) => modificarInfra(recurso, o), retry: false,
    onSuccess: async (r, o) => { setEditor(null); setConfirmacion(null); setMensaje(o.tipo === 'crear' ? `Registro creado: ${r?.codigo}.` : o.tipo === 'eliminar' ? 'Registro eliminado del directorio. Se conserva su historial.' : 'Operación realizada correctamente.'); await cliente.invalidateQueries({ queryKey: INFRA_QUERY_KEY }) },
    onError: (error, o) => {
      setEditor(null); setConfirmacion(null); setReconsultar(true)
      const nombre = o.tipo === 'crear' ? o.datos.nombre : registros.find(r => r.id === o.id)?.nombre ?? etiqueta.uno
      const dependiente = clase === 'tipo' ? 'ambientes asociados' : clase === 'edificio' ? 'niveles' : clase === 'nivel' ? 'ambientes' : 'registros asociados'
      const detalle = clase === 'tipo' && o.tipo === 'estado' && o.estado === 'INACTIVO' ? 'El tipo tiene ambientes activos o en mantenimiento, o su estado ha cambiado. Desactiva primero los ambientes asociados.'
        : o.tipo === 'eliminar' ? `Verifica que esté inactivo y que no tenga ${dependiente} vigentes.`
        : o.tipo === 'estado' && o.estado === 'INACTIVO' ? `Verifica si tiene ${dependiente} activos o en mantenimiento. Desactívalos primero.`
        : o.tipo === 'estado' ? 'Comprueba que las entidades superiores y el tipo de ambiente estén activos.'
        : o.tipo === 'crear' ? 'Verifica el código reservado y el estado de las entidades superiores.' : 'Comprueba que el registro siga disponible y que sus datos inmutables se conserven.'
      setAviso(error instanceof ConflictoInfra ? `No se pudo completar la operación sobre ${nombre}. ${detalle}` : error.message)
    } })
  const ocupado = bloqueado || mutacion.isPending || listado.isFetching || !listado.isSuccess || reconsultar
  const disponibles = clase !== 'ambiente' || tiposDisponibles
  const puedeCrear = padreActivo && disponibles && (clase !== 'ambiente' || tipos.some(t => t.estado === 'ACTIVO'))
  const visibles = registros.filter(r => `${r.codigo} ${r.nombre} ${r.nombreTipo ?? ''} ${r.ubicacion ?? ''}`.toLocaleLowerCase().includes(busqueda.trim().toLocaleLowerCase()) && (filtro === 'TODOS' || r.estado === filtro) && (filtroTipo === 'TODOS' || String(r.idTipoAmbiente) === filtroTipo))
  function operar(o: OperacionInfra) { if (ocupado) return; setMensaje(''); mutacion.mutate(o) }
  async function actualizar() { const r = await listado.refetch(); if (r.isSuccess) { await cliente.invalidateQueries({ queryKey: INFRA_QUERY_KEY }); setReconsultar(false); mutacion.reset() } }
  return <Card variant="outlined"><CardContent><Stack spacing={2}>
    <Typography variant="h6">{recurso.porLocal ? 'Directorio de ambientes' : etiqueta.varios}</Typography>
    {mensaje && <Alert severity="success">{mensaje}</Alert>}
    <AvisoOperacion mensaje={aviso} cerrar={() => { setAviso(null); if (reconsultar) void actualizar() }} />
    {reconsultar && !aviso && <Alert severity="warning">Si no se actualiza el directorio, utiliza Actualizar listado antes de continuar.</Alert>}
    {!padreActivo && <Alert severity="info">La entidad superior está inactiva. Puedes consultar y editar registros, pero no crear ni activar.</Alert>}
    {clase === 'ambiente' && !puedeCrear && padreActivo && <Alert severity="info">Se necesita consultar un tipo de ambiente activo para registrar nuevos ambientes.</Alert>}
    <Typography color="text.secondary">{listado.isSuccess ? `${numero(registros.length)} vigentes · ${numero(registros.filter(r => r.estado === 'ACTIVO').length)} activos${clase === 'ambiente' ? ` · ${numero(registros.filter(r => r.estado === 'MANTENIMIENTO').length)} en mantenimiento` : ''}` : 'Consultando directorio…'}</Typography>
    <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1}><Button variant="outlined" disabled={bloqueado || mutacion.isPending || listado.isFetching} onClick={() => void actualizar()}>Actualizar listado</Button><Button variant="contained" disabled={ocupado || !puedeCrear} onClick={() => { setMensaje(''); setEditor('nuevo') }}>{etiqueta.nuevo}</Button></Stack>
    {listado.isPending ? <CircularProgress size={24} /> : listado.isError ? <Alert severity="error">{listado.error.message}</Alert> : <>
      <Box sx={columnas}><TextField label="Buscar por código o nombre" value={busqueda} onChange={e => setBusqueda(e.target.value)} /><TextField select label="Estado" value={filtro} onChange={e => setFiltro(e.target.value)}><MenuItem value="TODOS">Todos</MenuItem><MenuItem value="ACTIVO">Activos</MenuItem><MenuItem value="INACTIVO">Inactivos</MenuItem>{clase === 'ambiente' && <MenuItem value="MANTENIMIENTO">Mantenimiento</MenuItem>}</TextField></Box>
      {recurso.porLocal && <TextField select label="Tipo de ambiente" value={filtroTipo} onChange={e => setFiltroTipo(e.target.value)}><MenuItem value="TODOS">Todos</MenuItem>{tipos.map(t => <MenuItem key={t.id} value={String(t.id)}>{t.nombre}</MenuItem>)}</TextField>}
      {!visibles.length && <Typography color="text.secondary">{registros.length ? 'No se encontraron coincidencias.' : 'Todavía no hay registros.'}</Typography>}
      {visibles.map(r => {
        const hijo = hijosInfra(recurso, r.id), consulta = dependencias[registros.indexOf(r)]
        const hijos = consulta?.data ?? [], conocido = !hijo || (consulta?.isSuccess && !consulta.isFetching)
        const operativos = hijos.some(h => h.estado !== 'INACTIVO')
        const tipoActivo = clase !== 'ambiente' || (tiposDisponibles && tipos.some(t => t.id === r.idTipoAmbiente && t.estado === 'ACTIVO'))
        const acciones: EstadoInfra[] = clase === 'ambiente' ? ['ACTIVO', 'MANTENIMIENTO', 'INACTIVO'] : ['ACTIVO', 'INACTIVO']
        return <Box key={r.id} sx={{ minWidth: 0 }}><Divider sx={{ mb: 2 }} /><Stack spacing={1.5}>
          <Stack direction="row" spacing={1} sx={{ alignItems: 'center', flexWrap: 'wrap', overflowWrap: 'anywhere' }}><Typography sx={{ flexGrow: 1, fontWeight: 600 }}>{r.nombre}</Typography><Chip size="small" label={estadoTexto[r.estado]} color={r.estado === 'ACTIVO' ? 'success' : r.estado === 'MANTENIMIENTO' ? 'warning' : 'default'} /></Stack>
          {recurso.porLocal ? <Typography color="text.secondary">{r.nombreTipo} · {r.ubicacion}</Typography> : <Typography color="text.secondary">{r.codigo}{clase === 'nivel' ? ` · Orden ${numero(r.orden ?? 0)}` : ''}{clase === 'ambiente' ? ` · ${tipos.find(t => t.id === r.idTipoAmbiente)?.nombre ?? `Tipo ${r.idTipoAmbiente}`}` : ''}</Typography>}
          {r.descripcion && <Typography sx={{ overflowWrap: 'anywhere' }}>{r.descripcion}</Typography>}
          {clase === 'ambiente' && <Typography>Aforo: {r.aforoMaximo === null ? 'Sin definir' : numero(r.aforoMaximo)} · Capacidad académica: {r.capacidadAcademica === null ? 'Sin definir' : numero(r.capacidadAcademica)}</Typography>}
          {hijo && <Typography variant="caption" color="text.secondary">{conocido ? `${numero(hijos.length)} ${etiquetas[hijo.clase].varios.toLocaleLowerCase()} vigentes · ${numero(hijos.filter(h => h.estado !== 'INACTIVO').length)} operativos` : 'Dependencias sin confirmar. Actualiza el listado.'}</Typography>}
          {!recurso.porLocal && <Typography variant="caption" color="text.secondary">Actualización: {fechaHora(r.fechaActualizacion)} · Usuario {numero(r.actualizadoPor)}</Typography>}
          <Stack direction="row" spacing={1} sx={{ flexWrap: 'wrap', rowGap: 1 }}>
            {hijo && <Button size="small" variant="outlined" disabled={mutacion.isPending} onClick={() => setExpandido(v => v === r.id ? null : r.id)}>{expandido === r.id ? 'Ocultar' : 'Administrar'} {etiquetas[hijo.clase].varios.toLocaleLowerCase()}</Button>}
            <Button size="small" variant="outlined" disabled={ocupado || !disponibles} onClick={() => { setMensaje(''); setEditor(r) }}>Editar</Button>
            {acciones.filter(e => e !== r.estado).map(e => <Button key={e} size="small" color={e === 'ACTIVO' ? 'primary' : 'warning'} disabled={ocupado} onClick={() => { if (e === 'INACTIVO' && (!conocido || operativos)) { setAviso(!conocido ? 'No se han podido confirmar las dependencias. Actualiza el listado.' : `No se puede desactivar ${r.nombre}: tiene ${numero(hijos.filter(h => h.estado !== 'INACTIVO').length)} ${hijo ? etiquetas[hijo.clase].varios.toLocaleLowerCase() : 'registros'} activos o en mantenimiento. Desactívalos primero.`); return } if (e !== 'INACTIVO' && (!padreActivo || !tipoActivo)) { setAviso('Activa primero las entidades superiores y el tipo de ambiente correspondiente.'); return } setConfirmacion({ registro: r, estado: e }) }}>{e === 'ACTIVO' ? 'Activar' : e === 'INACTIVO' ? 'Desactivar' : 'Mantenimiento'}</Button>)}
            <Button size="small" color="error" disabled={ocupado} onClick={() => { if (!conocido || hijos.length > 0 || r.estado !== 'INACTIVO') { setAviso(!conocido ? 'No se han podido confirmar las dependencias. Actualiza el listado.' : hijos.length > 0 ? `No se puede eliminar ${r.nombre}: tiene ${numero(hijos.length)} ${hijo ? etiquetas[hijo.clase].varios.toLocaleLowerCase() : 'registros'} vigentes. Elimínalos primero.` : `Desactiva ${r.nombre} antes de eliminarlo.${clase === 'tipo' ? ' Si tiene ambientes asociados, también deberán darse de baja primero.' : ''}`); return } setConfirmacion({ registro: r, estado: 'ELIMINAR' }) }}>Eliminar</Button>
          </Stack>
          {hijo && expandido === r.id && <Directorio key={hijo.ruta} recurso={hijo} padreActivo={padreActivo && r.estado === 'ACTIVO'} tipos={tipos} tiposDisponibles={tiposDisponibles} bloqueado={ocupado || editor !== null || confirmacion !== null} />}
        </Stack></Box>
      })}
      <Typography variant="caption">{numero(visibles.length)} de {numero(registros.length)} registros</Typography>
    </>}
    {editor !== null && <Dialog open fullWidth maxWidth="sm" fullScreen={pantallaCompleta} scroll="paper" onClose={(_, motivo) => { if (!mutacion.isPending && motivo !== 'backdropClick') setEditor(null) }}><DialogTitle>{editor === 'nuevo' ? etiqueta.nuevo : `Editar ${etiqueta.uno}`}</DialogTitle><DialogContent dividers><Editor key={editor === 'nuevo' ? 'nuevo' : editor.id} clase={clase} ubicaciones={ubicaciones} actual={editor === 'nuevo' ? null : editor} tipos={tipos} guardando={mutacion.isPending} ocupado={ocupado || (editor === 'nuevo' && !puedeCrear)} guardar={datos => operar(editor === 'nuevo' ? { tipo: 'crear', datos } : { tipo: 'editar', id: editor.id, datos })} cerrar={() => setEditor(null)} /></DialogContent></Dialog>}
    {confirmacion && <Dialog open fullWidth maxWidth="xs" onClose={() => { if (!mutacion.isPending) setConfirmacion(null) }}><DialogTitle>Confirmar operación</DialogTitle><DialogContent dividers><Stack spacing={2}><Typography sx={{ overflowWrap: 'anywhere' }}>{confirmacion.registro.nombre} ({confirmacion.registro.codigo}) — {confirmacion.estado === 'ELIMINAR' ? 'Eliminar del directorio' : estadoTexto[confirmacion.estado]}</Typography>{confirmacion.estado === 'ELIMINAR' && <Alert severity="warning">Se conservarán el código y el historial. No podrás recuperarlo desde el directorio.</Alert>}</Stack></DialogContent><DialogActions><Button autoFocus disabled={mutacion.isPending} onClick={() => setConfirmacion(null)}>Cancelar</Button><Button variant="contained" color={confirmacion.estado === 'ELIMINAR' ? 'error' : 'primary'} disabled={ocupado} onClick={() => operar(confirmacion.estado === 'ELIMINAR' ? { tipo: 'eliminar', id: confirmacion.registro.id } : { tipo: 'estado', id: confirmacion.registro.id, estado: confirmacion.estado })}>Confirmar</Button></DialogActions></Dialog>}
  </Stack></CardContent></Card>
}

export function TiposAmbientePage() {
  return <Stack spacing={3}><Box><Typography variant="overline" color="text.secondary" sx={{ display: 'block' }}>ADMINISTRACIÓN / CATÁLOGOS</Typography><Typography variant="h4">Tipos de ambiente</Typography><Typography color="text.secondary">Catálogo compartido por toda la institución. Los códigos se conservan y sirven de prefijo de los ambientes.</Typography></Box><Directorio recurso={tiposInfra} padreActivo tipos={[]} tiposDisponibles /></Stack>
}
export default function InfraestructuraPage({ idSede, idLocal }: { idSede: number; idLocal: number }) {
  const sedes = useQuery({ queryKey: SEDES_QUERY_KEY, queryFn: ({ signal }) => getSedes(signal), retry: false })
  const sede = sedes.data?.find(s => s.idSede === idSede)
  const locales = useQuery({ queryKey: localesKey(idSede), queryFn: ({ signal }) => getLocales(idSede, signal), enabled: !!sede, retry: false })
  const local = locales.data?.find(l => l.idLocal === idLocal)
  const tipos = useQuery({ queryKey: infraKey(tiposInfra), queryFn: ({ signal }) => getInfra(tiposInfra, signal), retry: false })
  const [avanzado, setAvanzado] = useState(false)
  const recursoEdificios = edificiosInfra(idSede, idLocal)
  const edificios = useQuery({ queryKey: infraKey(recursoEdificios), queryFn: ({ signal }) => getInfra(recursoEdificios, signal), enabled: !!local, retry: false })
  const reales = (edificios.data ?? []).filter(e => !e.esAutomatico && e.estado === 'ACTIVO')
  const niveles = useQueries({ queries: reales.map(e => {
    const recurso = hijosInfra(recursoEdificios, e.id)!
    return { queryKey: infraKey(recurso), queryFn: ({ signal }: { signal: AbortSignal }) => getInfra(recurso, signal), retry: false }
  }) })
  const ubicaciones = reales.flatMap((e, i) => niveles[i]?.isSuccess && !niveles[i].isFetching ? (niveles[i].data ?? []).filter(n => !n.esAutomatico && n.estado === 'ACTIVO').map(n => ({ id: n.id, nombre: `${e.nombre} / ${n.nombre}` })) : [])
  const bloqueado = !sedes.isSuccess || sedes.isFetching || !locales.isSuccess || locales.isFetching
  return <Stack spacing={3}>
    <Box><Typography variant="overline" color="text.secondary" sx={{ display: 'block' }}>ADMINISTRACIÓN / SEDES / LOCALES / AMBIENTES</Typography><Typography variant="h4">Ambientes del local</Typography>{sede && local && <Typography color="text.secondary">{sede.datos.nombre} / {local.datos.nombre} · {local.codigo} · {local.activo ? 'Activo' : 'Inactivo'}</Typography>}</Box>
    <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1}><Button variant="outlined" disabled={sedes.isFetching || locales.isFetching || tipos.isFetching} onClick={() => { void sedes.refetch(); if (sede) void locales.refetch(); void tipos.refetch() }}>Actualizar contexto</Button></Stack>
    {sedes.isError || locales.isError ? <Alert severity="error">{sedes.error?.message ?? locales.error?.message}</Alert> : sedes.isPending || (sede && locales.isPending) ? <CircularProgress size={24} /> : !sede || !local ? <Alert severity="warning">La sede o el local no están disponibles.</Alert> : <>
      {tipos.isError && <Alert severity="error" action={<Button onClick={() => void tipos.refetch()}>Reintentar</Button>}>No se pudo consultar el catálogo de tipos de ambiente.</Alert>}
      <Button variant="outlined" onClick={() => setAvanzado(v => !v)}>{avanzado ? 'Volver al directorio de ambientes' : 'Administrar edificios y pisos (avanzado)'}</Button>
      {!avanzado && (edificios.isError || niveles.some(q => q.isError)) && <Alert severity="warning">No se pudieron consultar todas las ubicaciones avanzadas. Puedes registrar ambientes sin indicar piso.</Alert>}
      {avanzado ? <Directorio key="avanzado" recurso={recursoEdificios} padreActivo={sede.activo && local.activo} tipos={tipos.data ?? []} tiposDisponibles={tipos.isSuccess && !tipos.isFetching} bloqueado={bloqueado} /> : <Directorio key="ambientes-local" recurso={ambientesLocalInfra(idSede, idLocal)} padreActivo={sede.activo && local.activo} tipos={tipos.data ?? []} tiposDisponibles={tipos.isSuccess && !tipos.isFetching} bloqueado={bloqueado} ubicaciones={ubicaciones} />}
    </>}
  </Stack>
}
