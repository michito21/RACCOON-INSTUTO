
import { useQuery } from '@tanstack/react-query'

import { getSesion } from '../api/sesionApi'

export function useSesion() {

    return useQuery({
        queryKey: ['seguridad', 'sesion'],

        queryFn: ({ signal }) => getSesion(signal),

        staleTime: 0,

        retry: false,

        refetchOnWindowFocus: true,

        refetchOnReconnect: true,

        refetchInterval: 30_000,

        refetchIntervalInBackground: false,
    })
}
