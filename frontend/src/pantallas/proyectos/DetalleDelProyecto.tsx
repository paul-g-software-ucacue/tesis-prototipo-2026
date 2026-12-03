// El detalle de un proyecto en «Proyectos» (F08-H01, FR-008): su resolución del OCS, sus carreras y
// sus participantes con su rol y sus horas, con la suma frente a las horas aprobadas. Es lo que el
// Gestor de investigación o de vinculación necesita para saber qué horas confirmar.
import Table from '@mui/material/Table';
import TableBody from '@mui/material/TableBody';
import TableCell from '@mui/material/TableCell';
import TableHead from '@mui/material/TableHead';
import TableRow from '@mui/material/TableRow';
import Typography from '@mui/material/Typography';
import type { Proyecto } from './consultas';
import { NOMBRE_DEL_ROL, horas } from './nombres';

export function DetalleDelProyecto({ proyecto }: { proyecto: Proyecto }) {
  // Las horas tienen hasta dos decimales (D-77): se redondea para no mostrar restos de coma flotante.
  const suma =
    Math.round(proyecto.participantes.reduce((total, uno) => total + uno.horas, 0) * 100) / 100;
  const carreras = proyecto.carreras.map(
    (codigo) =>
      proyecto.nombresDeCarreras?.find((carrera) => carrera.codigo === codigo)?.nombre ?? codigo,
  );
  return (
    <>
      <Typography variant="body2">
        {`Resolución del OCS ${proyecto.resolucionOcs} del ${proyecto.fechaResolucion}.`}
      </Typography>
      <Typography variant="body2" sx={{ mb: 1 }}>
        {`Carreras: ${carreras.join(', ')}.`}
      </Typography>
      <Table aria-label={`Participantes de ${proyecto.codigo}`} size="small">
        <TableHead>
          <TableRow>
            <TableCell>Identificación</TableCell>
            <TableCell>Nombre</TableCell>
            <TableCell>Rol</TableCell>
            <TableCell>Horas semanales</TableCell>
          </TableRow>
        </TableHead>
        <TableBody>
          {proyecto.participantes.map((participante) => (
            <TableRow key={participante.docente}>
              <TableCell>{participante.docente}</TableCell>
              <TableCell>{participante.nombre ?? '—'}</TableCell>
              <TableCell>{NOMBRE_DEL_ROL[participante.rol]}</TableCell>
              <TableCell>{horas(participante.horas)}</TableCell>
            </TableRow>
          ))}
        </TableBody>
      </Table>
      <Typography variant="body2" sx={{ mt: 1 }}>
        {`Suman ${horas(suma)} h de las ${horas(proyecto.horasAprobadas)} h aprobadas.`}
      </Typography>
    </>
  );
}
