import { Button, Dialog, DialogActions, DialogContent, DialogTitle, Typography } from '@mui/material'

export default function AvisoOperacion({ mensaje, cerrar, titulo = 'Operación no disponible' }: { mensaje: string | null; cerrar: () => void; titulo?: string }) {
  return <Dialog open={mensaje !== null} onClose={cerrar} fullWidth maxWidth="xs" aria-labelledby="aviso-operacion-titulo">
    <DialogTitle id="aviso-operacion-titulo">{titulo}</DialogTitle>
    <DialogContent dividers><Typography sx={{ overflowWrap: 'anywhere' }}>{mensaje}</Typography></DialogContent>
    <DialogActions><Button autoFocus variant="contained" onClick={cerrar}>Entendido</Button></DialogActions>
  </Dialog>
}
