const BASE = '/api/v1/seguridad/identidad-acceso'
export const IDENTIDAD_ACCESO_QUERY_KEY = ['seguridad', 'identidad-acceso'] as const

type Texto = string | null
type Booleano = boolean | null
type Numero = number | null
export interface Ejecucion {
  nombre: Texto
  proveedor: Texto
  requisito: Texto
  nivel: Numero
}
export interface IdentidadAcceso {
  realm: Texto
  habilitado: Booleano
  flujoNavegadorActivo: Texto
  politicas: { registroPublico: Booleano; restablecimientoPublico: Booleano; proteccionFuerzaBruta: Booleano; bloqueoPermanente: Booleano; intentosFallidos: Numero }
  sesiones: { inactividadSsoSegundos: Numero; maximaSsoSegundos: Numero; accessTokenSegundos: Numero; revocarRefreshToken: Booleano; reutilizacionMaximaRefreshToken: Numero }
  otp: { tipo: Texto; digitos: Numero; periodoSegundos: Numero; algoritmo: Texto }
  auditoria: { eventosUsuarios: Booleano; eventosAdministrativos: Booleano; incluirRepresentacion: Booleano; expiracionSegundos: Numero }
  proveedores: { alias: Texto; nombre: Texto; tipo: Texto; habilitado: Booleano }[]
  listaProveedoresLimitada: boolean
  flujoNavegadorRaccoon: Ejecucion[]
  flujoPrimerAccesoRaccoon: Ejecucion[]
}

function objeto(v: unknown): Record<string, unknown> {
  if (typeof v !== 'object' || v === null || Array.isArray(v)) throw new Error('Respuesta de seguridad incompleta o no válida.')
  return v as Record<string, unknown>
}
function texto(v: unknown): Texto { if (v === null || typeof v === 'string') return v; throw new Error('Texto de seguridad no válido.') }
function bool(v: unknown): Booleano { if (v === null || typeof v === 'boolean') return v; throw new Error('Indicador de seguridad no válido.') }
function numero(v: unknown): Numero { if (v === null || (typeof v === 'number' && Number.isSafeInteger(v) && v >= 0)) return v; throw new Error('Valor numérico de seguridad no válido.') }
function lista<T>(v: unknown, convertir: (item: Record<string, unknown>) => T): T[] {
  if (!Array.isArray(v)) throw new Error('Lista de seguridad no válida.')
  return v.map(item => convertir(objeto(item)))
}
function ejecucion(v: Record<string, unknown>): Ejecucion {
  return { nombre: texto(v.nombre), proveedor: texto(v.proveedor), requisito: texto(v.requisito), nivel: numero(v.nivel) }
}
export function interpretarIdentidad(v: unknown): IdentidadAcceso {
  const d = objeto(v)
  const p = objeto(d.politicas), s = objeto(d.sesiones), o = objeto(d.otp), a = objeto(d.auditoria)
  if (typeof d.listaProveedoresLimitada !== 'boolean') throw new Error('Estado de la lista de proveedores desconocido.')
  return {
    realm: texto(d.realm), habilitado: bool(d.habilitado), flujoNavegadorActivo: texto(d.flujoNavegadorActivo),
    politicas: { registroPublico: bool(p.registroPublico), restablecimientoPublico: bool(p.restablecimientoPublico), proteccionFuerzaBruta: bool(p.proteccionFuerzaBruta), bloqueoPermanente: bool(p.bloqueoPermanente), intentosFallidos: numero(p.intentosFallidos) },
    sesiones: { inactividadSsoSegundos: numero(s.inactividadSsoSegundos), maximaSsoSegundos: numero(s.maximaSsoSegundos), accessTokenSegundos: numero(s.accessTokenSegundos), revocarRefreshToken: bool(s.revocarRefreshToken), reutilizacionMaximaRefreshToken: numero(s.reutilizacionMaximaRefreshToken) },
    otp: { tipo: texto(o.tipo), digitos: numero(o.digitos), periodoSegundos: numero(o.periodoSegundos), algoritmo: texto(o.algoritmo) },
    auditoria: { eventosUsuarios: bool(a.eventosUsuarios), eventosAdministrativos: bool(a.eventosAdministrativos), incluirRepresentacion: bool(a.incluirRepresentacion), expiracionSegundos: numero(a.expiracionSegundos) },
    proveedores: lista(d.proveedores, v => ({ alias: texto(v.alias), nombre: texto(v.nombre), tipo: texto(v.tipo), habilitado: bool(v.habilitado) })),
    listaProveedoresLimitada: d.listaProveedoresLimitada,
    flujoNavegadorRaccoon: lista(d.flujoNavegadorRaccoon, ejecucion),
    flujoPrimerAccesoRaccoon: lista(d.flujoPrimerAccesoRaccoon, ejecucion),
  }
}
export async function getIdentidadAcceso(signal?: AbortSignal): Promise<IdentidadAcceso> {
  let r: Response
  try { r = await fetch(BASE, { signal, credentials: 'same-origin', cache: 'no-store', headers: { Accept: 'application/json' } }) }
  catch (e) { if (signal?.aborted) throw e; throw new Error('No se recibió respuesta del backend.') }
  if (!r.ok) {
    const mensajes: Record<number, string> = { 401: 'La sesión ha finalizado. Inicia sesión nuevamente.', 403: 'No tienes autorización administrativa.', 502: 'No se pudo recuperar la configuración completa de Keycloak. Revisa el servicio, los permisos y los flujos.', 503: 'El cliente técnico de Keycloak no está disponible o configurado.' }
    throw new Error(mensajes[r.status] ?? `No se pudo consultar Identidad y acceso (HTTP ${r.status}).`)
  }
  return interpretarIdentidad(await r.json().catch(() => { throw new Error('Respuesta de seguridad no válida.') }))
}
