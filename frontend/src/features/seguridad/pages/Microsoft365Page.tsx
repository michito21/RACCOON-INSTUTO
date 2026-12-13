import { useRef, useState, type FormEvent } from 'react'
import { Alert, Box, Button, Card, CardContent, Checkbox, Chip, CircularProgress, Dialog,
  DialogActions, DialogContent, DialogTitle, Divider, FormControlLabel, Stack, TextField, Typography } from '@mui/material'
import CloudIcon from '@mui/icons-material/Cloud'
import RefreshIcon from '@mui/icons-material/Refresh'
import ContentCopyIcon from '@mui/icons-material/ContentCopy'
import { useQuery } from '@tanstack/react-query'
import Microsoft365DiagnosticoCard from '../components/Microsoft365DiagnosticoCard'
import { configurarMicrosoft365, getMicrosoft365, MICROSOFT365_QUERY_KEY, rotarSecretoMicrosoft365,
  secretoValido, seguridadConsultada, UUID, type Microsoft365Config } from '../api/microsoft365Api'

function Estado({ etiqueta, correcto }: { etiqueta: string; correcto: boolean }) {
  return <Stack direction="row" spacing={1} sx={{ alignItems: 'center', justifyContent: 'space-between' }}>
    <Typography variant="body2">{etiqueta}</Typography>
    <Chip size="small" variant="outlined" color={correcto ? 'success' : 'warning'} label={correcto ? 'Correcto' : 'Revisar'} />
  </Stack>
}

function DatosProveedor({ datos }: { datos: Microsoft365Config }) {
  const [copia, setCopia] = useState('')
  async function copiar() {
    try { await navigator.clipboard.writeText(datos.uriRedireccion); setCopia('URI copiada.') }
    catch { setCopia('No se pudo copiar. Selecciona el texto manualmente.') }
  }
  return <Stack spacing={3}>
    <Card variant="outlined"><CardContent><Stack spacing={2}>
      <Typography variant="h6">Configuración institucional</Typography><Divider />
      <TextField label="Tenant ID" value={datos.tenantId ?? 'No reconocido'} slotProps={{ input: { readOnly: true } }} fullWidth />
      <TextField label="Client ID" value={datos.clientId ?? 'No reconocido'} slotProps={{ input: { readOnly: true } }} fullWidth />
      <TextField label="URI de redirección" value={datos.uriRedireccion} slotProps={{ input: { readOnly: true } }} multiline fullWidth />
      <Button variant="outlined" startIcon={<ContentCopyIcon />} onClick={() => void copiar()} sx={{ alignSelf: 'flex-start' }}>Copiar URI</Button>
      {copia && <Typography role="status" variant="body2">{copia}</Typography>}
      <Typography variant="body2" color="text.secondary">Scopes: {datos.defaultScope ?? 'No informado'}</Typography>
      <Typography variant="body2" color="text.secondary">El secreto existente no se devuelve a esta pantalla ni se muestra. La renovación sustituye la credencial en Keycloak.</Typography>
    </Stack></CardContent></Card>
    <Card variant="outlined"><CardContent><Stack spacing={2}>
      <Typography variant="h6">Seguridad de la configuración</Typography><Divider />
      <Estado etiqueta="Validación de firmas" correcto={datos.validacionFirmas} />
      <Estado etiqueta="JWKS" correcto={datos.jwksHabilitado} />
      <Estado etiqueta="PKCE S256" correcto={datos.pkceS256} />
      <Estado etiqueta="Filtro de tenant" correcto={datos.filtroTenantCorrecto} />
      <Estado etiqueta="Endpoints Microsoft consultados" correcto={datos.endpointsMicrosoftCorrectos} />
      <Estado etiqueta="Confianza por correo desactivada" correcto={datos.trustEmail === false} />
      <Estado etiqueta="Almacenamiento de tokens desactivado" correcto={datos.storeToken === false} />
      <Estado etiqueta="Flujo de primer acceso esperado" correcto={datos.firstBrokerLoginFlowAlias === 'raccoon-first-broker'} />
      <Typography variant="caption" color="text.secondary">Estos indicadores describen la configuración consultada. No verifican la validez del secreto ni sustituyen un inicio de sesión real.</Typography>
    </Stack></CardContent></Card>
  </Stack>
}

