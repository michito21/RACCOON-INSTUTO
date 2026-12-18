import { getSesion } from './sesionApi'

const BASE = '/api/v1/seguridad/microsoft365'
export const MICROSOFT365_QUERY_KEY = ['seguridad', 'microsoft365'] as const
export const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i

export interface Microsoft365Config {
  alias: 'microsoft365'
  providerId: 'oidc'
  habilitado: boolean | null
  tenantId: string | null
  clientId: string | null
  uriRedireccion: string
  trustEmail: boolean | null
  storeToken: boolean | null
  firstBrokerLoginFlowAlias: string | null
  defaultScope: string | null
  validacionFirmas: boolean
  jwksHabilitado: boolean
  pkceS256: boolean
  filtroTenantCorrecto: boolean
  endpointsMicrosoftCorrectos: boolean
}

export function secretoValido(s: string): boolean {
  return s.length > 0 && s.length <= 1024 && s === s.trim() && !/^\*+$/.test(s)
    && !s.includes('${') && ![...s].some(c => { const n = c.charCodeAt(0); return n < 32 || (n >= 127 && n <= 159) })
}

export function seguridadConsultada(c: Microsoft365Config): boolean {
  return c.habilitado === true && c.trustEmail === false && c.storeToken === false
    && c.firstBrokerLoginFlowAlias === 'raccoon-first-broker'
    && c.validacionFirmas && c.jwksHabilitado && c.pkceS256
    && c.filtroTenantCorrecto && c.endpointsMicrosoftCorrectos
    && !!c.tenantId && UUID.test(c.tenantId) && !!c.clientId && UUID.test(c.clientId)
}

function mensaje(status: number, escritura: boolean): string {
  switch (status) {
    case 400: return 'Los datos no cumplen las validaciones del servidor.'
    case 401: return 'La sesión ha finalizado. Inicia sesión nuevamente.'
    case 403: return 'No tienes autorización o la sesión de seguridad no es válida.'
    case 404: return 'No se encontró el recurso solicitado. Actualiza la consulta.'
    case 409: return 'La configuración cambió o es incompatible con esta operación. Actualiza la consulta.'
    case 502: return escritura ? 'Keycloak no confirmó la operación. Comprueba el estado y la autenticación antes de reintentar.' : 'No se pudo consultar Keycloak. Revisa la conectividad y los permisos técnicos.'
    case 503: return 'El cliente técnico de Keycloak no está disponible o configurado.'
    default: return escritura ? `Operación no confirmada (HTTP ${status}). Verifica antes de reintentar.` : `No se pudo consultar Microsoft 365 (HTTP ${status}).`
  }
}

function interpretar(valor: unknown): Microsoft365Config {
  if (typeof valor !== 'object' || valor === null) throw new Error('Respuesta de Microsoft 365 no válida.')
  const d = valor as Record<string, unknown>
  const nullableText = (v: unknown): v is string | null => v === null || typeof v === 'string'
  const nullableBool = (v: unknown): v is boolean | null => v === null || typeof v === 'boolean'
  const { alias, providerId, habilitado, tenantId, clientId, uriRedireccion, trustEmail, storeToken,
    firstBrokerLoginFlowAlias, defaultScope, validacionFirmas, jwksHabilitado, pkceS256,
    filtroTenantCorrecto, endpointsMicrosoftCorrectos } = d
  if (alias !== 'microsoft365' || providerId !== 'oidc' || !nullableBool(habilitado)
    || !nullableText(tenantId) || !nullableText(clientId) || typeof uriRedireccion !== 'string'
    || !nullableBool(trustEmail) || !nullableBool(storeToken) || !nullableText(firstBrokerLoginFlowAlias)
    || !nullableText(defaultScope) || typeof validacionFirmas !== 'boolean' || typeof jwksHabilitado !== 'boolean'
    || typeof pkceS256 !== 'boolean' || typeof filtroTenantCorrecto !== 'boolean' || typeof endpointsMicrosoftCorrectos !== 'boolean') {
    throw new Error('Respuesta de Microsoft 365 incompleta o no válida.')
  }
  return { alias, providerId, habilitado, tenantId, clientId, uriRedireccion, trustEmail, storeToken,
    firstBrokerLoginFlowAlias, defaultScope, validacionFirmas, jwksHabilitado, pkceS256,
    filtroTenantCorrecto, endpointsMicrosoftCorrectos }
}

