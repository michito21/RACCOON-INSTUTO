import { Accordion, AccordionDetails, AccordionSummary, Alert, Box, Button, Card, CardContent,
  Chip, CircularProgress, Divider, Stack, Typography } from '@mui/material'
import ExpandMoreIcon from '@mui/icons-material/ExpandMore'
import RefreshIcon from '@mui/icons-material/Refresh'
import SecurityIcon from '@mui/icons-material/Security'
import { useQuery } from '@tanstack/react-query'
import { useRegionalizacion } from '../../../shared/regionalizacion/regionalizacionContext'
import { getIdentidadAcceso, IDENTIDAD_ACCESO_QUERY_KEY, type IdentidadAcceso, type Ejecucion } from '../api/identidadAccesoApi'

const noInformado = 'No informado'
function texto(v: string | number | null) { return v === null ? noInformado : String(v) }
function duracion(v: number | null) {
  if (v === null) return noInformado
  const partes = [[Math.floor(v / 3600), 'h'], [Math.floor(v % 3600 / 60), 'min'], [v % 60, 's']] as const
  return partes.filter(([n]) => n > 0).map(([n, u]) => `${n} ${u}`).join(' ') || '0 s'
}
function Fila({ etiqueta, valor }: { etiqueta: string; valor: string }) {
  return <Stack direction={{ xs: 'column', sm: 'row' }} spacing={0.5} sx={{ justifyContent: 'space-between', gap: 1 }}>
    <Typography variant="body2" color="text.secondary">{etiqueta}</Typography>
    <Typography variant="body2" sx={{ fontWeight: 600, overflowWrap: 'anywhere' }}>{valor}</Typography>
  </Stack>
}
function Indicador({ etiqueta, valor, esperado }: { etiqueta: string; valor: boolean | null; esperado?: boolean }) {
  return <Stack direction="row" spacing={1} sx={{ alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: 1 }}>
    <Typography variant="body2">{etiqueta}</Typography>
    <Chip size="small" variant="outlined" label={valor === null ? noInformado : valor ? 'Habilitado' : 'Deshabilitado'}
      color={valor === null ? 'warning' : esperado === undefined ? 'default' : valor === esperado ? 'success' : 'warning'} />
  </Stack>
}
function Flujo({ titulo, filas }: { titulo: string; filas: Ejecucion[] }) {
  const etiquetas: Record<string, string> = { REQUIRED: 'Obligatorio', ALTERNATIVE: 'Alternativo', CONDITIONAL: 'Condicional', DISABLED: 'Deshabilitado' }
  return <Accordion disableGutters defaultExpanded={false} variant="outlined" sx={{ '&:before': { display: 'none' } }}>
    <AccordionSummary expandIcon={<ExpandMoreIcon />}><Stack direction="row" spacing={1} sx={{ alignItems: 'center', flexWrap: 'wrap' }}>
      <Typography variant="subtitle1" sx={{ fontWeight: 600 }}>{titulo}</Typography><Chip size="small" label={`${filas.length} ejecuciones`} />
    </Stack></AccordionSummary>
    <AccordionDetails><Stack spacing={1.5} divider={<Divider />}>
      {filas.length === 0 && <Alert severity="warning">No se devolvieron ejecuciones.</Alert>}
      {filas.map((f, i) => <Stack key={i} direction={{ xs: 'column', sm: 'row' }} spacing={1} sx={{ justifyContent: 'space-between', alignItems: { sm: 'center' }, pl: Math.min(f.nivel ?? 0, 5) * 1.5 }}>
        <Box sx={{ minWidth: 0 }}><Typography variant="body2" sx={{ overflowWrap: 'anywhere' }}>{texto(f.nombre)}</Typography>
          <Typography variant="caption" color="text.secondary" sx={{ overflowWrap: 'anywhere' }}>{f.proveedor ?? 'Subflujo'} · Nivel {texto(f.nivel)}</Typography></Box>
        <Chip size="small" variant="outlined" label={f.requisito ? etiquetas[f.requisito] ?? f.requisito : noInformado} sx={{ alignSelf: { xs: 'flex-start', sm: 'center' } }} />
      </Stack>)}
      <Typography variant="caption" color="text.secondary">Se muestran los requisitos guardados. Las ejecuciones descendientes de un subflujo deshabilitado no se consideran activas por sí solas.</Typography>
    </Stack></AccordionDetails>
  </Accordion>
}
function Panel({ d }: { d: IdentidadAcceso }) {
  const p = d.politicas, s = d.sesiones, a = d.auditoria, o = d.otp
  const avisos = [
    p.proteccionFuerzaBruta === false ? 'Protección contra fuerza bruta deshabilitada.' : p.proteccionFuerzaBruta === null ? 'No se informó la protección contra fuerza bruta.' : null,
    s.revocarRefreshToken === false ? 'Rotación de refresh tokens deshabilitada.' : s.revocarRefreshToken === null ? 'No se informó la política de refresh tokens.' : null,
    a.eventosUsuarios === false ? 'Registro de eventos de usuarios deshabilitado.' : a.eventosUsuarios === null ? 'No se informó el registro de eventos de usuarios.' : null,
    a.eventosAdministrativos !== true ? 'Auditoría administrativa deshabilitada o no informada.' : null,
    a.incluirRepresentacion !== false ? 'Revisar el almacenamiento de representaciones administrativas.' : null,
    p.registroPublico !== false ? 'Revisar el registro público de usuarios.' : null,
    p.restablecimientoPublico !== false ? 'Revisar el restablecimiento público de contraseña.' : null,
    d.habilitado !== true ? 'Realm deshabilitado o estado desconocido.' : null,
    d.flujoNavegadorActivo !== 'raccoon-browser' ? 'El flujo de navegador activo no coincide con el esperado.' : null,
    !d.proveedores.some(v => v.alias === 'microsoft365' && v.habilitado === true) ? 'Microsoft 365 no figura como habilitado en la lista consultada.' : null,
  ].filter((v): v is string => v !== null)
  return <Stack spacing={3}>
    <Card variant="outlined"><CardContent><Stack spacing={2}>
      <Typography variant="h6">Servicio de identidad</Typography><Divider />
      <Fila etiqueta="Realm consultado" valor={texto(d.realm)} />
      <Indicador etiqueta="Realm" valor={d.habilitado} esperado />
      <Fila etiqueta="Flujo activo del navegador" valor={texto(d.flujoNavegadorActivo)} />
      <Typography variant="caption" color="text.secondary">Consulta administrativa completada. No certifica por sí sola el inicio de sesión ni la disponibilidad del acceso de emergencia.</Typography>
    </Stack></CardContent></Card>
    {avisos.length > 0 && <Alert severity="warning"><Typography sx={{ fontWeight: 600, mb: 0.5 }}>Políticas que requieren revisión</Typography>{avisos.map(v => <Typography key={v} variant="body2">• {v}</Typography>)}</Alert>}
    <Card variant="outlined"><CardContent><Stack spacing={2}>
      <Typography variant="h6">Proveedores de identidad</Typography><Divider />
      {d.listaProveedoresLimitada && <Alert severity="warning">La lista de proveedores es limitada. Puede no contener todas las integraciones.</Alert>}
      {d.proveedores.length === 0 && <Typography color="text.secondary">No se devolvieron proveedores.</Typography>}
      {d.proveedores.map((v, i) => <Stack key={i} spacing={1}>
        <Indicador etiqueta={v.nombre ?? v.alias ?? noInformado} valor={v.habilitado} />
        <Fila etiqueta="Alias / Tipo" valor={`${texto(v.alias)} / ${texto(v.tipo)}`} />
        {v.alias === 'microsoft365' && <Button component="a" href="/configuracion/microsoft365" variant="outlined" sx={{ alignSelf: 'flex-start' }}>Administrar Microsoft 365</Button>}
      </Stack>)}
    </Stack></CardContent></Card>
    <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', lg: 'repeat(2, minmax(0, 1fr))' }, gap: 2 }}>
      <Card variant="outlined"><CardContent><Stack spacing={2}>
        <Typography variant="h6">Protección de cuentas</Typography><Divider />
        <Indicador etiqueta="Registro público" valor={p.registroPublico} esperado={false} />
        <Indicador etiqueta="Restablecimiento público" valor={p.restablecimientoPublico} esperado={false} />
        <Indicador etiqueta="Protección contra fuerza bruta" valor={p.proteccionFuerzaBruta} esperado />
        <Indicador etiqueta="Bloqueo permanente" valor={p.bloqueoPermanente} />
        <Fila etiqueta="Umbral de intentos fallidos" valor={texto(p.intentosFallidos)} />
        {p.proteccionFuerzaBruta !== true && <Typography variant="caption" color="text.secondary">El umbral no implica que la protección esté activa.</Typography>}
      </Stack></CardContent></Card>
      <Card variant="outlined"><CardContent><Stack spacing={2}>
        <Typography variant="h6">Sesiones y tokens</Typography><Divider />
        <Fila etiqueta="Inactividad SSO" valor={duracion(s.inactividadSsoSegundos)} />
        <Fila etiqueta="Duración máxima SSO" valor={duracion(s.maximaSsoSegundos)} />
        <Fila etiqueta="Access token" valor={duracion(s.accessTokenSegundos)} />
        <Indicador etiqueta="Revocar refresh token" valor={s.revocarRefreshToken} esperado />
        <Fila etiqueta="Reutilización máxima configurada" valor={texto(s.reutilizacionMaximaRefreshToken)} />
        <Typography variant="caption" color="text.secondary">Políticas del realm de Keycloak, no tiempos de sesión de Spring Boot. La reutilización depende de la política de revocación.</Typography>
      </Stack></CardContent></Card>
      <Card variant="outlined"><CardContent><Stack spacing={2}>
        <Typography variant="h6">OTP local</Typography><Divider />
        <Fila etiqueta="Tipo" valor={texto(o.tipo)} /><Fila etiqueta="Dígitos" valor={texto(o.digitos)} />
        <Fila etiqueta="Periodo" valor={duracion(o.periodoSegundos)} /><Fila etiqueta="Algoritmo" valor={texto(o.algoritmo)} />
        <Typography variant="caption" color="text.secondary">Parámetros OTP del realm; no demuestran que una cuenta tenga OTP enrolado ni que se exija en todos los flujos.</Typography>
        <Typography variant="caption" color="text.secondary">Para probar el acceso de contingencia, abre /acceso-emergencia en un perfil de navegador independiente.</Typography>
      </Stack></CardContent></Card>
      <Card variant="outlined"><CardContent><Stack spacing={2}>
        <Typography variant="h6">Auditoría</Typography><Divider />
        <Indicador etiqueta="Eventos de usuarios" valor={a.eventosUsuarios} esperado />
        <Indicador etiqueta="Eventos administrativos" valor={a.eventosAdministrativos} esperado />
        <Indicador etiqueta="Incluir representación" valor={a.incluirRepresentacion} esperado={false} />
        <Fila etiqueta="Expiración de eventos administrativos" valor={duracion(a.expiracionSegundos)} />
        <Typography variant="caption" color="text.secondary">Se consulta la configuración informada, no el contenido de los registros ni su retención efectiva.</Typography>
      </Stack></CardContent></Card>
    </Box>
    <Typography variant="h6">Flujos de autenticación</Typography>
    <Flujo titulo="Navegador RACCOON" filas={d.flujoNavegadorRaccoon} />
    <Flujo titulo="Primer acceso federado" filas={d.flujoPrimerAccesoRaccoon} />
  </Stack>
}
export default function IdentidadAccesoPage() {
  const { fechaHora } = useRegionalizacion()
  const consulta = useQuery({ queryKey: IDENTIDAD_ACCESO_QUERY_KEY, queryFn: ({ signal }) => getIdentidadAcceso(signal), retry: false, refetchOnWindowFocus: false, refetchOnReconnect: false, staleTime: 0 })
  return <Stack spacing={3}>
    <Box><Typography variant="overline" color="text.secondary">ADMINISTRACIÓN / CONFIGURACIÓN / IDENTIDAD Y ACCESO</Typography>
      <Stack direction="row" spacing={1.5} sx={{ alignItems: 'center' }}><SecurityIcon color="primary" fontSize="large" /><Typography variant="h4">Identidad y acceso</Typography></Stack>
      <Typography color="text.secondary" sx={{ mt: 1 }}>Consulta las políticas y los métodos de autenticación de la instalación.</Typography>
      <Button component="a" href="/configuracion" sx={{ mt: 1 }}>Volver a configuración</Button>
    </Box>
    <Alert severity="info">Modo de solo lectura. Las políticas se administran en Keycloak; RACCOON no las modifica desde esta pantalla.</Alert>
    <Button variant="outlined" startIcon={consulta.isFetching ? <CircularProgress size={18} /> : <RefreshIcon />} disabled={consulta.isFetching} onClick={() => void consulta.refetch()} sx={{ alignSelf: 'flex-start' }}>{consulta.isFetching ? 'Consultando…' : 'Actualizar información'}</Button>
    {consulta.isPending ? <Box sx={{ p: 3, textAlign: 'center' }}><CircularProgress /></Box> : consulta.isError ? <Alert severity="error">{consulta.error.message}</Alert> : consulta.data ? <>
      <Typography variant="caption" color="text.secondary">Última consulta: {fechaHora(consulta.dataUpdatedAt)}</Typography>
      <Panel d={consulta.data} />
    </> : null}
  </Stack>
}
