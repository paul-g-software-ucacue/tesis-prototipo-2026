// Los ajustes del Vicerrector en la revisión (F11-H01, D-127): una fila por ajuste de la versión
// vigente, del más reciente al más viejo, con qué cambió y su motivo. Sin ajustes no se muestra.
import Table from '@mui/material/Table';
import TableBody from '@mui/material/TableBody';
import TableCell from '@mui/material/TableCell';
import TableContainer from '@mui/material/TableContainer';
import TableHead from '@mui/material/TableHead';
import TableRow from '@mui/material/TableRow';
import Typography from '@mui/material/Typography';
import { AvisoDeError } from '../../errores/AvisoDeError';
import { traducirError } from '../../errores/traducir';
import { useAjustes, type AjusteDelVicerrector } from '../comun/ajustes';

const QUE_SE_AJUSTO: Record<AjusteDelVicerrector['tipo'], string> = {
  PROPUESTA_GUARDADA: 'Propuesta',
  PROPUESTA_QUITADA: 'Propuesta quitada',
  ACTIVIDAD_GUARDADA: 'Actividad',
  ACTIVIDAD_QUITADA: 'Actividad quitada',
  INCONSISTENCIA_JUSTIFICADA: 'Justificación',
};

/** Los valores de un mapa, en una línea: «docente 0109990010, justificación AFINIDAD». */
function valores(mapa: Record<string, string> | undefined) {
  const pares = Object.entries(mapa ?? {});
  return pares.length === 0 ? '—' : pares.map(([clave, valor]) => `${clave} ${valor}`).join(', ');
}

function queCambio(ajuste: AjusteDelVicerrector) {
  const objeto = Object.values(ajuste.objeto).join(' · ');
  return `${QUE_SE_AJUSTO[ajuste.tipo]} ${objeto}: ${valores(ajuste.anterior)} → ${valores(ajuste.nuevo)}`;
}

export function AjustesDeLaRevision({
  periodo,
  fecha,
  nombreDe,
}: {
  periodo: string;
  fecha: (iso: string) => string;
  /** El nombre de una carrera por su código. */
  nombreDe: (codigo: string) => string;
}) {
  const ajustes = useAjustes(periodo, true);
  if (ajustes.error) {
    return <AvisoDeError mensaje={traducirError(ajustes.error)} />;
  }
  const filas = ajustes.data?.ajustes ?? [];
  if (filas.length === 0) {
    return null;
  }
  return (
    <>
      <Typography component="h2" variant="h5" sx={{ mt: 2 }} gutterBottom>
        Ajustes de la revisión
      </Typography>
      <TableContainer>
        <Table size="small">
          <caption>
            {`Los ajustes del Vicerrector en la versión ${String(ajustes.data?.version ?? '')}, del más reciente al más antiguo.`}
          </caption>
          <TableHead>
            <TableRow>
              <TableCell>Cuándo</TableCell>
              <TableCell>Quién</TableCell>
              <TableCell>Carrera o unidad</TableCell>
              <TableCell>Docente</TableCell>
              <TableCell>Qué cambió</TableCell>
              <TableCell>Motivo</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {filas.map((ajuste) => (
              <TableRow key={ajuste.id}>
                <TableCell>{fecha(ajuste.en)}</TableCell>
                <TableCell>{ajuste.por}</TableCell>
                <TableCell>
                  {ajuste.carrera ? nombreDe(ajuste.carrera) : (ajuste.unidad ?? '—')}
                </TableCell>
                <TableCell>{ajuste.docente ?? '—'}</TableCell>
                <TableCell>{queCambio(ajuste)}</TableCell>
                <TableCell>{ajuste.motivo}</TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </TableContainer>
    </>
  );
}
