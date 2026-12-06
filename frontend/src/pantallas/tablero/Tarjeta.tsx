// Una tarjeta del tablero, al estilo de macOS (D-133): un recuadro blanco, redondeado y con una
// sombra suave, con su título (h3) y, a la derecha, su acción.
import Paper from '@mui/material/Paper';
import Stack from '@mui/material/Stack';
import Typography from '@mui/material/Typography';
import { useId, type ReactNode } from 'react';
import { GRIS, SOMBRA } from './tonos';

export function Tarjeta({
  titulo,
  subtitulo,
  accion,
  children,
}: {
  titulo: string;
  subtitulo?: string;
  accion?: ReactNode;
  children: ReactNode;
}) {
  const id = useId();
  return (
    <Paper
      component="section"
      aria-labelledby={id}
      elevation={0}
      sx={{
        p: 2.5,
        height: '100%',
        borderRadius: 4,
        border: '1px solid rgba(0, 0, 0, 0.06)',
        boxShadow: SOMBRA,
      }}
    >
      <Stack
        direction="row"
        sx={{ alignItems: 'flex-start', justifyContent: 'space-between', mb: 1.5, gap: 1 }}
      >
        <div>
          <Typography
            id={id}
            component="h3"
            sx={{ fontSize: 17, fontWeight: 600, letterSpacing: '-0.01em' }}
          >
            {titulo}
          </Typography>
          {subtitulo && <Typography sx={{ fontSize: 13, color: GRIS }}>{subtitulo}</Typography>}
        </div>
        {accion}
      </Stack>
      {children}
    </Paper>
  );
}
