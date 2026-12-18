
import { createTheme } from '@mui/material/styles'

export const raccoonTheme = createTheme({
    palette: {
        mode: 'light',

        primary: {
            main: '#0080FF',
            dark: '#004D82',
            light: '#60A5FA',
        },

        secondary: {
            main: '#53E0A9',
        },

        background: {
            default: '#F7F9FC',
            paper: '#FFFFFF',
        },

        text: {
            primary: '#111827',
            secondary: '#64748B',
        },

        success: {
            main: '#16A34A',
        },

        warning: {
            main: '#D97706',
        },

        error: {
            main: '#DC2626',
        },
    },

    typography: {
        fontFamily: '"Roboto", Arial, sans-serif',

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
        borderRadius: 10,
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
