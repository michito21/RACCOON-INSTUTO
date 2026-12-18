import { useQuery } from '@tanstack/react-query'
import { useRegionalizacion } from '../../../shared/regionalizacion/regionalizacionContext'

import {
    Accordion,
    AccordionDetails,
    AccordionSummary,
    Alert,
    Box,
    Button,
    Card,
    CardContent,
    Chip,
    CircularProgress,
    Divider,
    Stack,
    Typography,
} from '@mui/material'

import RefreshIcon from '@mui/icons-material/Refresh'
import ExpandMoreIcon from '@mui/icons-material/ExpandMore'
import SchoolIcon from '@mui/icons-material/School'
import PeopleIcon from '@mui/icons-material/People'
import BusinessIcon from '@mui/icons-material/Business'
import MenuBookIcon from '@mui/icons-material/MenuBook'

import {
    getSystemHealth,
} from '../../../shared/api/systemApi'

import {
    useInstalacion,
} from '../hooks/useInstalacion'

import { getInstitucion, INSTITUCION_QUERY_KEY } from '../api/institucionApi'

import { getSedes, SEDES_QUERY_KEY } from '../api/sedesApi'

const indicators = [
    { label: 'Estudiantes', icon: SchoolIcon },
    { label: 'Docentes', icon: PeopleIcon },
    { label: 'Sedes', icon: BusinessIcon },
    { label: 'Carreras', icon: MenuBookIcon },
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

            <Box>
                <Typography
                    variant="overline"
                    color="text.secondary"
                >
                    ADMINISTRACIÓN / INICIO
                </Typography>

                <Typography variant="h4">
                    Panel principal
                </Typography>

                <Typography
                    color="text.secondary"
                    sx={{ mt: 1 }}
                >
                    Bienvenido a {institucion.data?.nombreComercial || 'RACCOON_INSTITUTO'}
                </Typography>
            </Box>

            <Alert severity="info">
                Entorno de desarrollo. Autenticación y autorización administrativa habilitadas.
                Los módulos operativos aún están pendientes.
            </Alert>

            <Box
                sx={{
                    display: 'grid',

                    gridTemplateColumns: {
                        xs: '1fr',
                        sm: 'repeat(2, 1fr)',
                        lg: 'repeat(4, 1fr)',
                    },

                    gap: 2,
                }}
            >
                {indicators.map(({ label, icon: Icon }) => (
                    <Card key={label}>
                        <CardContent>

                            <Icon color="primary" fontSize="large" />

                            <Typography color="text.secondary">
                                {label}
                            </Typography>

                            <Typography
                                variant="h4"
                                sx={{ my: 1 }}
                            >
                                {label === 'Sedes' && sedes.isSuccess ? numero(sedes.data.filter(s => s.activo).length) : '—'}
                            </Typography>

                            <Typography
                                variant="caption"
                                color="text.secondary"
                            >
                                {label === 'Sedes' ? (sedes.isError ? 'No disponible' : sedes.isPending ? 'Consultando…' : 'Sedes activas') : 'Módulo pendiente'}
                            </Typography>

                            {label === 'Sedes' && <Box><Button component="a" href="/sedes" size="small">Administrar sedes</Button></Box>}
                        </CardContent>
                    </Card>
                ))}
            </Box>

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

            <Card>
                <CardContent>
                    <Stack spacing={2}>

                        <Typography variant="h6">
                            Configuración inicial
                        </Typography>

                        {instalacion.isPending ? (
                            <Typography color="text.secondary">
                                Consultando estado de instalación...
                            </Typography>
                        ) : instalacion.isError ? (
                            <Alert severity="warning">
                                No es posible determinar el estado
                                actual de la institución.
                            </Alert>
                        ) : configurada ? (
                            <Alert severity="success">
                                La configuración institucional
                                ha sido completada.
                            </Alert>
                        ) : (
                            <Alert severity="warning">
                                La institución todavía no ha sido
                                configurada.
                            </Alert>
                        )}

                        <Typography color="text.secondary">
                            Registra o actualiza los datos generales de la institución
                            desde el módulo institucional.
                        </Typography>

                        <Box>
                            <Button component="a" href="/institucion" variant="outlined" disabled={!instalacion.isSuccess}>
                                {configurada
                                    ? 'Administrar institución'
                                    : 'Configurar institución'}
                            </Button>
                        </Box>

                    </Stack>
                </CardContent>
            </Card>

        </Stack>
    )
}
