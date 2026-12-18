import { TOKENS_INSTITUCIONALES } from '../../../shared/theme/tokensInstitucionales'
import { useQuery } from '@tanstack/react-query'
import { useRegionalizacion } from '../../../shared/regionalizacion/regionalizacionContext'

import {
    Accordion,
    AccordionDetails,
    AccordionSummary,
    Alert,
    Box,
    Button,
    Chip,
    CircularProgress,
    Divider,
    Stack,
    Typography,
} from '@mui/material'

import RefreshIcon from '@mui/icons-material/Refresh'
import ExpandMoreIcon from '@mui/icons-material/ExpandMore'
import {
    getSystemHealth,
} from '../../../shared/api/systemApi'

import {
    useInstalacion,
} from '../hooks/useInstalacion'

import { getInstitucion, INSTITUCION_QUERY_KEY } from '../api/institucionApi'

import { getSedes, SEDES_QUERY_KEY } from '../api/sedesApi'

const accesos = [
  { label: 'Institución', icon: 'bank', href: '/institucion' },
  { label: 'Sedes', icon: 'geolocation', href: '/sedes' },
  { label: 'Microsoft 365', icon: 'cloud', href: '/configuracion/microsoft365' },
  { label: 'Seguridad', icon: 'shield-tick', href: '/configuracion/identidad-acceso' },
]

