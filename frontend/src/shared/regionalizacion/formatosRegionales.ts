import type { DatosRegionalizacion } from '../../features/core/api/regionalizacionApi'

export type FormatosRegionales = Pick<DatosRegionalizacion, 'locale' | 'zonaHoraria' | 'formatoFecha' | 'formatoHora'>
export type Instante = Date | number | string
export const FORMATOS_PROVISIONALES: Readonly<FormatosRegionales> = Object.freeze({
  locale: 'es', zonaHoraria: 'UTC', formatoFecha: 'yyyy-MM-dd', formatoHora: 24,
})

// Un instante textual debe traer su offset. Una fecha civil no es un instante.
function comoInstante(valor: Instante): Date | null {
  if (typeof valor === 'string' && !/^\d{4}-\d{2}-\d{2}T.*(?:Z|[+-]\d{2}:\d{2})$/i.test(valor)) return null
  const fecha = valor instanceof Date ? valor : new Date(valor)
  return Number.isFinite(fecha.getTime()) ? fecha : null
}

export function formatosCompatibles(d: FormatosRegionales): boolean {
  try {
    return Intl.DateTimeFormat.supportedLocalesOf([d.locale]).length > 0
      && Intl.NumberFormat.supportedLocalesOf([d.locale]).length > 0
      && !!new Intl.DateTimeFormat(d.locale, { timeZone: d.zonaHoraria }).resolvedOptions().timeZone
  } catch { return false }
}

// La fecha explícita usa calendario gregoriano y dígitos latinos; no se analiza texto localizado.
function fechaRegional(d: FormatosRegionales, instante: Date): string {
  const partes = new Intl.DateTimeFormat('en-GB', {
    calendar: 'gregory', numberingSystem: 'latn', timeZone: d.zonaHoraria,
    year: 'numeric', month: '2-digit', day: '2-digit',
  }).formatToParts(instante)
  const parte = (tipo: Intl.DateTimeFormatPartTypes) => partes.find(p => p.type === tipo)?.value ?? ''
  return d.formatoFecha.replace('yyyy', parte('year')).replace('MM', parte('month')).replace('dd', parte('day'))
}

function horaRegional(d: FormatosRegionales, instante: Date, segundos = false): string {
  return new Intl.DateTimeFormat(d.locale, {
    timeZone: d.zonaHoraria, hour: '2-digit', minute: '2-digit',
    ...(segundos ? { second: '2-digit' as const } : {}),
    hourCycle: d.formatoHora === 24 ? 'h23' : 'h12',
  }).format(instante)
}

export function formatearFechaHora(d: FormatosRegionales, valor: Instante): string {
  const instante = comoInstante(valor)
  if (!instante) return 'Fecha no disponible'
  try { return `${fechaRegional(d, instante)} ${horaRegional(d, instante, true)}` }
  catch { return 'Fecha no disponible' }
}

export function formatearNumero(d: FormatosRegionales, valor: number, opciones?: Intl.NumberFormatOptions): string {
  if (!Number.isFinite(valor)) return 'No disponible'
  try { return new Intl.NumberFormat(d.locale, opciones).format(valor) }
  catch { return 'No disponible' }
}

// Solo presentación; los cálculos monetarios y su precisión se resuelven en el dominio financiero.
export function formatearImporte(d: FormatosRegionales, valor: number, moneda: string): string {
  if (!/^[A-Z]{3}$/.test(moneda)) return 'Moneda no configurada'
  return formatearNumero(d, valor, { style: 'currency', currency: moneda })
}

export function vistaPreviaRegional(d: DatosRegionalizacion, instante: Date) {
  return {
    fecha: fechaRegional(d, instante),
    hora: horaRegional(d, instante),
    importe: new Intl.NumberFormat(d.locale, { style: 'currency', currency: d.moneda }).format(1250.5),
    numero: new Intl.NumberFormat(d.locale, { minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(1250.5),
    localeReconocido: Intl.NumberFormat.supportedLocalesOf([d.locale]).length > 0
      && Intl.DateTimeFormat.supportedLocalesOf([d.locale]).length > 0,
  }
}