function Editor({ datos, cerrar, confirmar }: { datos: Microsoft365Config | null; cerrar: () => void; confirmar: () => Promise<void> }) {
  const inicial = datos === null
  const [tenant, setTenant] = useState(datos?.tenantId ?? '')
  const [client, setClient] = useState(datos?.clientId ?? '')
  const [acepta, setAcepta] = useState(false)
  const [pendiente, setPendiente] = useState(false)
  const [error, setError] = useState('')
  const [requiereConsulta, setRequiereConsulta] = useState(false)
  const bloqueo = useRef(false)
  const campoSecreto = useRef<HTMLInputElement>(null)

  async function guardar(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    if (bloqueo.current || requiereConsulta || !acepta) return
    const campo = campoSecreto.current
    if (!campo) return
    if (!UUID.test(tenant) || !UUID.test(client) || !secretoValido(campo.value)) {
      setError('Revisa los identificadores UUID y el secreto. No se aceptan secretos vacíos o enmascarados.')
      return
    }
    bloqueo.current = true
    setPendiente(true)
    setError('')
    const solicitud = { tenantId: tenant, clientId: client, nuevoClientSecret: campo.value }
    campo.value = ''
    try {
      if (inicial) await configurarMicrosoft365(solicitud)
      else await rotarSecretoMicrosoft365(solicitud)
    } catch (e) {
      setError(e instanceof Error ? e.message : 'No se confirmó la operación.')
      setRequiereConsulta(true)
      return
    } finally {
      solicitud.nuevoClientSecret = ''
      bloqueo.current = false
      setPendiente(false)
    }
    await confirmar()
  }

  return <Dialog open fullWidth maxWidth="sm" onClose={() => { if (!bloqueo.current) cerrar() }}>
    <DialogTitle>{inicial ? 'Configurar Microsoft 365' : 'Renovar Client Secret'}</DialogTitle>
    <Box component="form" onSubmit={guardar}>
      <DialogContent><Stack spacing={2}>
        <Alert severity="warning">{inicial
          ? 'Solo para un realm nuevo sin identidades históricas. No elimines un proveedor existente para volver a configurarlo. El flujo seguro de primer acceso debe existir en Keycloak y la URI de redirección debe estar registrada en Entra.'
          : 'Conserva el secreto anterior activo hasta verificar un nuevo inicio de sesión con Microsoft. Mantén disponible el acceso local de contingencia.'}</Alert>
        {error && <Alert severity="error">{error}</Alert>}
        <TextField label="Tenant ID" required fullWidth value={tenant} disabled={pendiente || requiereConsulta}
          slotProps={{ input: { readOnly: !inicial } }} onChange={e => setTenant(e.target.value)} error={!!tenant && !UUID.test(tenant)} />
        <TextField label="Client ID" required fullWidth value={client} disabled={pendiente || requiereConsulta}
          slotProps={{ input: { readOnly: !inicial } }} onChange={e => setClient(e.target.value)} error={!!client && !UUID.test(client)} />
        <TextField label="Nuevo Client Secret" required type="password" autoComplete="new-password" inputRef={campoSecreto}
          disabled={pendiente || requiereConsulta} fullWidth slotProps={{ htmlInput: { maxLength: 1024 } }}
          helperText="Introduce el valor del secreto, no su identificador." />
        <FormControlLabel control={<Checkbox checked={acepta} disabled={pendiente || requiereConsulta} onChange={e => setAcepta(e.target.checked)} />}
          label={inicial ? 'Confirmo que es una instalación nueva sin identidades previas y deseo activar el proveedor.' : 'Confirmo la sustitución de la credencial y que puedo verificar el acceso después.'} />
        {requiereConsulta && <Alert severity="info">Cierra esta ventana, actualiza la consulta y verifica el estado antes de intentar otra operación.</Alert>}
      </Stack></DialogContent>
      <DialogActions>
        <Button disabled={pendiente} onClick={cerrar}>{requiereConsulta ? 'Cerrar' : 'Cancelar'}</Button>
        <Button type="submit" variant="contained" disabled={pendiente || requiereConsulta || !acepta || !UUID.test(tenant) || !UUID.test(client)}>{pendiente ? 'Procesando…' : inicial ? 'Configurar y activar' : 'Renovar credencial'}</Button>
      </DialogActions>
    </Box>
  </Dialog>
}