export default function DashboardPage() {
    const { fechaHora, numero } = useRegionalizacion()
    const sedes = useQuery({ queryKey: SEDES_QUERY_KEY, queryFn: ({ signal }) => getSedes(signal), retry: false })

    const health = useQuery({
        queryKey: ['system', 'health'],

        queryFn: ({ signal }) =>
            getSystemHealth(signal),

        retry: false,

        refetchInterval: 30_000,

        refetchIntervalInBackground: false,
    })

    const instalacion = useInstalacion()

    const institucion = useQuery({
        queryKey: INSTITUCION_QUERY_KEY,
        queryFn: ({ signal }) => getInstitucion(signal),
        retry: false,
    })

    const actualizando =
        health.isFetching || instalacion.isFetching || institucion.isFetching || sedes.isFetching

    const configurada =
        instalacion.isSuccess &&
        instalacion.data.configuracionInstitucionalCompleta

    const estadoSistema = health.isError || instalacion.isError || institucion.isError
        ? { etiqueta: 'Revisar', color: 'error' as const }
        : health.isPending || instalacion.isPending || institucion.isPending
            ? { etiqueta: 'Consultando…', color: 'default' as const }
            : health.data?.status === 'UP' && configurada
                ? { etiqueta: 'Operativo', color: 'success' as const }
                : { etiqueta: 'Revisar', color: 'warning' as const }

    function refreshSystem() {
        void Promise.all([
            health.refetch(),
            instalacion.refetch(),
            institucion.refetch(),
            sedes.refetch(),
        ])
    }

    return (
        <Stack spacing={3}>

            <section className="ip-hero">
              <div className="ip-tag"><i className="ki-outline ki-element-11" /> Administración</div>
              <h1>Panel principal</h1>
              <p>{institucion.data?.nombreComercial || TOKENS_INSTITUCIONALES.identidad.nombrePlataforma}</p>
              <a href="/institucion" className="kt-btn ip-primary">Administrar institución <i className="ki-outline ki-arrow-right" /></a>
            </section>
            <section className="ip-section">
              <h2>Accesos rápidos</h2>
              <div className="ip-links">
                {accesos.map(item => <a key={item.href} href={item.href} className="kt-card ip-link">
                  <i className={'ki-outline ki-' + item.icon} />
                  {item.label}
                  <i className="ki-outline ki-arrow-up-right" />
                </a>)}
              </div>
            </section>
            <section className="kt-card ip-sites">
              <div className="kt-card-header">
                <h2>Sedes {sedes.isSuccess && <small>{numero(sedes.data.filter(s => s.activo).length)} activas</small>}</h2>
                <a href="/sedes">Administrar sedes <i className="ki-outline ki-arrow-right" /></a>
              </div>
              {sedes.isPending ? <Box sx={{ p: 3 }}><CircularProgress size={20} /></Box>
                : sedes.isError ? <Alert severity="error">No se pudo cargar el listado de sedes.</Alert>
                : !sedes.data.length ? <Box sx={{ p: 3 }}>Sin sedes registradas.</Box>
                : <div className="ip-scroll"><table className="kt-table">
                  <thead><tr><th>Sede</th><th>Localidad</th><th>Estado</th><th>Locales</th></tr></thead>
                  <tbody>{sedes.data.slice(0, 5).map(s => <tr key={s.idSede}>
                    <td><i className="ki-outline ki-bank" /> {s.datos.nombre}</td>
                    <td>{s.datos.localidad || '—'}</td>
                    <td><span className={s.activo ? 'ip-active' : ''}>{s.activo ? 'Activa' : 'Inactiva'}</span></td>
                    <td><a href={'/sedes?locales=' + s.idSede}>Ver locales <i className="ki-outline ki-right" /></a></td>
                  </tr>)}</tbody>
                </table></div>}
            </section>
            <Accordion disableGutters defaultExpanded={false} sx={{ borderRadius: 2, '&:before': { display: 'none' } }}>
                <AccordionSummary
                    expandIcon={<ExpandMoreIcon />}
                    id="estado-sistema-titulo"
                    aria-controls="estado-sistema-detalle"
                >
                    <Stack direction="row" spacing={2} sx={{ alignItems: 'center', flexWrap: 'wrap', width: '100%', pr: 2 }}>
                        <Typography variant="h6" sx={{ flexGrow: 1 }}>
                            Estado del sistema
                        </Typography>
                        <Chip size="small" label={estadoSistema.etiqueta} color={estadoSistema.color} />
                    </Stack>
                </AccordionSummary>
                <AccordionDetails>
                    <Stack spacing={2}>
                        <Divider />

                        <Stack
                            direction="row"
                            sx={{
                                justifyContent: 'space-between',
                                alignItems: 'center',
                            }}
                        >
                            <Typography>Frontend React</Typography>

                            <Chip
                                label="Operativo"
                                color="success"
                            />
                        </Stack>

                        <Divider />

                        <Stack
                            direction="row"
                            sx={{
                                justifyContent: 'space-between',
                                alignItems: 'center',
                            }}
                        >
                            <Typography>
                                Salud del backend
                            </Typography>

                            {health.isPending ? (
                                <CircularProgress size={24} />
                            ) : health.isError ? (
                                <Chip
                                    label="No disponible"
                                    color="error"
                                />
                            ) : health.data?.status === 'UP' ? (
                                <Chip
                                    label="Operativo"
                                    color="success"
                                />
                            ) : (
                                <Chip
                                    label={
                                        health.data?.status === 'DOWN' ||
                                            health.data?.status === 'OUT_OF_SERVICE'
                                            ? 'No saludable'
                                            : 'Desconocido'
                                    }
                                    color="warning"
                                />
                            )}
                        </Stack>

                        <Divider />

                        <Stack
                            direction="row"
                            sx={{
                                justifyContent: 'space-between',
                                alignItems: 'center',
                            }}
                        >
                            <Typography>
                                Configuración institucional
                            </Typography>

                            {instalacion.isPending ? (
                                <CircularProgress size={24} />
                            ) : instalacion.isError ? (
                                <Chip
                                    label="No disponible"
                                    color="error"
                                />
                            ) : (
                                <Chip
                                    label={
                                        configurada
                                            ? 'Configurada'
                                            : 'Pendiente'
                                    }
                                    color={
                                        configurada
                                            ? 'success'
                                            : 'warning'
                                    }
                                />
                            )}
                        </Stack>

                        <Divider />

                        <Stack
                            direction="row"
                            sx={{
                                justifyContent: 'space-between',
                                alignItems: 'center',
                            }}
                        >
                            <Typography>
                                Autenticación institucional
                            </Typography>

                            <Chip
                                label="Autenticado"
                                color="success"
                            />
                        </Stack>

                        <Divider />

                        {instalacion.isError && (
                            <Alert severity="error">
                                No se pudo consultar el estado
                                institucional desde el backend.
                            </Alert>
                        )}

                        <Box>
                            <Button
                                variant="contained"

                                startIcon={
                                    actualizando ? (
                                        <CircularProgress
                                            size={18}
                                            color="inherit"
                                        />
                                    ) : (
                                        <RefreshIcon />
                                    )
                                }

                                onClick={refreshSystem}

                                disabled={actualizando}
                            >
                                Actualizar estado
                            </Button>
                        </Box>

                        {instalacion.isSuccess && (
                            <Typography
                                variant="caption"
                                color="text.secondary"
                            >
                                Última consulta institucional:{' '}
                                {fechaHora(instalacion.dataUpdatedAt)}
                            </Typography>
                        )}

                    </Stack>
                </AccordionDetails>
            </Accordion>

        </Stack>
    )
}
