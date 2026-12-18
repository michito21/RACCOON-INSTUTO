import { test } from 'node:test'
import assert from 'node:assert/strict'
import { RUTA_CATALOGOS, RUTA_TIPOS_AMBIENTE, resolverRutaCatalogos } from '../src/shared/navigation/rutasCatalogos.ts'

test('rutas canonicas de catalogos', () => {
  assert.equal(resolverRutaCatalogos(RUTA_CATALOGOS, ''), RUTA_CATALOGOS)
  assert.equal(resolverRutaCatalogos(RUTA_TIPOS_AMBIENTE, ''), RUTA_TIPOS_AMBIENTE)
})
test('enlace antiguo sin contexto', () => {
  assert.equal(resolverRutaCatalogos('/sedes', '?tiposAmbiente=1'), RUTA_TIPOS_AMBIENTE)
})
test('enlace antiguo con contexto de local', () => {
  assert.equal(resolverRutaCatalogos('/sedes', '?locales=7&infraestructura=4&tiposAmbiente=1'), RUTA_TIPOS_AMBIENTE)
})
test('no cambia rutas ordinarias del directorio', () => {
  for (const search of ['', '?vista=locales', '?locales=7&infraestructura=4', '?tiposAmbiente=0']) assert.equal(resolverRutaCatalogos('/sedes', search), '/sedes')
})
test('no convierte otras rutas aunque tengan el parametro antiguo', () => {
  assert.equal(resolverRutaCatalogos('/institucion', '?tiposAmbiente=1'), '/institucion')
  assert.equal(resolverRutaCatalogos('/configuracion/microsoft365', '?tiposAmbiente=1'), '/configuracion/microsoft365')
})
test('normaliza barras finales y raiz', () => {
  assert.equal(resolverRutaCatalogos('/sedes/', '?tiposAmbiente=1'), RUTA_TIPOS_AMBIENTE)
  assert.equal(resolverRutaCatalogos(`${RUTA_CATALOGOS}/`, ''), RUTA_CATALOGOS)
  assert.equal(resolverRutaCatalogos('/', ''), '/')
})
