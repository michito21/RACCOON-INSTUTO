import { Alert, Box, Button, Card, CardContent, MenuItem, Stack, TextField, Typography } from '@mui/material'
import { useQuery } from '@tanstack/react-query'
import { getSedes, SEDES_QUERY_KEY } from '../api/sedesApi'
import { getLocales, localesKey } from '../api/localesApi'

export type VistaDirectorio = 'sedes' | 'locales' | 'edificios' | 'tipos'
export function rutaDirectorio(vista: VistaDirectorio, sede?: number, local?: number): string {
  if (vista === 'sedes') return '/sedes'
  const p = new URLSearchParams()
  if (sede !== undefined) p.set('locales', String(sede))
  if (vista === 'tipos') { p.set('tiposAmbiente', '1'); if (sede !== undefined && local !== undefined) p.set('infraestructura', String(local)) }
  else if (vista === 'edificios' && sede !== undefined && local !== undefined) p.set('infraestructura', String(local))
  else p.set('vista', vista)
  return `/sedes?${p.toString()}`
}

export default function NavegacionInfra({ vista, idSede, idLocal }: { vista: VistaDirectorio; idSede?: number; idLocal?: number }) {
  const sedes = useQuery({ queryKey: SEDES_QUERY_KEY, queryFn: ({ signal }) => getSedes(signal), retry: false, enabled: vista !== 'sedes' })
  const sede = sedes.data?.find(s => s.idSede === idSede)
  const locales = useQuery({ queryKey: localesKey(idSede ?? 0), queryFn: ({ signal }) => getLocales(idSede ?? 0, signal), enabled: (vista === 'locales' || vista === 'edificios') && !!sede, retry: false })
  const local = locales.data?.find(l => l.idLocal === idLocal)
  const ir = (v: VistaDirectorio, s?: number, l?: number) => window.location.assign(rutaDirectorio(v, s, l))
  return <Card variant="outlined" sx={{ position: { xs: 'static', md: 'sticky' }, top: { md: 72 }, zIndex: 2 }}><CardContent sx={{ pb: '16px !important' }}><Stack spacing={1.5}>
    <Typography variant="caption" color="text.secondary">DIRECTORIO INSTITUCIONAL</Typography>
    <Stack direction="row" spacing={0.5} sx={{ flexWrap: 'wrap', alignItems: 'center', rowGap: 0.5 }}>
      <Button size="small" variant={vista === 'sedes' ? 'contained' : 'text'} href={rutaDirectorio('sedes')}>Sedes</Button>
      <Typography color="text.secondary">/</Typography>
      <Button size="small" variant={vista === 'locales' ? 'contained' : 'text'} href={rutaDirectorio('locales', idSede)}>Locales</Button>
      <Typography color="text.secondary">/</Typography>
      <Button size="small" variant={vista === 'edificios' ? 'contained' : 'text'} href={rutaDirectorio('edificios', idSede, idLocal)}>Ambientes e infraestructura</Button>
      <Button size="small" variant={vista === 'tipos' ? 'contained' : 'text'} href={rutaDirectorio('tipos', idSede, idLocal)}>Tipos de ambiente</Button>
    </Stack>
    {(vista === 'locales' || vista === 'edificios') && <>
      {sedes.isError && <Alert severity="error" action={<Button onClick={() => void sedes.refetch()}>Reintentar</Button>}>No se pudieron consultar las sedes.</Alert>}
      <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, minmax(0, 1fr))' }, gap: 2 }}>
        <TextField select fullWidth size="small" label="Sede" value={sede?.idSede.toString() ?? ''} disabled={!sedes.isSuccess || sedes.isFetching} onChange={e => { if (e.target.value) ir(vista, Number(e.target.value)); else ir(vista) }}>
          <MenuItem value="">Seleccionar sede</MenuItem>
          {(sedes.data ?? []).map(s => <MenuItem key={s.idSede} value={String(s.idSede)}>{s.datos.nombre} ({s.datos.codigo}){s.activo ? '' : ' — Inactiva'}</MenuItem>)}
        </TextField>
        <TextField select fullWidth size="small" label={vista === 'locales' ? 'Ir a ambientes del local' : 'Local'} value={vista === 'locales' ? '' : local?.idLocal.toString() ?? ''} disabled={!sede || !locales.isSuccess || locales.isFetching} onChange={e => { if (e.target.value) ir('edificios', idSede, Number(e.target.value)); else if (vista === 'edificios') ir('edificios', idSede) }}>
          <MenuItem value="">Seleccionar local</MenuItem>
          {(locales.data ?? []).map(l => <MenuItem key={l.idLocal} value={String(l.idLocal)} sx={{ whiteSpace: 'normal', overflowWrap: 'anywhere' }}>{l.datos.nombre} ({l.datos.direccion}){l.activo ? '' : ' — Inactivo'}</MenuItem>)}
        </TextField>
      </Box>
      {sede && locales.isError && <Alert severity="error" action={<Button onClick={() => void locales.refetch()}>Reintentar</Button>}>No se pudieron consultar los locales.</Alert>}
      {sede && locales.isSuccess && !locales.data.length && <Alert severity="info">Esta sede no tiene locales. {vista === 'edificios' && <Button href={rutaDirectorio('locales', idSede)}>Administrar locales</Button>}</Alert>}
    </>}
  </Stack></CardContent></Card>
}
