import type { TipoRecursoVisual } from '../../features/core/api/aparienciaApi'
import { TOKENS_INSTITUCIONALES } from './tokensInstitucionales'

interface RecursoIdentidad {
  tipo: TipoRecursoVisual
}

export function resolverLogotipo<T extends RecursoIdentidad>(
  recursos: readonly T[],
  resolverUrl: (recurso: T) => string,
  fondoOscuro = false,
  fondo: string = TOKENS_INSTITUCIONALES.identidad.fondoLogotipoOscuro,
) {
  const identidad = TOKENS_INSTITUCIONALES.identidad
  const claro = recursos.find(r => r.tipo === 'LOGOTIPO')
  const oscuro = recursos.find(r => r.tipo === 'LOGOTIPO_OSCURO')
  const recurso = fondoOscuro ? oscuro ?? claro : claro ?? oscuro
  const url = recurso ? resolverUrl(recurso) : fondoOscuro ? identidad.logotipoOscuro : identidad.logotipoClaro
  const requiereFondoOscuro = recurso ? recurso.tipo === 'LOGOTIPO_OSCURO' : fondoOscuro
  return {
    recurso,
    url,
    fondo: requiereFondoOscuro
      ? fondoOscuro ? fondo : identidad.fondoLogotipoOscuro
      : identidad.fondoLogotipoClaro,
  }
}

export function resolverFavicon<T extends RecursoIdentidad>(
  recursos: readonly T[],
  resolverUrl: (recurso: T) => string,
): string | undefined {
  const recurso = recursos.find(r => r.tipo === 'FAVICON')
  return recurso ? resolverUrl(recurso) : undefined
}
