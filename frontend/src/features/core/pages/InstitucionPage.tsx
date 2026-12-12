import { useState, type FormEvent } from 'react'
import {
  Alert, Box, Button, Card, CardContent, CircularProgress,
  Divider, Stack, TextField, Typography,
} from '@mui/material'
import BusinessIcon from '@mui/icons-material/Business'
import ContactMailIcon from '@mui/icons-material/ContactMail'
import SaveIcon from '@mui/icons-material/Save'
import RefreshIcon from '@mui/icons-material/Refresh'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { getInstitucion, guardarInstitucion, INSTITUCION_QUERY_KEY, type DatosInstitucion } from '../api/institucionApi'

type FormularioDatos = Record<keyof DatosInstitucion, string>
type Campo = { nombre: keyof FormularioDatos; etiqueta: string; max: number; requerido?: boolean; tipo?: string }

const legales: Campo[] = [
  { nombre: 'ruc', etiqueta: 'RUC', max: 11, requerido: true },
  { nombre: 'nombreAbreviado', etiqueta: 'Nombre abreviado', max: 80 },
  { nombre: 'razonSocial', etiqueta: 'Razón social', max: 250, requerido: true },
  { nombre: 'nombreComercial', etiqueta: 'Nombre comercial', max: 200, requerido: true },
]
const contacto: Campo[] = [
  { nombre: 'direccion', etiqueta: 'Dirección', max: 500 },
  { nombre: 'telefono', etiqueta: 'Teléfono', max: 50, tipo: 'tel' },
  { nombre: 'correoInstitucional', etiqueta: 'Correo institucional', max: 254, tipo: 'email' },
  { nombre: 'sitioWeb', etiqueta: 'Sitio web', max: 500, tipo: 'url' },
]

function prepararFormulario(datos: DatosInstitucion | null): FormularioDatos {
  return {
    razonSocial: datos?.razonSocial ?? '',
    nombreComercial: datos?.nombreComercial ?? '',
    nombreAbreviado: datos?.nombreAbreviado ?? '',
    ruc: datos?.ruc ?? '',
    direccion: datos?.direccion ?? '',
    telefono: datos?.telefono ?? '',
    correoInstitucional: datos?.correoInstitucional ?? '',
    sitioWeb: datos?.sitioWeb ?? '',
  }
}

export default function InstitucionPage() {
  const consulta = useQuery({
    queryKey: INSTITUCION_QUERY_KEY,
    queryFn: ({ signal }) => getInstitucion(signal),
    retry: false,
    refetchOnWindowFocus: false,
    refetchOnReconnect: false,
  })
  if (consulta.isPending) {
    return <Box sx={{ display: 'flex', justifyContent: 'center', py: 8 }}><CircularProgress /></Box>
  }
  if (consulta.isError) {
    return (
      <Stack spacing={2}>
        <Alert severity="error">{consulta.error.message}</Alert>
        <Button variant="contained" startIcon={<RefreshIcon />} onClick={() => void consulta.refetch()}>
          Reintentar
        </Button>
      </Stack>
    )
  }
  return <FormularioInstitucion datosIniciales={consulta.data} />
}

