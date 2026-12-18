export const RUTA_CATALOGOS = '/configuracion/catalogos'
export const RUTA_TIPOS_AMBIENTE = `${RUTA_CATALOGOS}/tipos-ambiente`

// Los enlaces del directorio anterior siguen abriendo el mismo catalogo global.
export function resolverRutaCatalogos(pathname: string, search: string): string {
  const ruta = pathname.replace(/\/+$/, '') || '/'
  if (ruta === '/sedes' && new URLSearchParams(search).get('tiposAmbiente') === '1') return RUTA_TIPOS_AMBIENTE
  return ruta
}
