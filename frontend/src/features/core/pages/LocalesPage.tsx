import { useState, type FormEvent } from 'react'
import AvisoOperacion from '../components/AvisoOperacion'
import InfraestructuraPage, { TiposAmbientePage } from './InfraestructuraPage'
import { ambientesLocalInfra, edificiosInfra, getInfra, infraKey, INFRA_QUERY_KEY } from '../api/infraestructuraApi'
import { Accordion, AccordionDetails, AccordionSummary, Alert, Autocomplete, Box, Button, Card, CardContent, Chip, CircularProgress, Dialog, DialogActions, DialogContent, DialogTitle, Divider, MenuItem, Stack, TextField, Typography } from '@mui/material'
import useMediaQuery from '@mui/material/useMediaQuery'
import { useTheme } from '@mui/material/styles'
import BusinessIcon from '@mui/icons-material/Business'
import ExpandMoreIcon from '@mui/icons-material/ExpandMore'
import { useMutation, useQueries, useQuery, useQueryClient } from '@tanstack/react-query'
import { camposTextoOpcional, getLocales, localesKey, modificarLocal, type DatosLocal, type Local, type OperacionLocal } from '../api/localesApi'
import { getSedes, SEDES_QUERY_KEY, type Sede } from '../api/sedesApi'
import { CATALOGOS_REGIONALES_QUERY_KEY, getCatalogosRegionales, type OpcionRegional } from '../api/regionalizacionApi'
import { useRegionalizacion } from '../../../shared/regionalizacion/regionalizacionContext'

