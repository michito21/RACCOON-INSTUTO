import { test } from 'node:test'
import assert from 'node:assert/strict'
import { FORMATOS_PROVISIONALES, formatosCompatibles, formatearFechaHora, formatearNumero, formatearImporte, vistaPreviaRegional } from '../src/shared/regionalizacion/formatosRegionales.ts'

const base = { pais: 'PE', locale: 'es-PE', moneda: 'PEN', zonaHoraria: 'America/Lima', formatoFecha: 'dd/MM/yyyy', formatoHora: 24 }
const instante = new Date('2026-12-13T02:25:54Z')

test('convierte el instante a Lima, incluida la fecha del día anterior', () => {
  assert.equal(formatearFechaHora(base, instante), '12/12/2026 21:25:54')
})
test('admite epoch y representación con offset explícito', () => {
  assert.equal(formatearFechaHora(base, instante.getTime()), formatearFechaHora(base, '2026-12-12T21:25:54-05:00'))
})
test('respeta el formato de fecha elegido', () => {
  assert.match(formatearFechaHora({ ...base, formatoFecha: 'MM/dd/yyyy' }, '2026-03-05T12:00:00Z'), /^03\/05\/2026 /)
  assert.match(formatearFechaHora({ ...base, formatoFecha: 'yyyy-MM-dd' }, instante), /^2026-12-12 /)
})
test('respeta las doce horas y el período del locale', () => {
  const d = { ...base, formatoHora: 12 }
  const hora = new Intl.DateTimeFormat(d.locale, { timeZone: d.zonaHoraria, hour: '2-digit', minute: '2-digit', second: '2-digit', hourCycle: 'h12' }).format(instante)
  assert.equal(formatearFechaHora(d, instante), `12/12/2026 ${hora}`)
})
test('medianoche se muestra como 00 en formato de 24 horas', () => {
  assert.equal(formatearFechaHora(base, '2026-12-13T05:00:00Z'), '13/12/2026 00:00:00')
})
test('respeta horario de verano de la zona elegida', () => {
  const d = { ...base, zonaHoraria: 'America/New_York' }
  assert.equal(formatearFechaHora(d, '2026-07-01T12:00:00Z'), '01/07/2026 08:00:00')
  assert.equal(formatearFechaHora(d, '2026-12-01T12:00:00Z'), '01/12/2026 07:00:00')
})
test('no interpreta una fecha civil ni un instante sin zona como hora local', () => {
  for (const valor of ['2026-12-12', '2026-12-12T21:25:54', 'invalido', NaN]) assert.equal(formatearFechaHora(base, valor), 'Fecha no disponible')
})
test('fallback provisional es UTC y no pertenece a un país concreto', () => {
  assert.equal(formatearFechaHora(FORMATOS_PROVISIONALES, instante), '2026-12-13 02:25:54')
})
test('detecta zona o locale no compatibles', () => {
  assert.equal(formatosCompatibles(base), true)
  assert.equal(formatosCompatibles({ ...base, zonaHoraria: 'America/Inexistente' }), false)
  assert.equal(formatosCompatibles({ ...base, locale: 'zz-ZZ' }), false)
})
test('localiza número y moneda sin convertir el importe', () => {
  assert.equal(formatearNumero(base, 1250.5, { minimumFractionDigits: 2 }), new Intl.NumberFormat('es-PE', { minimumFractionDigits: 2 }).format(1250.5))
  assert.equal(formatearImporte(base, 1250.5, 'USD'), new Intl.NumberFormat('es-PE', { style: 'currency', currency: 'USD' }).format(1250.5))
  assert.equal(formatearImporte(base, 1250.5, ''), 'Moneda no configurada')
  assert.equal(formatearNumero(base, Infinity), 'No disponible')
})
test('la vista previa conserva la fecha y muestra la hora sin segundos', () => {
  const vista = vistaPreviaRegional(base, instante)
  assert.equal(vista.fecha, '12/12/2026')
  assert.equal(vista.hora, '21:25')
  assert.equal(vista.localeReconocido, true)
})
