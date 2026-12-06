// Una tarjeta con un gráfico que se puede leer como tabla (FR-009): «Ver como tabla» alterna.
import Button from '@mui/material/Button';
import { useState, type ReactNode } from 'react';
import { TablaDelGrafico } from './TablaDelGrafico';
import { Tarjeta } from './Tarjeta';

export function TarjetaConTabla({
  titulo,
  subtitulo,
  columnas,
  filas,
  children,
}: {
  titulo: string;
  subtitulo?: string;
  columnas: readonly string[];
  filas: readonly (readonly string[])[];
  /** El gráfico. */
  children: ReactNode;
}) {
  const [comoTabla, setComoTabla] = useState(false);
  return (
    <Tarjeta
      titulo={titulo}
      subtitulo={subtitulo}
      accion={
        <Button
          size="small"
          variant="text"
          aria-pressed={comoTabla}
          onClick={() => {
            setComoTabla((antes) => !antes);
          }}
          sx={{ flexShrink: 0 }}
        >
          {comoTabla ? 'Ver como gráfico' : 'Ver como tabla'}
        </Button>
      }
    >
      {comoTabla ? <TablaDelGrafico titulo={titulo} columnas={columnas} filas={filas} /> : children}
    </Tarjeta>
  );
}
