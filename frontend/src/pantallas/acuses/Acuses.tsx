// «Acuses» (F21-H02, RF-51, D-123, contracts/spa.md): el seguimiento de los acuses de recibo de la
// versión publicada vigente, para el Vicerrector, Talento Humano y el Administrador
// (ACUSES:LECTURA). El filtro es de la pantalla: cambia la lista, nunca el resumen (FR-015).
import Alert from '@mui/material/Alert';
import Stack from '@mui/material/Stack';
import Table from '@mui/material/Table';
import TableBody from '@mui/material/TableBody';
import TableCell from '@mui/material/TableCell';
import TableContainer from '@mui/material/TableContainer';
import TableHead from '@mui/material/TableHead';
import TableRow from '@mui/material/TableRow';
import ToggleButton from '@mui/material/ToggleButton';
import ToggleButtonGroup from '@mui/material/ToggleButtonGroup';
import Typography from '@mui/material/Typography';
import { useState } from 'react';
import type { components } from '../../api/generado/reporting';
import { AvisoDeError } from '../../errores/AvisoDeError';
import { traducirError } from '../../errores/traducir';
import { useTitulo } from '../../navegacion/useTitulo';
import { Eleccion } from '../comun/Campos';
import { DeLaPublicacion } from '../reportes/Reportes';
import { usePublicacionesDeAcuses, useSeguimientoDeAcuses } from './consultas';

type Docente = components['schemas']['AcuseDeUnDocente'];
type Filtro = 'todos' | 'pendientes' | 'acusados';

// La fecha y la hora en la zona de la institución, como «Reportes».
const MOMENTO = new Intl.DateTimeFormat('es-EC', {
  dateStyle: 'short',
  timeStyle: 'short',
  hourCycle: 'h23',
  timeZone: 'America/Guayaquil',
});

const FILTROS: readonly { valor: Filtro; texto: string }[] = [
  { valor: 'todos', texto: 'Todos' },
  { valor: 'pendientes', texto: 'Pendientes' },
  { valor: 'acusados', texto: 'Acusados' },
];

function fecha(momento: string): string {
  return MOMENTO.format(new Date(momento));
}

function Estado({ docente }: { docente: Docente }) {
  if (docente.acuse) {
    return <>Acusó</>;
  }
  if (docente.anterior) {
    return <>{`Pendiente · acusó la versión ${String(docente.anterior.version)}`}</>;
  }
  return <>Pendiente</>;
}

function DelPeriodo({ periodo }: { periodo: string }) {
  const seguimiento = useSeguimientoDeAcuses(periodo);
  const [filtro, setFiltro] = useState<Filtro>('todos');
  if (seguimiento.error) {
    return <AvisoDeError mensaje={traducirError(seguimiento.error)} gravedad="warning" />;
  }
  if (!seguimiento.data) {
    return (
      <Typography role="status" aria-live="polite">
        Cargando…
      </Typography>
    );
  }
  const { publicacion, resumen, docentes } = seguimiento.data;
  const visibles = docentes.filter(
    (uno) =>
      filtro === 'todos' ||
      (filtro === 'acusados' && uno.acuse !== undefined) ||
      (filtro === 'pendientes' && uno.acuse === undefined),
  );
  return (
    <>
      <DeLaPublicacion publicacion={publicacion} />
      <Typography variant="body1" sx={{ my: 1 }}>
        {`${String(resumen.acusados)} de ${String(resumen.total)} docentes acusaron recibo; faltan ${String(resumen.pendientes)}.`}
      </Typography>
      <ToggleButtonGroup
        exclusive
        size="small"
        value={filtro}
        aria-label="Mostrar"
        onChange={(_, valor: Filtro | null) => {
          if (valor) setFiltro(valor);
        }}
      >
        {FILTROS.map(({ valor, texto }) => (
          <ToggleButton key={valor} value={valor}>
            {texto}
          </ToggleButton>
        ))}
      </ToggleButtonGroup>
      <TableContainer sx={{ my: 2 }}>
        <Table size="small">
          <caption style={{ captionSide: 'top', textAlign: 'left' }}>
            <Typography component="span" variant="h6">
              {`Acuses de la versión ${String(publicacion.version)}`}
            </Typography>
          </caption>
          <TableHead>
            <TableRow>
              <TableCell scope="col">Identificación</TableCell>
              <TableCell scope="col">Docente</TableCell>
              <TableCell scope="col">Estado</TableCell>
              <TableCell scope="col">Fecha</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {visibles.length === 0 && (
              <TableRow>
                <TableCell colSpan={4}>Ningún docente en esta vista.</TableCell>
              </TableRow>
            )}
            {visibles.map((uno) => {
              const delAcuse = uno.acuse ?? uno.anterior;
              return (
                <TableRow key={uno.identificacion}>
                  <TableCell>{uno.identificacion}</TableCell>
                  <TableCell>{uno.nombre}</TableCell>
                  <TableCell>
                    <Estado docente={uno} />
                  </TableCell>
                  <TableCell>{delAcuse ? fecha(delAcuse.registradoEn) : '—'}</TableCell>
                </TableRow>
              );
            })}
          </TableBody>
        </Table>
      </TableContainer>
    </>
  );
}

export function Acuses() {
  useTitulo('Acuses');
  const publicaciones = usePublicacionesDeAcuses();
  const [periodo, setPeriodo] = useState<string | null>(null);
  const elegido = periodo ?? publicaciones.data?.[0]?.periodo ?? null;

  return (
    <>
      <Typography component="h1" variant="h4" gutterBottom>
        Acuses
      </Typography>
      <Typography variant="body1" sx={{ mb: 2 }}>
        Qué docentes con carga en el distributivo publicado acusaron recibo, cuándo, y cuáles
        faltan.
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
