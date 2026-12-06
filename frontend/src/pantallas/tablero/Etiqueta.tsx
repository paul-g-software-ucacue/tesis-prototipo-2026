// Una etiqueta de estado: el texto dice el estado y el color lo acompaña (FR-009). Los pares de
// texto y fondo cumplen el contraste de WCAG 2.1 AA.
import Box from '@mui/material/Box';
import type { ReactNode } from 'react';
import { TONOS, type Tono } from './tonos';

export function Etiqueta({ tono, children }: { tono: Tono; children: ReactNode }) {
  const colores = TONOS[tono];
  return (
    <Box
      component="span"
      sx={{
        display: 'inline-flex',
        alignItems: 'center',
        px: 1,
        py: 0.25,
        borderRadius: 999,
        fontSize: '0.75rem',
        fontWeight: 500,
        lineHeight: 1.6,
        color: colores.texto,
        bgcolor: colores.fondo,
        whiteSpace: 'nowrap',
      }}
    >
      {children}
    </Box>
  );
}
