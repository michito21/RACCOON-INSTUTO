
export type EstadoInstalacion =
    | 'PENDIENTE'
    | 'CONFIGURADA'

export interface InstalacionResponse {
    estado: EstadoInstalacion
    configuracionInstitucionalCompleta: boolean
}

export async function getEstadoInstalacion(
    signal?: AbortSignal,
): Promise<InstalacionResponse> {

    const response = await fetch(
        '/api/v1/core/instalacion/estado',
        {
            method: 'GET',

            headers: {
                Accept: 'application/json',
            },

            cache: 'no-store',
            signal,
        },
    )

    if (!response.ok) {
        throw new Error(
            `No se pudo consultar la instalacion: HTTP ${response.status}`,
        )
    }

    const data: unknown = await response.json()

    if (
        typeof data !== 'object' ||
        data === null ||
        !('estado' in data) ||
        !('configuracionInstitucionalCompleta' in data)
    ) {
        throw new Error('Respuesta de instalacion no valida')
    }

    const estado = data.estado

    const completa =
        data.configuracionInstitucionalCompleta

    if (
        (estado !== 'PENDIENTE' &&
            estado !== 'CONFIGURADA') ||
        typeof completa !== 'boolean'
    ) {
        throw new Error('Estado de instalacion no reconocido')
    }

    if (completa !== (estado === 'CONFIGURADA')) {
        throw new Error('Estado de instalacion inconsistente')
    }

    return {
        estado,
        configuracionInstitucionalCompleta: completa,
    }
}