const columnas = { display: 'grid', gridTemplateColumns: { xs: '1fr', md: 'repeat(2, minmax(0, 1fr))' }, gap: 2 }
type Formulario = Record<keyof DatosLocal, string>
function iniciar(sede: Sede, local: Local | null): Formulario {
  const d = local?.datos
  return { nombre: d?.nombre ?? '', pais: d?.pais ?? sede.datos.pais, localidad: d?.localidad ?? sede.datos.localidad ?? '', distrito: d?.distrito ?? '', direccion: d?.direccion ?? '', divisionAdministrativa1: d?.divisionAdministrativa1 ?? '', divisionAdministrativa2: d?.divisionAdministrativa2 ?? '', referencia: d?.referencia ?? '', codigoPostal: d?.codigoPostal ?? '', sistemaCodigoUbicacion: d?.sistemaCodigoUbicacion ?? '', codigoUbicacion: d?.codigoUbicacion ?? '', telefono: d?.telefono ?? '', correo: d?.correo ?? '', latitud: d?.latitud?.toString() ?? '', longitud: d?.longitud?.toString() ?? '' }
}
function preparar(f: Formulario, paises: OpcionRegional[]): DatosLocal {
  const nombre = f.nombre.trim(), localidad = f.localidad.trim(), distrito = f.distrito.trim(), direccion = f.direccion.trim()
  if (!nombre || !localidad || !distrito || !direccion || !paises.some(p => p.codigo === f.pais)) throw new Error('Completa nombre, país, ciudad, distrito y dirección.')
  if (!/\p{L}/u.test(localidad) || !/\p{L}/u.test(distrito)) throw new Error('La ciudad y el distrito deben contener letras.')
  if (nombre.length > 255 || localidad.length > 150 || distrito.length > 150 || direccion.length > 500) throw new Error('Revisa la longitud de los campos obligatorios.')
  if (f.telefono && !/^[0-9]{6,15}$/.test(f.telefono)) throw new Error('El teléfono debe tener de 6 a 15 dígitos.')
  if (f.correo.trim() && !/^[^\s@]+@[^\s@.]+(?:\.[^\s@.]+)+$/.test(f.correo.trim())) throw new Error('El correo debe tener un dominio válido.')
  if (Boolean(f.sistemaCodigoUbicacion.trim()) !== Boolean(f.codigoUbicacion.trim())) throw new Error('Indica el sistema y el código territorial juntos.')
  if (Boolean(f.latitud.trim()) !== Boolean(f.longitud.trim())) throw new Error('Indica ambas coordenadas o deja ambas vacías.')
  function coord(v: string, max: number): number | null {
    const t = v.trim().replace(',', '.')
    if (!t) return null
    if (!/^-?\d{1,3}(?:\.\d{1,6})?$/.test(t) || Math.abs(Number(t)) > max) throw new Error('Coordenadas fuera de rango o con más de seis decimales.')
    return Number(t)
  }
  const d = { nombre, pais: f.pais, localidad, distrito, direccion, latitud: coord(f.latitud, 90), longitud: coord(f.longitud, 180) } as DatosLocal
  for (const c of camposTextoOpcional) d[c] = f[c].trim() || null
  return d
}
function Editor({ sede, local, paises, ocupado, guardar, cerrar }: { sede: Sede; local: Local | null; paises: OpcionRegional[]; ocupado: boolean; guardar: (o: OperacionLocal) => void; cerrar: () => void }) {
  const [f, setF] = useState(() => iniciar(sede, local))
  const [error, setError] = useState('')
  function cambiar(c: keyof Formulario, v: string) { setF(a => ({ ...a, [c]: v })); setError('') }
  function campo(c: keyof Formulario, label: string, maxLength: number, required = false) {
    return <TextField label={label} required={required} value={f[c]} disabled={ocupado} onChange={e => cambiar(c, c === 'telefono' ? e.target.value.replace(/[^0-9]/g, '').slice(0, 15) : e.target.value)} slotProps={{ htmlInput: { maxLength, ...(c === 'telefono' ? { inputMode: 'numeric' as const } : c === 'latitud' || c === 'longitud' ? { inputMode: 'decimal' as const } : {}) } }} helperText={c === 'telefono' ? 'Solo números, de 6 a 15 dígitos.' : undefined} />
  }
  function enviar(e: FormEvent<HTMLFormElement>) {
    e.preventDefault(); if (ocupado) return
    try { const datos = preparar(f, paises); guardar(local ? { tipo: 'editar', id: local.idLocal, datos } : { tipo: 'crear', datos }) }
    catch (e) { setError(e instanceof Error ? e.message : 'Revisa los datos.') }
  }
  return <form onSubmit={enviar}><Stack spacing={2.5}>
    {error && <Alert severity="warning">{error}</Alert>}
    <Typography sx={{ fontWeight: 600 }}>Información general</Typography>
    <Box sx={columnas}><TextField label="Sede" value={`${sede.datos.codigo} — ${sede.datos.nombre}`} disabled /><TextField label="Código" value={local?.codigo ?? 'Automático al guardar'} disabled /></Box>
    {campo('nombre', 'Nombre del local', 255, true)}
    <Divider /><Typography sx={{ fontWeight: 600 }}>Ubicación física</Typography>
    <Autocomplete options={paises} value={paises.find(p => p.codigo === f.pais) ?? null} disabled={ocupado} getOptionLabel={p => `${p.nombre} (${p.codigo})`} getOptionKey={p => p.codigo} isOptionEqualToValue={(a,b) => a.codigo === b.codigo} onChange={(_,p) => cambiar('pais', p?.codigo ?? '')} renderInput={p => <TextField {...p} required label="País" />} />
    <Box sx={columnas}>{campo('divisionAdministrativa1', 'Departamento / Región', 150)}{campo('divisionAdministrativa2', 'Provincia / División secundaria', 150)}{campo('localidad', 'Ciudad / Pueblo', 150, true)}{campo('distrito', 'Distrito / Zona', 150, true)}</Box>
    {campo('direccion', 'Dirección', 500, true)}{campo('referencia', 'Referencia', 500)}
    <Divider /><Typography sx={{ fontWeight: 600 }}>Contacto</Typography>
    <Box sx={columnas}>{campo('telefono', 'Teléfono', 15)}{campo('correo', 'Correo electrónico', 255)}</Box>
    <Accordion variant="outlined" disableGutters><AccordionSummary expandIcon={<ExpandMoreIcon />}>Información geográfica avanzada</AccordionSummary><AccordionDetails><Box sx={columnas}>{campo('codigoPostal', 'Código postal', 20)}{campo('sistemaCodigoUbicacion', 'Sistema de ubicación (ej. UBIGEO)', 40)}{campo('codigoUbicacion', 'Código de ubicación', 40)}{campo('latitud', 'Latitud', 16)}{campo('longitud', 'Longitud', 16)}</Box></AccordionDetails></Accordion>
    <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2} sx={{ justifyContent: 'flex-end' }}><Button variant="outlined" onClick={cerrar}>Cancelar</Button><Button disabled={ocupado} type="submit" variant="contained">Guardar local</Button></Stack>
  </Stack></form>
}
function DirectorioLocales({ idSede }: { idSede: number }) {
  const tema = useTheme(), pantallaCompleta = useMediaQuery(tema.breakpoints.down('sm'))
  const cliente = useQueryClient(), { fechaHora, numero } = useRegionalizacion()
  const sedes = useQuery({ queryKey: SEDES_QUERY_KEY, queryFn: ({ signal }) => getSedes(signal), retry: false })
  const sede = sedes.data?.find(s => s.idSede === idSede)
  const listado = useQuery({ queryKey: localesKey(idSede), queryFn: ({ signal }) => getLocales(idSede, signal), retry: false, enabled: !!sede })
  const catalogos = useQuery({ queryKey: CATALOGOS_REGIONALES_QUERY_KEY, queryFn: ({ signal }) => getCatalogosRegionales(signal), retry: false, staleTime: Infinity })
  const [busqueda, setBusqueda] = useState(''), [estado, setEstado] = useState('todos')
  const [editor, setEditor] = useState<Local | 'nuevo' | null>(null)
  const [confirmacion, setConfirmacion] = useState<{ local: Local; tipo: 'estado' | 'eliminar' } | null>(null)
  const [aviso, setAviso] = useState<string | null>(null)
  const [mensaje, setMensaje] = useState(''), [reconsultar, setReconsultar] = useState(false)
  const mutacion = useMutation({ mutationFn: (o: OperacionLocal) => modificarLocal(idSede, o), retry: false,
    onSuccess: async (local, o) => { setEditor(null); setConfirmacion(null); setMensaje(o.tipo === 'crear' ? `Local registrado con código ${local?.codigo}.` : o.tipo === 'eliminar' ? 'Local eliminado del directorio. Se conserva su historial.' : 'Operación realizada correctamente.'); await cliente.invalidateQueries({ queryKey: localesKey(idSede) }); await cliente.invalidateQueries({ queryKey: SEDES_QUERY_KEY }); await cliente.invalidateQueries({ queryKey: INFRA_QUERY_KEY }) },
    onError: (error) => { setConfirmacion(null); setEditor(null); setReconsultar(true); setAviso(error.message) } })
  const locales = listado.data ?? [], activos = locales.filter(l => l.activo).length
  const edificios = useQueries({ queries: locales.map(l => { const recurso = edificiosInfra(idSede, l.idLocal); return { queryKey: infraKey(recurso), queryFn: ({ signal }: { signal: AbortSignal }) => getInfra(recurso, signal), retry: false } }) })
  const ambientes = useQueries({ queries: locales.map(l => { const recurso = ambientesLocalInfra(idSede, l.idLocal); return { queryKey: infraKey(recurso), queryFn: ({ signal }: { signal: AbortSignal }) => getInfra(recurso, signal), retry: false } }) })
  function ambientesDe(l: Local) { return ambientes[locales.indexOf(l)] }
  function dependencia(l: Local) { return edificios[locales.indexOf(l)] }
  function edificiosConfirmados(l: Local) { const q = dependencia(l); const a = ambientesDe(l); return !!q?.isSuccess && !q.isFetching && !!a?.isSuccess && !a.isFetching }
  function edificiosActivos(l: Local) { return dependencia(l)?.data?.some(e => !e.esAutomatico && e.estado === 'ACTIVO') ?? false }

  function edificiosVigentes(l: Local) { return dependencia(l)?.data?.filter(e => !e.esAutomatico).length ?? 0 }
  function ambientesVigentes(l: Local) { return ambientesDe(l)?.data?.length ?? 0 }
  function ambientesOperativos(l: Local) { return ambientesDe(l)?.data?.some(a => a.estado !== 'INACTIVO') ?? false }
  const visibles = locales.filter(l => `${l.codigo} ${l.datos.nombre} ${l.datos.localidad} ${l.datos.distrito} ${l.datos.direccion}`.toLocaleLowerCase().includes(busqueda.trim().toLocaleLowerCase()) && (estado === 'todos' || (estado === 'activos' ? l.activo : !l.activo)))
  const ocupado = mutacion.isPending || reconsultar || sedes.isFetching || listado.isFetching || !listado.isSuccess || !sedes.isSuccess
  function operar(o: OperacionLocal) { if (ocupado) return; setMensaje(''); mutacion.mutate(o) }
  async function actualizar() { const a = await sedes.refetch(); if (!a.isSuccess) return; if (!a.data.some(s => s.idSede === idSede)) return; const b = await listado.refetch(); if (b.isSuccess) { await Promise.all([...edificios, ...ambientes].map(q => q.refetch())); setReconsultar(false); mutacion.reset() } }
  return <Stack spacing={3}>
    <Box><Typography sx={{ display: 'block' }} variant="overline" color="text.secondary">ADMINISTRACIÓN / SEDES / LOCALES</Typography><Stack direction="row" spacing={1} sx={{ alignItems: 'center' }}><BusinessIcon color="primary" fontSize="large" /><Typography variant="h4">Locales{ sede ? ` — ${sede.datos.nombre}` : ''}</Typography></Stack>{sede && <Typography color="text.secondary">{sede.datos.codigo} · {sede.activo ? 'Sede activa' : 'Sede inactiva'}</Typography>}</Box>
    {sedes.isPending ? <CircularProgress size={24} /> : sedes.isError ? <Alert severity="error" action={<Button onClick={() => void sedes.refetch()}>Reintentar</Button>}>{sedes.error.message}</Alert> : !sede ? <Alert severity="warning">La sede ya no está disponible.</Alert> : <>
    {!sede.activo && <Alert severity="info">La sede está inactiva. No se pueden registrar ni activar locales hasta reactivarla.</Alert>}
    {mensaje && <Alert severity="success">{mensaje}</Alert>}
    <AvisoOperacion mensaje={aviso} cerrar={() => { setAviso(null); if (reconsultar) void actualizar() }} />
    {reconsultar && !aviso && <Alert severity="warning">Actualiza el listado si la consulta no se ha completado.</Alert>}
    {catalogos.isError && <Alert severity="error" action={<Button onClick={() => void catalogos.refetch()}>Reintentar</Button>}>No se pudo consultar el catálogo de países.</Alert>}
    <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: 'repeat(3, minmax(0, 1fr))' }, gap: 2 }}>{([['Total de locales', locales.length], ['Activos', activos], ['Inactivos', locales.length - activos]] as const).map(([t,v]) => <Card variant="outlined" key={t}><CardContent><Typography color="text.secondary">{t}</Typography><Typography variant="h4">{listado.isSuccess ? numero(v) : '—'}</Typography></CardContent></Card>)}</Box>
    <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}><Button variant="outlined" disabled={mutacion.isPending || listado.isFetching || sedes.isFetching} onClick={() => void actualizar()}>Actualizar listado</Button><Button variant="contained" disabled={ocupado || !sede.activo || !catalogos.isSuccess || editor !== null} onClick={() => { setMensaje(''); setEditor('nuevo') }}>Nuevo local</Button></Stack>
    {editor !== null && catalogos.isSuccess && <Dialog open fullWidth maxWidth="md" fullScreen={pantallaCompleta} scroll="paper" aria-labelledby="editor-local-titulo" onClose={(_, motivo) => { if (!mutacion.isPending && motivo !== 'backdropClick') setEditor(null) }}><DialogTitle id="editor-local-titulo">{editor === 'nuevo' ? 'Registrar local' : 'Editar local'}</DialogTitle><DialogContent dividers><Stack spacing={2}>{mutacion.isError && <Alert severity="error">{mutacion.error.message} Cierra el formulario y actualiza el listado antes de reintentar.</Alert>}<Editor key={editor === 'nuevo' ? 'nuevo' : editor.idLocal} sede={sede} local={editor === 'nuevo' ? null : editor} paises={catalogos.data.paises} ocupado={ocupado || (editor === 'nuevo' && !sede.activo)} guardar={operar} cerrar={() => { if (!mutacion.isPending) setEditor(null) }} /></Stack></DialogContent></Dialog>}
    {confirmacion && <Dialog open fullWidth maxWidth="xs" aria-labelledby="confirmar-local-titulo" onClose={() => { if (!mutacion.isPending) setConfirmacion(null) }}><DialogTitle id="confirmar-local-titulo">{confirmacion.tipo === 'eliminar' ? 'Eliminar local' : confirmacion.local.activo ? 'Desactivar local' : 'Activar local'}</DialogTitle><DialogContent dividers><Stack spacing={2}><Typography sx={{ overflowWrap: 'anywhere' }}>¿Confirmar la operación sobre {confirmacion.local.datos.nombre} ({confirmacion.local.codigo})?</Typography>{confirmacion.tipo === 'eliminar' && <Alert severity="warning">El local desaparecerá del directorio. Se conservarán el código y el historial.</Alert>}</Stack></DialogContent><DialogActions><Button autoFocus disabled={mutacion.isPending} onClick={() => setConfirmacion(null)}>Cancelar</Button><Button variant="contained" color={confirmacion.tipo === 'eliminar' ? 'error' : 'primary'} disabled={ocupado} onClick={() => operar(confirmacion.tipo === 'eliminar' ? { tipo: 'eliminar', id: confirmacion.local.idLocal } : { tipo: 'estado', id: confirmacion.local.idLocal, activo: !confirmacion.local.activo })}>Confirmar</Button></DialogActions></Dialog>}
    <Card variant="outlined"><CardContent><Stack spacing={2}><Typography variant="h6">Directorio de locales</Typography>{listado.isPending ? <CircularProgress size={24} /> : listado.isError ? <Alert severity="error">{listado.error.message}</Alert> : <><Box sx={columnas}><TextField label="Buscar por código, nombre o ubicación" value={busqueda} onChange={e => setBusqueda(e.target.value)} /><TextField select label="Estado" value={estado} onChange={e => setEstado(e.target.value)}>{[['todos','Todos'],['activos','Activos'],['inactivos','Inactivos']].map(([v,t]) => <MenuItem key={v} value={v}>{t}</MenuItem>)}</TextField></Box>{!visibles.length && <Typography color="text.secondary">{locales.length ? 'No se encontraron coincidencias.' : 'Todavía no hay locales registrados.'}</Typography>}{visibles.map(l => <Box key={l.idLocal}><Divider sx={{ mb: 2 }} /><Stack spacing={1}><Stack direction="row" spacing={1} sx={{ alignItems: 'center', flexWrap: 'wrap', overflowWrap: 'anywhere' }}><Typography variant="h6" sx={{ flexGrow: 1 }}>{l.datos.nombre}</Typography><Chip size="small" color={l.activo ? 'success' : 'default'} label={l.activo ? 'Activo' : 'Inactivo'} /></Stack><Typography color="text.secondary">{l.codigo} · {l.datos.distrito}, {l.datos.localidad} · {catalogos.data?.paises.find(p => p.codigo === l.datos.pais)?.nombre ?? l.datos.pais}</Typography><Typography sx={{ overflowWrap: 'anywhere' }}>{l.datos.direccion}</Typography><Typography variant="caption" color="text.secondary">{edificiosConfirmados(l) ? `${numero(ambientesVigentes(l))} ambientes vigentes · ${numero(ambientesDe(l)?.data?.filter(a => a.estado === 'ACTIVO').length ?? 0)} activos` : 'Dependencias sin confirmar. Actualiza el listado.'}</Typography><Typography variant="caption" color="text.secondary">Actualización: {fechaHora(l.fechaActualizacion)} · Usuario {numero(l.actualizadoPor)}</Typography><Stack direction="row" spacing={1} sx={{ flexWrap: 'wrap', rowGap: 1 }}><Button size="small" variant="outlined" href={`/sedes?locales=${idSede}&infraestructura=${l.idLocal}`} disabled={mutacion.isPending}>Administrar ambientes</Button><Button size="small" variant="outlined" disabled={ocupado || !catalogos.isSuccess} onClick={() => { setMensaje(''); setEditor(l) }}>Editar</Button><Button size="small" color={l.activo ? 'warning' : 'primary'} disabled={ocupado} onClick={() => { if (!l.activo && !sede.activo) { setAviso('Activa primero la sede.'); return } if (l.activo && (!edificiosConfirmados(l) || edificiosActivos(l) || ambientesOperativos(l))) { setAviso(!edificiosConfirmados(l) ? 'No se han podido confirmar las dependencias. Actualiza el listado.' : ambientesOperativos(l) ? `No se puede desactivar ${l.datos.nombre}: tiene ambientes activos o en mantenimiento. Desactívalos primero.` : `No se puede desactivar ${l.datos.nombre}: tiene edificios físicos activos. Desactívalos en ubicación avanzada.`); return } setConfirmacion({ local: l, tipo: 'estado' }) }}>{l.activo ? 'Desactivar' : 'Activar'}</Button><Button size="small" color="error" disabled={ocupado} onClick={() => { if (!edificiosConfirmados(l) || (edificiosVigentes(l) + ambientesVigentes(l)) > 0 || l.activo) { setAviso(!edificiosConfirmados(l) ? 'No se han podido confirmar las dependencias. Actualiza el listado.' : ambientesVigentes(l) > 0 ? `No se puede eliminar ${l.datos.nombre}: tiene ambientes vigentes. Elimínalos primero.` : edificiosVigentes(l) > 0 ? `No se puede eliminar ${l.datos.nombre}: tiene edificios físicos vigentes. Elimínalos en ubicación avanzada.` : 'Desactiva primero el local.'); return } setConfirmacion({ local: l, tipo: 'eliminar' }) }}>Eliminar</Button></Stack></Stack></Box>)}<Typography variant="caption">{numero(visibles.length)} de {numero(locales.length)} locales</Typography></>}</Stack></CardContent></Card>
    </>}
  </Stack>
}

export default function LocalesPage({ idSede }: { idSede: number }) {
  const parametros = new URLSearchParams(window.location.search)
  if (parametros.get('tiposAmbiente') === '1') return <TiposAmbientePage />
  const local = parametros.get('infraestructura')
  if (local !== null) {
    const idLocal = Number(local)
    if (!/^\d+$/.test(local) || !Number.isSafeInteger(idLocal) || idLocal < 1) return <Alert severity="warning" action={<Button href={`/sedes?locales=${idSede}`}>Volver</Button>}>Identificador de local no válido.</Alert>
    return <InfraestructuraPage key={`${idSede}/${idLocal}`} idSede={idSede} idLocal={idLocal} />
  }
  return <DirectorioLocales idSede={idSede} />
}
