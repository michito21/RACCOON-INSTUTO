
export interface Sesion {
    autenticado: true
    usuario: string
    nombreCompleto: string | null
    autorizado: boolean
    emisor: string
    sujeto: string
    csrfParameterName: string
    csrfToken: string
}

export async function getSesion(
    signal?: AbortSignal,
): Promise<Sesion | null> {

    const response = await fetch('/api/v1/auth/sesion', {
        method: 'GET',
        credentials: 'same-origin',
        cache: 'no-store',

        headers: {
            Accept: 'application/json',
        },

        signal,
    })

    if (response.status === 401) {
        return null
    }

    if (!response.ok) {
        throw new Error('No se pudo consultar la sesión')
    }

    const data: unknown = await response.json()

    if (
        typeof data !== 'object' ||
        data === null
    ) {
        throw new Error('Respuesta de sesión no válida')
    }

    if (
        !('autenticado' in data) ||
        data.autenticado !== true ||
        !('usuario' in data) ||
        typeof data.usuario !== 'string' ||
        !('nombreCompleto' in data) ||
        !('autorizado' in data) ||
        typeof data.autorizado !== 'boolean' ||
        !('emisor' in data) ||
        typeof data.emisor !== 'string' ||
        !data.emisor ||
        !('sujeto' in data) ||
        typeof data.sujeto !== 'string' ||
        !data.sujeto ||
        !('csrfParameterName' in data) ||
        typeof data.csrfParameterName !== 'string' ||
        !('csrfToken' in data) ||
        typeof data.csrfToken !== 'string'
    ) {
        throw new Error('Datos de sesión incompletos')
    }

    const nombreCompleto = data.nombreCompleto

    if (
        typeof nombreCompleto !== 'string' &&
        nombreCompleto !== null
    ) {
        throw new Error('Nombre de usuario no válido')
    }

    return {
        autenticado: true,
        usuario: data.usuario,
        autorizado: data.autorizado,
        emisor: data.emisor,
        sujeto: data.sujeto,

        nombreCompleto:
            typeof nombreCompleto === 'string'
                ? nombreCompleto
                : null,

        csrfParameterName: data.csrfParameterName,
        csrfToken: data.csrfToken,
    }
}
