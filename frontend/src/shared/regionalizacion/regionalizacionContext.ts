import { createContext, useContext } from 'react'
import type { UseQueryResult } from '@tanstack/react-query'
import type { DatosRegionalizacion } from '../../features/core/api/regionalizacionApi'
import type { Instante } from './formatosRegionales'

export type EstadoRegional = 'consultando' | 'sin-configurar' | 'error' | 'incompatible' | 'configurado'
export interface ContextoRegional {
  consulta: UseQueryResult<DatosRegionalizacion | null, Error>
  estado: EstadoRegional
  fechaHora: (valor: Instante) => string
  numero: (valor: number, opciones?: Intl.NumberFormatOptions) => string
  importe: (valor: number, moneda?: string) => string
}

export const RegionalizacionContext = createContext<ContextoRegional | null>(null)
export function useRegionalizacion(): ContextoRegional {
  const contexto = useContext(RegionalizacionContext)
  if (!contexto) throw new Error('Falta el contexto regional institucional.')
  return contexto
}
