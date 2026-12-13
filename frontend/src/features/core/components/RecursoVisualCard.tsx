import { useEffect, useRef, useState } from 'react'
import { useRegionalizacion } from '../../../shared/regionalizacion/regionalizacionContext'
import { Alert, Box, Button, Card, CardContent, Stack, Typography } from '@mui/material'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import {
  eliminarRecursoVisual, guardarRecursoVisual, recursoVisualUrl, RECURSOS_VISUALES_QUERY_KEY,
  type RecursoVisualMetadata, type TipoRecursoVisual,
} from '../api/aparienciaApi'

interface Props {
  tipo: TipoRecursoVisual
  recurso?: RecursoVisualMetadata
}

const nombres: Record<TipoRecursoVisual, string> = {
  LOGOTIPO: 'Logotipo principal', LOGOTIPO_OSCURO: 'Logotipo para fondo oscuro', FAVICON: 'Favicon',
}

function VistaArchivo({ archivo }: { archivo: File }) {
  const imagen = useRef<HTMLImageElement>(null)
  useEffect(() => {
    const elemento = imagen.current
    if (!elemento) return
    const url = URL.createObjectURL(archivo)
    elemento.src = url
    return () => { URL.revokeObjectURL(url) }
  }, [archivo])
  return <Box component="img" ref={imagen} alt="Vista previa de la imagen seleccionada" sx={{ maxWidth: '100%', maxHeight: 112, objectFit: 'contain' }} />
}

export default function RecursoVisualCard({ tipo, recurso }: Props) {
  const { numero } = useRegionalizacion()
  const cliente = useQueryClient()
  const selector = useRef<HTMLInputElement>(null)
  const [archivo, setArchivo] = useState<File | null>(null)
  const [error, setError] = useState('')
  const [mensaje, setMensaje] = useState('')
  const favicon = tipo === 'FAVICON'
  const limite = favicon ? 524288 : 2097152
  const mutacion = useMutation({
    mutationFn: async (accion: { archivo: File } | { eliminar: true }) => {
      if ('archivo' in accion) return guardarRecursoVisual(tipo, accion.archivo)
      await eliminarRecursoVisual(tipo)
      return null
    },
    onSuccess: async (nuevo) => {
      await cliente.cancelQueries({ queryKey: RECURSOS_VISUALES_QUERY_KEY })
      cliente.setQueryData<RecursoVisualMetadata[]>(RECURSOS_VISUALES_QUERY_KEY, anterior => {
        const restantes = (anterior ?? []).filter(r => r.tipo !== tipo)
        return nuevo ? [...restantes, nuevo] : restantes
      })
      setArchivo(null)
      if (selector.current) selector.current.value = ''
      setMensaje(nuevo ? 'Imagen guardada correctamente.' : 'Imagen eliminada.')
      await cliente.invalidateQueries({ queryKey: RECURSOS_VISUALES_QUERY_KEY })
    },
  })

  function seleccionar(nuevo: File | undefined) {
    setArchivo(null)
    setMensaje('')
    setError('')
    mutacion.reset()
    if (!nuevo) { if (selector.current) selector.current.value = ''; return }
    if (nuevo.size === 0 || nuevo.size > limite) {
      setError(`Selecciona una imagen no vacía de hasta ${favicon ? '512 KiB' : '2 MiB'}.`)
      if (selector.current) selector.current.value = ''
      return
    }
    if (nuevo.type !== 'image/png' && (favicon || nuevo.type !== 'image/jpeg')) {
      setError(favicon ? 'El favicon debe ser PNG.' : 'Solo se permiten PNG y JPEG.')
      if (selector.current) selector.current.value = ''
      return
    }
    setArchivo(nuevo)
  }

  function eliminar() {
    if (!window.confirm(`¿Eliminar ${nombres[tipo].toLowerCase()}?`)) return
    setError('')
    setMensaje('')
    mutacion.mutate({ eliminar: true })
  }

  return (
    <Card variant="outlined">
      <CardContent>
        <Stack spacing={2}>
          <Typography variant="h6">{nombres[tipo]}</Typography>
          <Typography variant="body2" color="text.secondary">
            {favicon ? 'PNG cuadrado, hasta 512 × 512 px y 512 KiB.' : 'PNG o JPEG, hasta 2048 × 2048 px y 2 MiB.'}
          </Typography>
          <Box sx={{ minHeight: 140, p: 2, display: 'grid', placeItems: 'center', border: '1px solid', borderColor: 'divider', borderRadius: 2,
            bgcolor: tipo === 'LOGOTIPO_OSCURO' ? '#0F172A' : '#F1F5F9', color: tipo === 'LOGOTIPO_OSCURO' ? '#FFFFFF' : '#334155' }}>
            {archivo ? <VistaArchivo archivo={archivo} /> : recurso ? (
              <Box component="img" alt={nombres[tipo]} src={recursoVisualUrl(tipo, recurso.fechaActualizacion)} sx={{ maxWidth: '100%', maxHeight: 112, objectFit: 'contain' }} />
            ) : <Typography variant="body2">Sin imagen personalizada</Typography>}
          </Box>
          <Typography variant="caption" color="text.secondary">
            {archivo ? `Vista previa sin guardar: ${archivo.name}` : recurso ? `${recurso.ancho} × ${recurso.alto} px · ${numero(recurso.tamanoBytes / 1024, { minimumFractionDigits: 1, maximumFractionDigits: 1 })} KiB` : 'Se utilizará la identidad predeterminada.'}
          </Typography>
          <input type="file" ref={selector} aria-label={`Seleccionar ${nombres[tipo]}`} accept={favicon ? 'image/png' : 'image/png,image/jpeg'} disabled={mutacion.isPending}
            onChange={e => seleccionar(e.target.files?.[0])} style={{ width: '100%', fontSize: '0.85rem' }} />
          {error && <Alert severity="error">{error}</Alert>}
          {mutacion.isError && <Alert severity="error">{mutacion.error.message}</Alert>}
          {mensaje && <Alert severity="success">{mensaje}</Alert>}
          <Stack direction="row" spacing={1} sx={{ flexWrap: 'wrap' }}>
            <Button variant="contained" disabled={!archivo || mutacion.isPending} onClick={() => {
              if (!archivo) return
              setMensaje('')
              mutacion.mutate({ archivo })
            }}>{mutacion.isPending ? 'Procesando…' : recurso ? 'Reemplazar' : 'Guardar imagen'}</Button>
            <Button color="error" variant="outlined" disabled={!recurso || mutacion.isPending} onClick={eliminar}>Eliminar</Button>
            {archivo && <Button disabled={mutacion.isPending} onClick={() => seleccionar(undefined)}>Cancelar selección</Button>}
          </Stack>
        </Stack>
      </CardContent>
    </Card>
  )
}
