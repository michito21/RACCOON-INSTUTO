import type { ReactNode } from 'react'
import { Alert, Button } from '@mui/material'
import { useQuery } from '@tanstack/react-query'
import { getRegionalizacion, REGIONALIZACION_QUERY_KEY } from '../../features/core/api/regionalizacionApi'
import { RegionalizacionContext, useRegionalizacion, type EstadoRegional } from './regionalizacionContext'
import { FORMATOS_PROVISIONALES, formatosCompatibles, formatearFechaHora, formatearNumero, formatearImporte } from './formatosRegionales'

export default function RegionalizacionInstitucional({ children }: { children: ReactNode }) {
  const consulta = useQuery({
    queryKey: REGIONALIZACION_QUERY_KEY, queryFn: ({ signal }) => getRegionalizacion(signal),
    retry: false, refetchOnWindowFocus: false, refetchOnReconnect: false,
  })
  const estado: EstadoRegional = consulta.isPending ? 'consultando' : consulta.isError ? 'error'
    : !consulta.data ? 'sin-configurar' : !formatosCompatibles(consulta.data) ? 'incompatible' : 'configurado'
  const guardada = estado === 'configurado' ? consulta.data : null
  const formatos = guardada ?? FORMATOS_PROVISIONALES
  return <RegionalizacionContext.Provider value={{
    consulta, estado,
    fechaHora: valor => {
      const texto = formatearFechaHora(formatos, valor)
      return !guardada && texto !== 'Fecha no disponible' ? `${texto} UTC` : texto
    },
    numero: (valor, opciones) => formatearNumero(formatos, valor, opciones),
    importe: (valor, moneda) => formatearImporte(formatos, valor, moneda ?? guardada?.moneda ?? ''),
  }}>{children}</RegionalizacionContext.Provider>
}

export function AvisoRegional() {
  const { estado, consulta } = useRegionalizacion()
  if (estado === 'configurado') return null
  if (estado === 'consultando') return <Alert severity="info">Consultando preferencias regionales. Fechas y horas provisionales en UTC.</Alert>
  const mensaje = estado === 'sin-configurar' ? 'Aún no se han definido las preferencias regionales.'
    : estado === 'incompatible' ? 'El navegador no admite la configuración regional guardada.'
    : 'No se pudieron consultar las preferencias regionales.'
  return <Alert severity="warning" action={estado === 'error'
    ? <Button color="inherit" disabled={consulta.isFetching} onClick={() => void consulta.refetch()}>Reintentar</Button>
    : <Button color="inherit" component="a" href="/configuracion/regionalizacion">Revisar</Button>}>
    {mensaje} Se utilizan fechas ISO, horas UTC y formatos numéricos provisionales, sin asumir una moneda institucional.
  </Alert>
}
