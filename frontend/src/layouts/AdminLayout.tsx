import { useState, type ReactNode } from 'react'
import { useMenuOculto } from '../shared/navigation/preferenciasMenu'
import { RUTA_CATALOGOS, RUTA_TIPOS_AMBIENTE } from '../shared/navigation/rutasCatalogos'
import { alpha } from '@mui/material/styles'
import { colorTexto, useTemaInstitucional } from '../shared/theme/temaInstitucionalContext'
import { recursoVisualUrl } from '../features/core/api/aparienciaApi'
import { AppBar, Box, Toolbar, Typography } from '@mui/material'
import { Button } from '@base-ui/react/button'
import { Sidebar, SidebarProvider, SidebarTrigger } from '../components/ui/sidebar'
import { useSidebar } from '../components/ui/useSidebar'
import type { CSSProperties } from 'react'

const menuItems = [
  { id: 'inicio', label: 'Inicio', icon: 'element-11', path: '/' },
  { id: 'configuracion', label: 'Configuración', icon: 'setting-2', path: '/configuracion' },
  { id: 'institucion', label: 'Institución', icon: 'bank', path: '/institucion' },
  { id: 'microsoft365', label: 'Microsoft 365', icon: 'cloud', path: '/configuracion/microsoft365' },
  { id: 'sedes', label: 'Sedes', icon: 'geolocation', path: '/sedes' },
  { id: 'personas', label: 'Personas', icon: 'people', path: null },
  { id: 'seguridad', label: 'Seguridad', icon: 'shield-tick', path: '/configuracion/identidad-acceso' },
]
const moduleItems = [
  { id: 'academico', label: 'Académico', icon: 'teacher' },
  { id: 'admision', label: 'Admisión', icon: 'notepad' },
  { id: 'finanzas', label: 'Finanzas', icon: 'wallet' },
  { id: 'rrhh', label: 'Recursos Humanos', icon: 'briefcase' },
  { id: 'lms', label: 'Aula virtual', icon: 'book-open' },
]

function IdentidadInstitucional({ url, nombre, fondo }: { url?: string; nombre: string; fondo: string }) {
  const [fallo, setFallo] = useState(false)
  if (!url || fallo) return <Typography variant="h6" sx={{ fontWeight: 800, overflowWrap: 'anywhere' }}>{nombre}</Typography>
  return <Box sx={{ bgcolor: fondo, p: 1.5, borderRadius: 2, display: 'grid', placeItems: 'center' }}>
    <Box component="img" src={url} alt={`Logotipo de ${nombre}`} onError={() => setFallo(true)}
      sx={{ display: 'block', maxWidth: '100%', maxHeight: 72, objectFit: 'contain' }} />
  </Box>
}

// Preferencias visuales por usuario y sesion, independientes de autorizacion.
function useSubmenu(clave: string, inicial: boolean) {
  const [abierto, setAbierto] = useState(() => {
    try {
      const guardado = sessionStorage.getItem(clave)
      return guardado === null ? inicial : guardado === '1'
    } catch { return inicial }
  })
  function alternar() {
    const siguiente = !abierto
    setAbierto(siguiente)
    try { sessionStorage.setItem(clave, siguiente ? '1' : '0') }
    catch { /* La navegacion sigue disponible sin almacenamiento. */ }
  }
  return { abierto, alternar }
}

interface AdminLayoutProps {
  nombreUsuario: string
  salida: ReactNode
  children: ReactNode
  ruta: string
  claveMenu: string
}

export default function AdminLayout(props: AdminLayoutProps) {
  return <SidebarProvider><Layout {...props} /></SidebarProvider>
}

