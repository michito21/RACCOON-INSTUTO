import { useEffect } from 'react'

export function useIdentidadNavegador(titulo: string, faviconUrl: string | undefined) {
  useEffect(() => {
    const anterior = document.title
    document.title = titulo
    return () => { document.title = anterior }
  }, [titulo])

  useEffect(() => {
    if (!faviconUrl) return
    const recursoUrl = faviconUrl
    const controlador = new AbortController()
    let urlLocal: string | undefined
    let icono: HTMLLinkElement | undefined
    const anteriores: HTMLLinkElement[] = []

    async function cargar() {
      try {
        const respuesta = await fetch(recursoUrl, {
          credentials: 'same-origin', cache: 'no-store', signal: controlador.signal,
        })
        if (!respuesta.ok || respuesta.headers.get('Content-Type')?.split(';')[0] !== 'image/png') return
        const imagen = await respuesta.blob()
        if (controlador.signal.aborted || imagen.size === 0 || imagen.size > 524288) return
        urlLocal = URL.createObjectURL(imagen)
        for (const link of document.head.querySelectorAll<HTMLLinkElement>('link[rel~="icon"]')) {
          anteriores.push(link)
          link.remove()
        }
        icono = document.createElement('link')
        icono.rel = 'icon'
        icono.type = 'image/png'
        icono.href = urlLocal
        document.head.append(icono)
      } catch {
        // Conservar el icono original si la consulta falla o se cancela.
      }
    }
    void cargar()
    return () => {
      controlador.abort()
      icono?.remove()
      for (const link of anteriores) document.head.append(link)
      if (urlLocal) URL.revokeObjectURL(urlLocal)
    }
  }, [faviconUrl])
}

