
import { useQuery } from '@tanstack/react-query'

import {
    getEstadoInstalacion,
} from '../api/instalacionApi'

export const instalacionQueryKey = [
    'core',
    'instalacion',
    'estado',
] as const

export function useInstalacion() {
    return useQuery({
        queryKey: instalacionQueryKey,

        queryFn: ({ signal }) =>
            getEstadoInstalacion(signal),

        retry: false,

        refetchInterval: 30_000,

        refetchIntervalInBackground: false,
    })
}
