import type { DatosRegionalizacion } from '../../features/core/api/regionalizacionApi'

// La fecha explícita usa calendario gregoriano y dígitos latinos; no se analiza texto localizado.
export function vistaPreviaRegional(d: DatosRegionalizacion, instante: Date) {
  const partes = new Intl.DateTimeFormat('en-GB', {
    calendar: 'gregory', numberingSystem: 'latn', timeZone: d.zonaHoraria,
    year: 'numeric', month: '2-digit', day: '2-digit',
  }).formatToParts(instante)
  const parte = (tipo: Intl.DateTimeFormatPartTypes) => partes.find(p => p.type === tipo)?.value ?? ''
  const fecha = d.formatoFecha.replace('yyyy', parte('year')).replace('MM', parte('month')).replace('dd', parte('day'))
  return {
    fecha,
    hora: new Intl.DateTimeFormat(d.locale, {
      timeZone: d.zonaHoraria, hour: '2-digit', minute: '2-digit', hourCycle: d.formatoHora === 24 ? 'h23' : 'h12',
    }).format(instante),
    importe: new Intl.NumberFormat(d.locale, { style: 'currency', currency: d.moneda }).format(1250.5),
    numero: new Intl.NumberFormat(d.locale, { minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(1250.5),
    localeReconocido: Intl.NumberFormat.supportedLocalesOf([d.locale]).length > 0,
  }
}
