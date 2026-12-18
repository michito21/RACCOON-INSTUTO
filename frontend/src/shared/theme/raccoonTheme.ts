import { TOKENS_INSTITUCIONALES } from './tokensInstitucionales'
import { createTheme } from '@mui/material/styles'

export const raccoonTheme = createTheme({
    palette: {
        mode: 'light',

        primary: {
            main: TOKENS_INSTITUCIONALES.colores.principal,
            dark: TOKENS_INSTITUCIONALES.colores.principalOscuro,
            light: TOKENS_INSTITUCIONALES.colores.principalClaro,
        },

        secondary: {
            main: TOKENS_INSTITUCIONALES.colores.secundario,
        },

        background: {
            default: TOKENS_INSTITUCIONALES.colores.fondo,
            paper: TOKENS_INSTITUCIONALES.colores.superficie,
        },

        text: {
            primary: TOKENS_INSTITUCIONALES.colores.textoPrincipal,
            secondary: TOKENS_INSTITUCIONALES.colores.textoSecundario,
        },

        success: {
            main: TOKENS_INSTITUCIONALES.colores.exito,
        },

        warning: {
            main: TOKENS_INSTITUCIONALES.colores.advertencia,
        },

        error: {
            main: TOKENS_INSTITUCIONALES.colores.error,
        },
    },

    typography: {
        fontFamily: TOKENS_INSTITUCIONALES.tipografia.familia,

        h4: {
            fontWeight: 700,
        },

        h5: {
            fontWeight: 600,
        },

        h6: {
            fontWeight: 600,
        },

        button: {
            textTransform: 'none',
            fontWeight: 500,
        },
    },

    shape: {
        borderRadius: TOKENS_INSTITUCIONALES.forma.radioBorde,
    },

    components: {
        MuiButton: {
            defaultProps: {
                disableElevation: true,
            },
        },

        MuiCard: {
            defaultProps: {
                variant: 'outlined',
            },
        },

        MuiPaper: {
            styleOverrides: {
                root: {
                    backgroundImage: 'none',
                },
            },
        },
    },
})