function Layout({ children, ruta, claveMenu, nombreUsuario, salida }: AdminLayoutProps) {
  const { open, isMobile } = useSidebar()
  const expanded = open || isMobile
  const sedes = useSubmenu(`${claveMenu}:submenu-sedes`, ruta === '/sedes')
  const configuracion = useSubmenu(`${claveMenu}:submenu-configuracion`, ruta === '/configuracion' || ruta.startsWith('/configuracion/'))
  const catalogos = useSubmenu(`${claveMenu}:submenu-catalogos`, ruta === RUTA_CATALOGOS || ruta === RUTA_TIPOS_AMBIENTE)
  const ocultos = useMenuOculto(claveMenu)
  const modulosVisibles = moduleItems.filter(item => !ocultos.includes(item.id))
  const { apariencia, recursos } = useTemaInstitucional()
  const fondo = apariencia.colorMenuLateral
  const texto = fondo.toUpperCase() === '#FFFFFF' ? '#43516A' : colorTexto(fondo)
  const fondoOscuro = texto === '#FFFFFF'
  const logoClaro = recursos.find(r => r.tipo === 'LOGOTIPO')
  const logoOscuro = recursos.find(r => r.tipo === 'LOGOTIPO_OSCURO')
  const logo = fondoOscuro ? (logoOscuro ?? logoClaro) : (logoClaro ?? logoOscuro)
  const logoUrl = logo ? recursoVisualUrl(logo.tipo, logo.fechaActualizacion) : fondoOscuro ? '/logo-ip.png' : '/logo-ip-blue.png'
  const fondoLogo = (!logo && fondoOscuro) || logo?.tipo === 'LOGOTIPO_OSCURO' ? (fondoOscuro ? fondo : '#0F172A') : '#FFFFFF'
  const nombre = apariencia.nombrePlataforma || 'RACCOON INSTITUTO'
  const seleccionado = fondoOscuro ? apariencia.colorPrincipal : alpha(apariencia.colorPrincipal, 0.1)
  const textoSeleccionado = fondoOscuro ? colorTexto(seleccionado) : '#0069D5'
  const params = new URLSearchParams(window.location.search)
  const vista = params.has('infraestructura') || params.get('vista') === 'edificios' ? 'edificios'
    : params.has('locales') || params.get('vista') === 'locales' ? 'locales' : 'sedes'
  function enlaceSede(tipo: string) {
    const query = new URLSearchParams()
    if (ruta === '/sedes') {
      for (const key of tipo === 'locales' ? ['locales'] : ['locales', 'infraestructura']) {
        if (params.has(key)) query.set(key, params.get(key) ?? '')
      }
    }
    query.set('vista', tipo)
    return '/sedes?' + query
  }

  function toggle(label: string, submenu: ReturnType<typeof useSubmenu>) {
    return <Button aria-expanded={submenu.abierto} onClick={submenu.alternar}
      aria-label={(submenu.abierto ? 'Ocultar ' : 'Mostrar ') + label}>
      <i className="ki-outline ki-right" />
    </Button>
  }

  function link(label: string, href: string, active = ruta === href) {
    return <a href={href} aria-current={active ? 'page' : undefined}>{label}</a>
  }

  function menuItem({ label, icon, path }: { label: string; icon: string; path?: string | null }) {
    const submenu = path === '/configuracion' ? configuracion : path === '/sedes' ? sedes : null
    const current = ruta === path && (path !== '/sedes' || vista === 'sedes')
    const content = <><i aria-hidden="true" className={'ki-outline ki-' + icon} />{expanded && label}</>
    return <li key={label}>
      <div className="sidebar-row" data-selected={current || (path === '/sedes' && ruta === path && !expanded)
        || (path === '/configuracion' && !expanded && ruta.startsWith('/configuracion/') && !menuItems.some(i => i.path === ruta))}>
        {path ? <a href={path} title={label} aria-label={label} aria-current={current ? 'page' : undefined}>{content}</a>
          : <span aria-disabled="true" title={label + ' · Pendiente'} aria-label={label}>{content}</span>}
        {expanded && submenu && toggle(label, submenu)}
      </div>
      {expanded && submenu?.abierto && <div className="sidebar-sub">
        {path === '/sedes' ? <>
          {link('Locales', enlaceSede('locales'), ruta === path && vista === 'locales')}
          {link('Ambientes', enlaceSede('edificios'), ruta === path && vista === 'edificios')}
        </> : <>
          {link('Apariencia', '/configuracion/apariencia')}
          {link('Regionalización', '/configuracion/regionalizacion')}
          <div className="sidebar-row">{link('Catálogos institucionales', RUTA_CATALOGOS)}{toggle('Catálogos', catalogos)}</div>
          {catalogos.abierto && <div className="sidebar-sub">{link('Tipos de ambiente', RUTA_TIPOS_AMBIENTE)}</div>}
        </>}
      </div>}
    </li>
  }

  return <>
    <Sidebar style={{ backgroundColor: fondo, color: texto, '--selected': seleccionado, '--active': textoSeleccionado } as CSSProperties}>
      <header>
        {expanded ? <IdentidadInstitucional key={logoUrl} url={logoUrl} nombre={nombre} fondo={fondoLogo} />
          : <a href="/" aria-label={nombre} className="ip-mark">IP</a>}
      </header>
      <div className="sidebar-content">
        {expanded && <h2>Administración</h2>}
        <ul>{menuItems.filter(item => !ocultos.includes(item.id)).map(menuItem)}</ul>
        {modulosVisibles.length > 0 && <>
          <hr />
          {expanded && <h2>Módulos</h2>}
          <ul>{modulosVisibles.map(menuItem)}</ul>
        </>}
      </div>
      <footer><ul>{menuItem({ label: 'Preferencias del menú', icon: 'setting-4', path: '/configuracion/preferencias-menu' })}</ul></footer>
    </Sidebar>
    <div className="sidebar-inset">
      <AppBar position="sticky" elevation={0} sx={{ bgcolor: apariencia.colorPrincipal, color: '#FFFFFF' }}>
        <Toolbar>
          <SidebarTrigger />
          <div className="ip-top">
            <strong>Raccoon <span> / Gestión institucional</span></strong>
            <div className="ip-account">
              <b>{nombreUsuario.split(' ').slice(0, 2).map(p => p[0]).join('')}</b>
              <span>{nombreUsuario}</span>
              {salida}
            </div>
          </div>
        </Toolbar>
      </AppBar>
      <Box component="main" sx={{ flexGrow: 1, minWidth: 0, p: { xs: 2, md: 4 } }}>
        {children}
        <Typography variant="caption" color="text.secondary" sx={{ display: 'block', mt: 4 }}>
          Raccoon · Versión 0.1.0 · Desarrollo
        </Typography>
      </Box>
    </div>
  </>
}
