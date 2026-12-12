
export interface SystemHealth {
    status: string
    groups?: string[]
}

export async function getSystemHealth(
    signal?: AbortSignal,
): Promise<SystemHealth> {
    const response = await fetch('/actuator/health', {
        method: 'GET',
        headers: {
            Accept: 'application/json',
        },
        cache: 'no-store',
        signal,
    })

    if (!response.ok && response.status !== 503) {
        throw new Error('No se pudo consultar el sistema')
    }

    const data: unknown = await response.json()

    if (
        typeof data !== 'object' ||
        data === null ||
        !('status' in data) ||
        typeof data.status !== 'string'
    ) {
        throw new Error('Respuesta del sistema no valida')
    }

    return {
        status: data.status,
    }
}
