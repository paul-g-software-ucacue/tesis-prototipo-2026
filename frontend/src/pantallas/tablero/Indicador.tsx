// Un indicador del tablero, al estilo de macOS (D-133): el título en gris, el número grande y
// seguido de su texto. Cada número va con su texto (FR-009).
import Box from '@mui/material/Box';
import Paper from '@mui/material/Paper';
import Stack from '@mui/material/Stack';
import Typography from '@mui/material/Typography';
import { useId, type ComponentType, type ReactNode } from 'react';
import { GRIS, SOMBRA, TONOS, type Tono } from './tonos';

export function Indicador({
  titulo,
  Icono,
  tono,
  valor,
  pie,
  lateral,
  children,
}: {
  titulo: string;
  Icono: ComponentType<{ sx?: object }>;
  tono: Tono;
  valor: ReactNode;
  pie?: ReactNode;
  /** Un gráfico pequeño a la derecha del número, decorativo. */
  lateral?: ReactNode;
  children?: ReactNode;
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
      <Stack direction="row" spacing={1} sx={{ alignItems: 'center', mb: 1 }}>
        <Box
          sx={{
            width: 28,
            height: 28,
            borderRadius: 2,
            display: 'grid',
            placeItems: 'center',
            color: '#fff',
            bgcolor: TONOS[tono].trazo,
          }}
        >
          <Icono sx={{ fontSize: 18 }} />
        </Box>
        <Typography
          id={id}
          component="h3"
          sx={{ fontSize: 13, fontWeight: 500, color: GRIS, letterSpacing: '0.01em' }}
        >
          {titulo}
        </Typography>
      </Stack>
      <Stack direction="row" sx={{ alignItems: 'center', justifyContent: 'space-between' }}>
        <Typography
          component="p"
          sx={{ fontSize: 34, fontWeight: 600, lineHeight: 1.15, letterSpacing: '-0.02em' }}
        >
          {valor}
        </Typography>
        {lateral}
      </Stack>
      {children}
      {pie && <Box sx={{ mt: 1 }}>{pie}</Box>}
    </Paper>
  );
}
