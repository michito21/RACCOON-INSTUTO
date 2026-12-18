// Adapted from shadcn/ui base-nova sidebar (MIT, see LICENSE-shadcn.txt).
import * as React from 'react'
import { Dialog } from '@base-ui/react/dialog'
import { Button } from '@base-ui/react/button'
import { useMediaQuery } from '@mui/material'
import { SidebarContext, useSidebar, type SidebarContextProps } from './useSidebar'
import './sidebar.css'

const SIDEBAR_COOKIE_NAME = "sidebar_state"
const SIDEBAR_COOKIE_MAX_AGE = 60 * 60 * 24 * 7
const SIDEBAR_WIDTH = "16rem"
const SIDEBAR_WIDTH_MOBILE = "18rem"
const SIDEBAR_WIDTH_ICON = "4.5rem"
const SIDEBAR_KEYBOARD_SHORTCUT = "b"

function SidebarProvider({
  defaultOpen = !document.cookie.split("; ").includes("sidebar_state=false"),
  open: openProp,
  onOpenChange: setOpenProp,
  style,
  children,
  ...props
}: React.ComponentProps<"div"> & {
  defaultOpen?: boolean
  open?: boolean
  onOpenChange?: (open: boolean) => void
}) {
  const isMobile = useMediaQuery('(max-width: 767px)')
  const [openMobile, setOpenMobile] = React.useState(false)

  // This is the internal state of the sidebar.
  // We use openProp and setOpenProp for control from outside the component.
  const [_open, _setOpen] = React.useState(defaultOpen)
  const open = openProp ?? _open
  const setOpen = React.useCallback(
    (value: boolean | ((value: boolean) => boolean)) => {
      const openState = typeof value === "function" ? value(open) : value
      if (setOpenProp) {
        setOpenProp(openState)
      } else {
        _setOpen(openState)
      }

      // This sets the cookie to keep the sidebar state.
      document.cookie = `${SIDEBAR_COOKIE_NAME}=${openState}; path=/; max-age=${SIDEBAR_COOKIE_MAX_AGE}`
    },
    [setOpenProp, open]
  )

  // Helper to toggle the sidebar.
  const toggleSidebar = React.useCallback(() => {
    return isMobile ? setOpenMobile((open) => !open) : setOpen((open) => !open)
  }, [isMobile, setOpen, setOpenMobile])

  // Adds a keyboard shortcut to toggle the sidebar.
  React.useEffect(() => {
    const handleKeyDown = (event: KeyboardEvent) => {
      if (
        event.key === SIDEBAR_KEYBOARD_SHORTCUT &&
        (event.metaKey || event.ctrlKey)
      ) {
        event.preventDefault()
        toggleSidebar()
      }
    }

    window.addEventListener("keydown", handleKeyDown)
    return () => window.removeEventListener("keydown", handleKeyDown)
  }, [toggleSidebar])

  // We add a state so that we can do data-state="expanded" or "collapsed".
  // This makes it easier to style the sidebar with Tailwind classes.
  const state = open ? "expanded" : "collapsed"

  const contextValue = React.useMemo<SidebarContextProps>(
    () => ({
      state,
      open,
      setOpen,
      isMobile,
      openMobile,
      setOpenMobile,
      toggleSidebar,
    }),
    [state, open, setOpen, isMobile, openMobile, setOpenMobile, toggleSidebar]
  )


  return <SidebarContext.Provider value={contextValue}>
    <div {...props} data-slot="sidebar-wrapper" style={{
      '--sidebar-width': isMobile ? SIDEBAR_WIDTH_MOBILE : open ? SIDEBAR_WIDTH : SIDEBAR_WIDTH_ICON,
      ...style,
    } as React.CSSProperties}>
      {children}
    </div>
  </SidebarContext.Provider>
}

function SidebarTrigger() {
  const { isMobile, open, toggleSidebar, openMobile } = useSidebar()
  const label = isMobile ? 'Abrir menú' : open ? 'Plegar menú' : 'Expandir menú'
  return <Button className="sidebar-trigger" onClick={toggleSidebar} aria-label={label}
    aria-expanded={isMobile ? openMobile : open} title={label + ' (Ctrl+B)'}>
    <i className={'ki-outline ki-' + (isMobile ? 'burger-menu' : 'row-horizontal')} />
  </Button>
}

function Sidebar({ children, style }: React.ComponentProps<'nav'>) {
  const { isMobile, openMobile, setOpenMobile, state } = useSidebar()
  const content = <nav data-slot="sidebar" aria-label="Menú principal"
    data-state={isMobile ? 'expanded' : state} style={style}>{children}</nav>
  if (!isMobile) return <aside className="sidebar-space">{content}</aside>
  return <Dialog.Root open={openMobile} onOpenChange={setOpenMobile}>
    <Dialog.Portal>
      <Dialog.Backdrop className="sidebar-backdrop" />
      <Dialog.Popup className="sidebar-popup" style={{ width: SIDEBAR_WIDTH_MOBILE }}>
        <Dialog.Title className="sr-only">Menú principal</Dialog.Title>
        <Dialog.Close aria-label="Cerrar menú" className="sidebar-close"><i className="ki-outline ki-cross" /></Dialog.Close>
        {content}
      </Dialog.Popup>
    </Dialog.Portal>
  </Dialog.Root>
}

export { Sidebar, SidebarProvider, SidebarTrigger }
