// «Mi distributivo» (F21-H01, RF-51, D-122, contracts/spa.md): el distributivo publicado del
// docente de la sesión, con el estado de la versión y sus descargas. Muestra el reporte individual
// con las mismas piezas de «Reportes», porque es el mismo reporte (FR-003). Desde F21-H02 (D-123),
// el acuse de recibo de la versión, entre su cabecera y el reporte.
import Alert from '@mui/material/Alert';
import Stack from '@mui/material/Stack';
import Typography from '@mui/material/Typography';
import { useState } from 'react';
import { useSearchParams } from 'react-router';
import { AvisoDeError } from '../../errores/AvisoDeError';
import { FalloDeApi, traducirError } from '../../errores/traducir';
import { useTitulo } from '../../navegacion/useTitulo';
import { Eleccion } from '../comun/Campos';
import { DeLaPublicacion, Reporte } from '../reportes/Reportes';
import { AcuseDeRecibo } from './AcuseDeRecibo';
import { useMiDistributivo, useMisPublicaciones } from './consultas';

function DelPeriodo({ periodo }: { periodo: string }) {
  const mio = useMiDistributivo(periodo);
  if (mio.error) {
    // El 404 no es un error para el docente: no tiene carga en ese distributivo (FR-007).
    if (mio.error instanceof FalloDeApi && mio.error.estado === 404) {
      return (
        <Alert severity="info" role="status" sx={{ my: 2 }}>
          {`No tienes carga en el distributivo publicado de ${periodo}.`}
        </Alert>
      );
    }
    return <AvisoDeError mensaje={traducirError(mio.error)} gravedad="warning" />;
  }
  if (!mio.data) {
    return (
      <Typography role="status" aria-live="polite">
        Cargando…
      </Typography>
    );
  }
  return (
    <>
      <DeLaPublicacion publicacion={mio.data.publicacion} />
      <AcuseDeRecibo periodo={periodo} />
      <Reporte reporte={mio.data} descargas={{ tipo: 'mio', periodo }} />
    </>
  );
}

export function MiDistributivo() {
  useTitulo('Mi distributivo');
  const publicaciones = useMisPublicaciones();
  // La notificación llega con ?periodo= (la campana lo agrega): si es uno publicado, se propone.
  const [parametros] = useSearchParams();
  const delEnlace = publicaciones.data?.find(
    (una) => una.periodo === parametros.get('periodo'),
  )?.periodo;
  const [periodo, setPeriodo] = useState<string | null>(null);
  const elegido = periodo ?? delEnlace ?? publicaciones.data?.[0]?.periodo ?? null;

  return (
    <>
      <Typography component="h1" variant="h4" gutterBottom>
        Mi distributivo
      </Typography>
      <Typography variant="body1" sx={{ mb: 2 }}>
        Tu carga en el distributivo publicado: asignaturas, paralelos, actividades y horas por
        componente.
      </Typography>
      {publicaciones.error && <AvisoDeError mensaje={traducirError(publicaciones.error)} />}
      {!publicaciones.data && !publicaciones.error && (
        <Typography role="status" aria-live="polite">
          Cargando…
        </Typography>
      )}
      {publicaciones.data?.length === 0 && (
        <Alert severity="info" role="status" sx={{ my: 2 }}>
          Todavía no hay un distributivo publicado.
        </Alert>
      )}
      {publicaciones.data && publicaciones.data.length > 0 && elegido !== null && (
        <Stack spacing={1}>
          <Eleccion
            etiqueta="Periodo"
            campo="periodo"
            valor={elegido}
            opciones={publicaciones.data.map((una) => [una.periodo, una.periodo] as const)}
            aviso={null}
            alCambiar={(valor) => setPeriodo(valor === '' ? null : valor)}
          />
          <DelPeriodo key={elegido} periodo={elegido} />
        </Stack>
      )}
    </>
  );
}