export default function Microsoft365Page() {
  const consulta = useQuery({ queryKey: MICROSOFT365_QUERY_KEY, queryFn: ({ signal }) => getMicrosoft365(signal),
    retry: false, refetchOnWindowFocus: false, refetchOnReconnect: false, staleTime: 0 })
  const [editor, setEditor] = useState<{ datos: Microsoft365Config | null } | null>(null)
  const [mensaje, setMensaje] = useState('')
  const [verificando, setVerificando] = useState(false)
  const datos = consulta.data

  async function confirmar() {
    setEditor(null)
    setVerificando(true)
    setMensaje('Keycloak confirmó la operación. Falta verificar un inicio de sesión real con Microsoft antes de retirar una credencial anterior.')
    try { await consulta.refetch() } finally { setVerificando(false) }
  }

  function abrir(d: Microsoft365Config | null) { setMensaje(''); setEditor({ datos: d }) }

  return <Stack spacing={3}>
    <Box>
      <Typography variant="overline" color="text.secondary">ADMINISTRACIÓN / CONFIGURACIÓN / MICROSOFT 365</Typography>
      <Stack direction="row" spacing={1.5} sx={{ alignItems: 'center' }}><CloudIcon color="primary" fontSize="large" /><Typography variant="h4">Microsoft 365</Typography></Stack>
      <Typography color="text.secondary" sx={{ mt: 1 }}>Administra la integración institucional de identidad a través de Keycloak.</Typography>
      <Button component="a" href="/configuracion" sx={{ mt: 1 }}>Volver a configuración</Button>
    </Box>
    {mensaje && <Alert severity="success">{mensaje}</Alert>}
    {consulta.isPending ? <Box sx={{ p: 3, textAlign: 'center' }}><CircularProgress /></Box> : consulta.isError ? <Alert severity="error">{consulta.error.message}</Alert> : datos === null ? (
      <Card variant="outlined"><CardContent><Stack spacing={2}>
        <Typography variant="h6">Proveedor no encontrado</Typography>
        <Alert severity="warning">Keycloak no devolvió el proveedor Microsoft 365 (HTTP 404). Si esperabas una integración existente, revisa la instalación antes de crear otra. La configuración inicial se reserva a un realm nuevo.</Alert>
        <Typography variant="body2">Registra previamente la URI de redirección correspondiente a tu instalación en Microsoft Entra. Debe terminar en /broker/microsoft365/endpoint y utilizar el emisor del realm de Keycloak.</Typography>
        <Button variant="contained" disabled={consulta.isFetching || verificando} onClick={() => abrir(null)} sx={{ alignSelf: 'flex-start' }}>Configuración inicial</Button>
      </Stack></CardContent></Card>
    ) : datos ? <>
      <Card variant="outlined"><CardContent><Stack spacing={2}>
        <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1} sx={{ alignItems: { sm: 'center' }, justifyContent: 'space-between' }}>
          <Typography variant="h6">Estado de integración</Typography><Chip color={datos.habilitado === true ? 'success' : 'warning'} label={datos.habilitado === true ? 'Habilitado' : 'No habilitado o desconocido'} />
        </Stack>
        <Typography variant="body2">Consulta a Keycloak realizada. La conectividad con Microsoft no se comprueba en esta pantalla.</Typography>
        {!seguridadConsultada(datos) && <Alert severity="warning">La configuración consultada no cumple todas las condiciones esperadas. La renovación está bloqueada hasta revisar el proveedor.</Alert>}
        <Button variant="contained" disabled={!seguridadConsultada(datos) || consulta.isFetching || verificando} onClick={() => abrir(datos)} sx={{ alignSelf: 'flex-start' }}>Renovar credencial</Button>
      </Stack></CardContent></Card>
      <DatosProveedor datos={datos} />
    </> : null}
    <Button variant="outlined" startIcon={<RefreshIcon />} disabled={consulta.isFetching || verificando || !!editor}
      onClick={() => void consulta.refetch()} sx={{ alignSelf: 'flex-start' }}>{consulta.isFetching ? 'Consultando…' : 'Actualizar consulta'}</Button>
    <Microsoft365DiagnosticoCard key={consulta.dataUpdatedAt} bloqueado={consulta.isFetching || verificando || !!editor} />
    {editor && <Editor datos={editor.datos} cerrar={() => setEditor(null)} confirmar={confirmar} />}
  </Stack>
}
