
import { createTheme } from '@mui/material/styles'

export const raccoonTheme = createTheme({
    palette: {
        mode: 'light',

        primary: {
            main: '#1D4ED8',
            dark: '#1E3A8A',
            light: '#60A5FA',
        },

        secondary: {
            main: '#0891B2',
        },

        background: {
            default: '#F1F5F9',
            paper: '#FFFFFF',
        },

        text: {
            primary: '#0F172A',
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
