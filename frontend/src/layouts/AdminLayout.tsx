import { useState, type ReactNode } from 'react'
import { useMenuOculto } from '../shared/navigation/preferenciasMenu'
import { RUTA_CATALOGOS, RUTA_TIPOS_AMBIENTE } from '../shared/navigation/rutasCatalogos'
import { alpha } from '@mui/material/styles'
import { colorTexto, useTemaInstitucional } from '../shared/theme/temaInstitucionalContext'
import { recursoVisualUrl } from '../features/core/api/aparienciaApi'
import {
  AppBar, Box, Chip, Divider, Drawer, IconButton, List,
  ListItemButton, ListItemIcon, ListItemText, Toolbar, Typography,
} from '@mui/material'
import MenuIcon from '@mui/icons-material/Menu'
import DashboardIcon from '@mui/icons-material/Dashboard'
import SettingsIcon from '@mui/icons-material/Settings'
import BusinessIcon from '@mui/icons-material/Business'
import LocationOnIcon from '@mui/icons-material/LocationOn'
import PeopleIcon from '@mui/icons-material/People'
import CloudIcon from '@mui/icons-material/Cloud'
import SecurityIcon from '@mui/icons-material/Security'
import SchoolIcon from '@mui/icons-material/School'
import AssignmentIcon from '@mui/icons-material/Assignment'
import PaymentsIcon from '@mui/icons-material/Payments'
import BadgeIcon from '@mui/icons-material/Badge'
import MenuBookIcon from '@mui/icons-material/MenuBook'

const drawerWidth = 250

const menuItems = [
  { id: 'inicio', label: 'Inicio', icon: DashboardIcon, path: '/' },
  { id: 'configuracion', label: 'Configuración', icon: SettingsIcon, path: '/configuracion' },
  { id: 'institucion', label: 'Institución', icon: BusinessIcon, path: '/institucion' },
  { id: 'microsoft365', label: 'Microsoft 365', icon: CloudIcon, path: '/configuracion/microsoft365' },
  { id: 'sedes', label: 'Sedes', icon: LocationOnIcon, path: '/sedes' },
  { id: 'personas', label: 'Personas', icon: PeopleIcon, path: null },
  { id: 'seguridad', label: 'Seguridad', icon: SecurityIcon, path: '/configuracion/identidad-acceso' },
]
const moduleItems = [
  { id: 'academico', label: 'Académico', icon: SchoolIcon },
  { id: 'admision', label: 'Admisión', icon: AssignmentIcon },
  { id: 'finanzas', label: 'Finanzas', icon: PaymentsIcon },
  { id: 'rrhh', label: 'Recursos Humanos', icon: BadgeIcon },
  { id: 'lms', label: 'Aula virtual', icon: MenuBookIcon },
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
  children: ReactNode
  ruta: string
  claveMenu: string
}