function FormularioInstitucion({ datosIniciales }: { datosIniciales: DatosInstitucion | null }) {
  const queryClient = useQueryClient()
  const [formulario, setFormulario] = useState(() => prepararFormulario(datosIniciales))
  const [configurada, setConfigurada] = useState(datosIniciales !== null)
  const [errorLocal, setErrorLocal] = useState('')

  const guardado = useMutation({
    mutationFn: guardarInstitucion,
    retry: false,
    onSuccess: (datos) => {
      queryClient.setQueryData(INSTITUCION_QUERY_KEY, datos)
      setFormulario(prepararFormulario(datos))
      setConfigurada(true)
      setErrorLocal('')
    },
  })

  function actualizarCampo(campo: keyof FormularioDatos, valor: string) {
    setFormulario(anterior => ({ ...anterior, [campo]: valor }))
    setErrorLocal('')
    guardado.reset()
  }

  function guardar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault()
    if (guardado.isPending) return
    setErrorLocal('')
    for (const campo of [...legales, ...contacto]) {
      const valor = formulario[campo.nombre].trim()
      if (campo.requerido && !valor) {
        setErrorLocal(`${campo.etiqueta} es obligatorio.`)
        return
      }
      if (valor.length > campo.max) {
        setErrorLocal(`${campo.etiqueta} admite hasta ${campo.max} caracteres.`)
        return
      }
    }
    const ruc = formulario.ruc.trim()
    if (!/^[0-9]{11}$/.test(ruc)) {
      setErrorLocal('El RUC debe contener exactamente 11 dígitos.')
      return
    }
    const opcional = (valor: string) => valor.trim() || null
    const sitioWeb = opcional(formulario.sitioWeb)
    if (sitioWeb) {
      try {
        const url = new URL(sitioWeb)
        if (!['http:', 'https:'].includes(url.protocol) || !url.hostname || url.username || url.password) {
          throw new Error('URL no válida')
        }
      } catch {
        setErrorLocal('El sitio web debe ser una URL HTTP o HTTPS válida.')
        return
      }
    }
    guardado.mutate({
      razonSocial: formulario.razonSocial.trim(),
      nombreComercial: formulario.nombreComercial.trim(),
      ruc,
      nombreAbreviado: opcional(formulario.nombreAbreviado),
      direccion: opcional(formulario.direccion),
      telefono: opcional(formulario.telefono),
      correoInstitucional: opcional(formulario.correoInstitucional),
      sitioWeb,
    })
  }

  function campoTexto(campo: Campo) {
    return (
      <TextField key={campo.nombre} label={campo.etiqueta} required={campo.requerido}
        type={campo.tipo || 'text'} fullWidth disabled={guardado.isPending}
        value={formulario[campo.nombre]}
        helperText={campo.nombre === 'ruc' ? '11 dígitos' : undefined}
        onChange={e => actualizarCampo(campo.nombre, e.target.value)} />
    )
  }

  return (
    <Stack spacing={3}>
      <Box>
        <Typography variant="overline" color="text.secondary">ADMINISTRACIÓN / INSTITUCIÓN</Typography>
        <Typography variant="h4" sx={{ fontWeight: 700 }}>Datos institucionales</Typography>
        <Typography color="text.secondary">Administra la información general de tu institución.</Typography>
      </Box>
      {!configurada && <Alert severity="warning">La configuración inicial de la institución todavía está pendiente.</Alert>}
      {guardado.isSuccess && <Alert severity="success">Los datos institucionales se guardaron correctamente.</Alert>}
      {guardado.isError && <Alert severity="error">{guardado.error.message}</Alert>}
      {errorLocal && <Alert severity="error">{errorLocal}</Alert>}
      <form onSubmit={guardar}>
        <Stack spacing={3}>
          <Card variant="outlined">
            <CardContent sx={{ p: 3 }}>
              <Stack spacing={3}>
                <Stack direction="row" spacing={2} sx={{ alignItems: 'center' }}>
                  <BusinessIcon color="primary" />
                  <Typography variant="h6">Información legal</Typography>
                </Stack>
                <Divider />
                <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr' }, gap: 3 }}>
                  {legales.slice(0, 2).map(campoTexto)}
                </Box>
                {legales.slice(2).map(campoTexto)}
              </Stack>
            </CardContent>
          </Card>
          <Card variant="outlined">
            <CardContent sx={{ p: 3 }}>
              <Stack spacing={3}>
                <Stack direction="row" spacing={2} sx={{ alignItems: 'center' }}>
                  <ContactMailIcon color="primary" />
                  <Typography variant="h6">Información de contacto</Typography>
                </Stack>
                <Divider />
                {contacto.slice(0, 1).map(campoTexto)}
                <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr' }, gap: 3 }}>
                  {contacto.slice(1, 3).map(campoTexto)}
                </Box>
                {contacto.slice(3).map(campoTexto)}
              </Stack>
            </CardContent>
          </Card>
          <Stack direction="row" spacing={2} sx={{ justifyContent: 'flex-end', flexWrap: 'wrap' }}>
            <Button component="a" href="/" variant="outlined" disabled={guardado.isPending}>Volver al inicio</Button>
            <Button type="submit" variant="contained" disabled={guardado.isPending}
              startIcon={guardado.isPending ? <CircularProgress size={18} /> : <SaveIcon />}>
              {guardado.isPending ? 'Guardando...' : 'Guardar datos'}
            </Button>
          </Stack>
        </Stack>
      </form>
    </Stack>
  )
}
