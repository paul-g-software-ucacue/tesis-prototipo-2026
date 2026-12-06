// El tablero trae los gráficos y el árbol: se carga al abrirlo, para que no pesen en el resto de
// la SPA (D-132).
import CircularProgress from '@mui/material/CircularProgress';
import { lazy, Suspense } from 'react';

const Tablero = lazy(() => import('./Tablero'));

export function TableroDiferido() {
  return (
    <Suspense fallback={<CircularProgress aria-label="Cargando el tablero" />}>
      <Tablero />
    </Suspense>
  );
}
