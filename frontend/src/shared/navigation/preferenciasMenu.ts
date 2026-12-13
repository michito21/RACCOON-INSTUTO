import { useSyncExternalStore } from 'react'

export const accesosOpcionales = [
  { id: 'institucion', nombre: 'Institución', grupo: 'Administración' },
  { id: 'microsoft365', nombre: 'Microsoft 365', grupo: 'Administración' },
  { id: 'sedes', nombre: 'Sedes', grupo: 'Administración' },
  { id: 'personas', nombre: 'Personas', grupo: 'Administración' },
  { id: 'seguridad', nombre: 'Seguridad', grupo: 'Administración' },
  { id: 'academico', nombre: 'Académico', grupo: 'Módulos institucionales' },
  { id: 'admision', nombre: 'Admisión', grupo: 'Módulos institucionales' },
  { id: 'finanzas', nombre: 'Finanzas', grupo: 'Módulos institucionales' },
  { id: 'rrhh', nombre: 'Recursos Humanos', grupo: 'Módulos institucionales' },
  { id: 'lms', nombre: 'Aula virtual', grupo: 'Módulos institucionales' },
]

const evento = 'raccoon:preferencias-menu'
const permitidos = new Set(accesosOpcionales.map(a => a.id))

export function clavePreferenciasMenu(emisor: string, sujeto: string): string {
  return 'raccoon:menu:v1:' + JSON.stringify([emisor, sujeto])
}

function leerRaw(clave: string): string {
  try { return localStorage.getItem(clave) ?? '[]' } catch { return '[]' }
}

function normalizar(valor: unknown): string[] {
  return Array.isArray(valor)
    ? [...new Set(valor.filter((id): id is string => typeof id === 'string' && permitidos.has(id)))]
    : []
}

function decodificar(raw: string): string[] {
  try { return normalizar(JSON.parse(raw)) } catch { return [] }
}

export function leerMenuOculto(clave: string): string[] {
  return decodificar(leerRaw(clave))
}

export function guardarMenuOculto(clave: string, ocultos: string[]): void {
  localStorage.setItem(clave, JSON.stringify(normalizar(ocultos)))
  window.dispatchEvent(new Event(evento))
}

function suscribir(notificar: () => void): () => void {
  window.addEventListener(evento, notificar)
  window.addEventListener('storage', notificar)
  return () => {
    window.removeEventListener(evento, notificar)
    window.removeEventListener('storage', notificar)
  }
}

export function useMenuOculto(clave: string): string[] {
  const raw = useSyncExternalStore(suscribir, () => leerRaw(clave), () => '[]')
  return decodificar(raw)
}