export default function AdminLayout({ children, ruta, claveMenu }: AdminLayoutProps) {
  const [mobileOpen, setMobileOpen] = useState(false)
  const claveSubmenuSedes = `${claveMenu}:submenu-sedes`
  const [sedesAbiertas, setSedesAbiertas] = useState(() => {
    try {
      const guardado = sessionStorage.getItem(claveSubmenuSedes)
      return guardado === null ? ruta === '/sedes' : guardado === '1'
    } catch { return ruta === '/sedes' }
  })
  function alternarSubmenuSedes() {
    const abierto = !sedesAbiertas
    setSedesAbiertas(abierto)
    try { sessionStorage.setItem(claveSubmenuSedes, abierto ? '1' : '0') }
    catch { /* La navegacion sigue disponible sin almacenamiento. */ }
  }
  const configuracion = useSubmenu(`${claveMenu}:submenu-configuracion`, ruta === '/configuracion' || ruta.startsWith('/configuracion/'))
  const catalogos = useSubmenu(`${claveMenu}:submenu-catalogos`, ruta === RUTA_CATALOGOS || ruta === RUTA_TIPOS_AMBIENTE)
  const ocultos = useMenuOculto(claveMenu)
  const modulosVisibles = moduleItems.filter(item => !ocultos.includes(item.id))
  const { apariencia, recursos } = useTemaInstitucional()
  const fondo = apariencia.colorMenuLateral
  const texto = colorTexto(fondo)
  const fondoOscuro = texto === '#FFFFFF'
  const logoClaro = recursos.find(r => r.tipo === 'LOGOTIPO')
  const logoOscuro = recursos.find(r => r.tipo === 'LOGOTIPO_OSCURO')
  const logo = fondoOscuro ? (logoOscuro ?? logoClaro) : (logoClaro ?? logoOscuro)
  const logoUrl = logo ? recursoVisualUrl(logo.tipo, logo.fechaActualizacion) : undefined
  const fondoLogo = logo?.tipo === 'LOGOTIPO_OSCURO' ? (fondoOscuro ? fondo : '#0F172A') : '#FFFFFF'
  const nombre = apariencia.nombrePlataforma || 'RACCOON INSTITUTO'
  const seleccionado = apariencia.colorPrincipal
  const textoSeleccionado = colorTexto(seleccionado)
  const activa = ruta === '/sedes' || ruta === '/institucion' || ruta === '/configuracion/microsoft365' || ruta === '/configuracion/identidad-acceso' ? ruta
    : ruta === '/configuracion' || ruta.startsWith('/configuracion/') ? '/configuracion' : '/'
  const navigation = (
    <Box>
      <Box sx={{ p: 3 }}>
        <IdentidadInstitucional key={logoUrl ?? 'predeterminado'} url={logoUrl} nombre={nombre} fondo={fondoLogo} />
      </Box>
      <Divider sx={{ borderColor: alpha(texto, 0.3) }} />
      <Typography variant="caption" sx={{ display: 'block', px: 3, pt: 3, color: texto }}>
        ADMINISTRACIÓN
      </Typography>
      <List>
        {menuItems.filter(item => !ocultos.includes(item.id)).map(({ label, icon: Icon, path }) => {
          const contenido = (
            <>
              <ListItemIcon sx={{ color: 'inherit' }}><Icon /></ListItemIcon>
              <ListItemText primary={label} />
            </>
          )
          const estilo = {
            mx: 1, borderRadius: 2,
            '&:hover': { backgroundColor: alpha(texto, 0.08) },
            '&.Mui-selected, &.Mui-selected:hover': { backgroundColor: seleccionado, color: textoSeleccionado, outline: `1px solid ${texto}`, outlineOffset: '-1px' },
          }
          if (path === '/configuracion') {
            const opciones = [
              { label: 'Apariencia', href: '/configuracion/apariencia' },
              { label: 'Regionalización', href: '/configuracion/regionalizacion' },
            ]
            return <Box key={label}>
              <Box sx={{ display: 'flex', alignItems: 'center' }}>
                <ListItemButton component="a" href={path} selected={ruta === path} aria-current={ruta === path ? 'page' : undefined} onClick={() => setMobileOpen(false)} sx={{ ...estilo, flex: 1, minWidth: 0 }}>{contenido}</ListItemButton>
                <IconButton size="small" aria-label={configuracion.abierto ? 'Ocultar submenús de Configuración' : 'Mostrar submenús de Configuración'} aria-expanded={configuracion.abierto} onClick={configuracion.alternar} sx={{ color: 'inherit', mr: 1 }}>
                  <Typography component="span" aria-hidden="true" sx={{ fontSize: 18 }}>{configuracion.abierto ? '▾' : '▸'}</Typography>
                </IconButton>
              </Box>
              {configuracion.abierto && <>
                {opciones.map(o => <ListItemButton key={o.href} component="a" href={o.href} selected={ruta === o.href} aria-current={ruta === o.href ? 'page' : undefined} onClick={() => setMobileOpen(false)} sx={{ ...estilo, pl: 5, py: 0.5 }}><ListItemText primary={o.label} /></ListItemButton>)}
                <Box sx={{ display: 'flex', alignItems: 'center' }}>
                  <ListItemButton component="a" href={RUTA_CATALOGOS} selected={ruta === RUTA_CATALOGOS} aria-current={ruta === RUTA_CATALOGOS ? 'page' : undefined} onClick={() => setMobileOpen(false)} sx={{ ...estilo, flex: 1, minWidth: 0, pl: 5, py: 0.5 }}><ListItemText primary="Catálogos institucionales" /></ListItemButton>
                  <IconButton size="small" aria-label={catalogos.abierto ? 'Ocultar submenús de Catálogos' : 'Mostrar submenús de Catálogos'} aria-expanded={catalogos.abierto} onClick={catalogos.alternar} sx={{ color: 'inherit', mr: 1 }}>
                    <Typography component="span" aria-hidden="true" sx={{ fontSize: 18 }}>{catalogos.abierto ? '▾' : '▸'}</Typography>
                  </IconButton>
                </Box>
                {catalogos.abierto && <ListItemButton component="a" href={RUTA_TIPOS_AMBIENTE} selected={ruta === RUTA_TIPOS_AMBIENTE} aria-current={ruta === RUTA_TIPOS_AMBIENTE ? 'page' : undefined} onClick={() => setMobileOpen(false)} sx={{ ...estilo, pl: 7, py: 0.5 }}><ListItemText primary="Tipos de ambiente" /></ListItemButton>}
              </>}
            </Box>
          }
          if (path === '/sedes') {
            const p = new URLSearchParams(window.location.search)
            const vista = p.has('infraestructura') || p.get('vista') === 'edificios' ? 'edificios' : p.has('locales') || p.get('vista') === 'locales' ? 'locales' : 'sedes'
            const contexto = new URLSearchParams()
            if (activa === path && p.has('locales')) contexto.set('locales', p.get('locales') ?? '')
            const sedeQuery = contexto.toString() ? `${contexto.toString()}&` : ''
            if (activa === path && p.has('infraestructura')) contexto.set('infraestructura', p.get('infraestructura') ?? '')
            const infraQuery = contexto.toString() ? `${contexto.toString()}&` : ''
            const opciones = [
              { id: 'locales', label: 'Locales', href: `/sedes?${sedeQuery}vista=locales` },
              { id: 'edificios', label: 'Ambientes', href: `/sedes?${infraQuery}vista=edificios` },
            ]
            return <Box key={label}>
              <Box sx={{ display: 'flex', alignItems: 'center' }}>
              <ListItemButton component="a" href={path} selected={activa === path && vista === 'sedes'} aria-current={activa === path && vista === 'sedes' ? 'page' : undefined} onClick={() => setMobileOpen(false)} sx={{ ...estilo, flex: 1, minWidth: 0 }}>{contenido}</ListItemButton>
                <IconButton size="small" aria-label={sedesAbiertas ? 'Ocultar submenús de Sedes' : 'Mostrar submenús de Sedes'} aria-expanded={sedesAbiertas} onClick={alternarSubmenuSedes} sx={{ color: 'inherit', mr: 1 }}>
                  <Typography component="span" aria-hidden="true" sx={{ fontSize: 18 }}>{sedesAbiertas ? '▾' : '▸'}</Typography>
                </IconButton>
              </Box>
              {sedesAbiertas && opciones.map(o => <ListItemButton key={o.id} component="a" href={o.href} selected={activa === path && vista === o.id} aria-current={activa === path && vista === o.id ? 'page' : undefined} onClick={() => setMobileOpen(false)} sx={{ ...estilo, pl: 5, py: 0.5 }}><ListItemText primary={o.label} /></ListItemButton>)}
            </Box>
          }
          return path ? (
            <ListItemButton key={label} component="a" href={path}
              selected={activa === path}
              aria-current={activa === path ? 'page' : undefined}
              onClick={() => setMobileOpen(false)} sx={estilo}>
              {contenido}
            </ListItemButton>
          ) : (
            <ListItemButton key={label} disabled sx={estilo}>{contenido}</ListItemButton>
          )
        })}
      </List>
      {modulosVisibles.length > 0 && <>
      <Divider sx={{ borderColor: alpha(texto, 0.3) }} />
      <Typography variant="caption" sx={{ display: 'block', px: 3, pt: 3, color: texto }}>
        MÓDULOS INSTITUCIONALES
      </Typography>
      <List>
        {modulosVisibles.map(({ label, icon: Icon }) => (
          <ListItemButton key={label} disabled>
            <ListItemIcon sx={{ color: 'inherit' }}><Icon /></ListItemIcon>
            <ListItemText primary={label} />
          </ListItemButton>
        ))}
      </List>
      </>}
    </Box>
  )

  return (
    <Box sx={{ display: 'flex', minHeight: '100vh' }}>
      <AppBar position="fixed" elevation={0} sx={{
        bgcolor: '#FFFFFF', color: '#0F172A', borderBottom: '1px solid #E2E8F0',
        width: { md: `calc(100% - ${drawerWidth}px)` },
        ml: { md: `${drawerWidth}px` },
      }}>
        <Toolbar>
          <IconButton aria-label="Abrir menú" onClick={() => setMobileOpen(true)}
            sx={{ mr: 2, display: { md: 'none' } }}><MenuIcon /></IconButton>
          <Typography variant="h6" sx={{ flexGrow: 1 }}>Gestión Institucional</Typography>
          <Chip label="DEV" color="warning" size="small" variant="outlined" />
        </Toolbar>
      </AppBar>
      <Box component="nav" sx={{ width: { md: drawerWidth }, flexShrink: 0 }}>
        <Drawer variant="temporary" open={mobileOpen} onClose={() => setMobileOpen(false)}
          sx={{ display: { xs: 'block', md: 'none' },
            '& .MuiDrawer-paper': { width: drawerWidth, bgcolor: fondo, color: texto } }}>
          {navigation}
        </Drawer>
        <Drawer variant="permanent" open
          sx={{ display: { xs: 'none', md: 'block' },
            '& .MuiDrawer-paper': { width: drawerWidth, bgcolor: fondo, color: texto, border: 0 } }}>
          {navigation}
        </Drawer>
      </Box>
      <Box component="main" sx={{ flexGrow: 1, minWidth: 0, p: { xs: 2, md: 4 } }}>
        <Toolbar />
        {children}
        <Typography variant="caption" color="text.secondary" sx={{ display: 'block', mt: 4 }}>
          RACCOON_INSTITUTO | Versión 0.1.0 | Desarrollo
        </Typography>
      </Box>
    </Box>
  )
}
