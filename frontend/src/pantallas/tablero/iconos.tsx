// Los íconos del tablero, de Material Icons (Apache 2.0), sin sumar el paquete entero. Son
// decorativos: el texto de al lado dice lo mismo.
import SvgIcon, { type SvgIconProps } from '@mui/material/SvgIcon';

function icono(trazo: string) {
  return function Icono(propiedades: SvgIconProps) {
    return (
      <SvgIcon aria-hidden {...propiedades}>
        <path d={trazo} />
      </SvgIcon>
    );
  };
}

export const IconoEtapa = icono('M14.4 6 14 4H5v17h2v-7h5.6l.4 2h7V6z');
export const IconoAvance = icono(
  'm16 6 2.29 2.29-4.88 4.88-4-4L2 16.59 3.41 18l6-6 4 4 6.3-6.29L22 12V6z',
);
export const IconoFirma = icono(
  'M3 17.25V21h3.75L17.81 9.94l-3.75-3.75zM20.71 7.04a1 1 0 0 0 0-1.41l-2.34-2.34a1 1 0 0 0-1.41 0l-1.83 1.83 3.75 3.75z',
);
export const IconoTiempo = icono(
  'M11.99 2C6.47 2 2 6.48 2 12s4.47 10 9.99 10C17.52 22 22 17.52 22 12S17.52 2 11.99 2M12 20c-4.42 0-8-3.58-8-8s3.58-8 8-8 8 3.58 8 8-3.58 8-8 8m.5-13H11v6l5.25 3.15.75-1.23-4.5-2.67z',
);
export const IconoHecho = icono('M9 16.17 4.83 12l-1.42 1.41L9 19 21 7l-1.41-1.41z');
export const IconoParcial = icono(
  'M14 2H6c-1.1 0-2 .9-2 2v16c0 1.1.89 2 1.99 2H18c1.1 0 2-.9 2-2V8zm2 16H8v-2h8zm0-4H8v-2h8zm-3-5V3.5L18.5 9z',
);
export const IconoInconsistencia = icono('M1 21h22L12 2zm12-3h-2v-2h2zm0-4h-2v-4h2z');
export const IconoDevolucion = icono(
  'M12.5 8c-2.65 0-5.05.99-6.9 2.6L2 7v9h9l-3.62-3.62c1.39-1.16 3.16-1.88 5.12-1.88 3.54 0 6.55 2.31 7.6 5.5l2.37-.78C21.08 11.03 17.15 8 12.5 8',
);
export const IconoDocente = icono(
  'M12 12c2.21 0 4-1.79 4-4s-1.79-4-4-4-4 1.79-4 4 1.79 4 4 4m0 2c-2.67 0-8 1.34-8 4v2h16v-2c0-2.66-5.33-4-8-4',
);
export const IconoBaja = icono(
  'm16 18 2.29-2.29-4.88-4.88-4 4L2 7.41 3.41 6l6 6 4-4 6.3 6.29L22 12v6z',
);
