
import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'

import {
  CssBaseline,
  ThemeProvider,
} from '@mui/material'

import {
  QueryClientProvider,
} from '@tanstack/react-query'

import '@fontsource/roboto/300.css'
import '@fontsource/roboto/400.css'
import '@fontsource/roboto/500.css'
import '@fontsource/roboto/700.css'

import { queryClient } from './app/providers/queryClient'
import { raccoonTheme } from './shared/theme/raccoonTheme'

import App from './App'
import './index.css'

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <QueryClientProvider client={queryClient}>
      <ThemeProvider theme={raccoonTheme}>
        <CssBaseline />
        <App />
      </ThemeProvider>
    </QueryClientProvider>
  </StrictMode>,
)
import './ip.css'