export async function getMicrosoft365(signal?: AbortSignal): Promise<Microsoft365Config | null> {
  let r: Response
  try {
    r = await fetch(BASE, { signal, credentials: 'same-origin', cache: 'no-store', headers: { Accept: 'application/json' } })
  } catch (e) {
    if (signal?.aborted) throw e
    throw new Error('No se recibió respuesta del servidor.')
  }
  if (r.status === 404) return null
  if (!r.ok) throw new Error(mensaje(r.status, false))
  let valor: unknown
  try { valor = await r.json() } catch { throw new Error('Respuesta de Microsoft 365 no válida.') }
  return interpretar(valor)
}

interface Credenciales {
  tenantId: string
  clientId: string
  nuevoClientSecret: string
}

// No almacenar credenciales en TanStack Query, persistencia, logs ni errores remotos.
async function escribir(inicial: boolean, datos: Credenciales): Promise<void> {
  const sesion = await getSesion().catch(() => { throw new Error('No se pudo verificar la sesión administrativa.') })
  if (!sesion?.autorizado || !sesion.csrfToken) throw new Error('Se requiere una sesión administrativa válida.')
  let r: Response
  try {
    r = await fetch(BASE + (inicial ? '/configuracion-inicial' : '/secreto'), {
      method: inicial ? 'POST' : 'PUT', credentials: 'same-origin', cache: 'no-store',
      headers: { 'Content-Type': 'application/json', Accept: 'application/json', 'X-CSRF-TOKEN': sesion.csrfToken },
      body: JSON.stringify(inicial ? { ...datos, confirmarActivacion: true } : datos),
    })
  } catch {
    throw new Error('No se confirmó la operación. Comprueba el estado y la autenticación antes de reintentar.')
  }
  if (r.status !== (inicial ? 201 : 204)) throw new Error(mensaje(r.status, true))
}

export const configurarMicrosoft365 = (datos: Credenciales) => escribir(true, datos)
export const rotarSecretoMicrosoft365 = (datos: Credenciales) => escribir(false, datos)

export type EstadoDiagnostico = 'CORRECTO' | 'REVISAR' | 'NO_VERIFICADO'
export interface ComprobacionDiagnostico {
  codigo: string
  etiqueta: string
  estado: EstadoDiagnostico
  detalle: string
}
export interface Microsoft365Diagnostico {
  fecha: string
  comprobaciones: ComprobacionDiagnostico[]
}

export async function getDiagnosticoMicrosoft365(): Promise<Microsoft365Diagnostico> {
  let r: Response
  try {
    r = await fetch(`${BASE}/diagnostico`, { credentials: 'same-origin', cache: 'no-store', headers: { Accept: 'application/json' } })
  } catch { throw new Error('No se recibió respuesta del servidor durante el diagnóstico.') }
  if (!r.ok) throw new Error(mensaje(r.status, false))
  let valor: unknown
  try { valor = await r.json() } catch { throw new Error('Respuesta de diagnóstico no válida.') }
  if (typeof valor !== 'object' || valor === null) throw new Error('Respuesta de diagnóstico no válida.')
  const d = valor as Record<string, unknown>
  if (typeof d.fecha !== 'string' || Number.isNaN(Date.parse(d.fecha)) || !Array.isArray(d.comprobaciones) || !d.comprobaciones.length) {
    throw new Error('Respuesta de diagnóstico incompleta.')
  }
  const comprobaciones = d.comprobaciones.map((item: unknown): ComprobacionDiagnostico => {
    if (typeof item !== 'object' || item === null) throw new Error('Comprobación de diagnóstico no válida.')
    const { codigo, etiqueta, estado, detalle } = item as Record<string, unknown>
    if (typeof codigo !== 'string' || typeof etiqueta !== 'string' || typeof detalle !== 'string'
        || (estado !== 'CORRECTO' && estado !== 'REVISAR' && estado !== 'NO_VERIFICADO')) {
      throw new Error('Comprobación de diagnóstico incompleta.')
    }
    return { codigo, etiqueta, estado, detalle }
  })
  return { fecha: d.fecha, comprobaciones }
}
