// El detalle de un proyecto en «Proyectos» (F08-H01, FR-008): su resolución del OCS, sus carreras y
// sus participantes con su rol y sus horas, con la suma frente a las horas aprobadas. Es lo que el
// Gestor de investigación o de vinculación necesita para saber qué horas confirmar.
// Desde F08-H02 (D-125), con la planificación de la unidad: por participante, las horas aprobadas,
// las confirmadas por la unidad, las de las carreras con su carrera y lo que queda. Con la etapa
// abierta, quien confirma ve las acciones; fuera de ella, el motivo.
import Button from '@mui/material/Button';
import Stack from '@mui/material/Stack';
import Table from '@mui/material/Table';
import TableBody from '@mui/material/TableBody';
import TableCell from '@mui/material/TableCell';
import TableHead from '@mui/material/TableHead';
import TableRow from '@mui/material/TableRow';
import Typography from '@mui/material/Typography';
import type { ConfirmacionDeHoras, PlanificacionDeUnidad, Proyecto } from './consultas';
import { NOMBRE_DEL_ROL, horas } from './nombres';

type Participante = Proyecto['participantes'][number];

/** Lo que el Gestor puede hacer con un participante. */
export interface AccionesDeConfirmacion {
  confirmar: (participante: Participante, quedan: number) => void;
  corregir: (participante: Participante, confirmacion: ConfirmacionDeHoras, quedan: number) => void;
  quitar: (participante: Participante, confirmacion: ConfirmacionDeHoras) => void;
}

// Las horas tienen hasta dos decimales (D-77): se redondea para no mostrar restos de coma flotante.
function redondear(valor: number) {
  return Math.round(valor * 100) / 100;
}

export function DetalleDelProyecto({
  proyecto,
  planificacion,
  acciones,
}: {
  proyecto: Proyecto;
  /** La planificación de la unidad del proyecto; sin ella, solo los participantes. */
  planificacion?: PlanificacionDeUnidad;
  /** Solo para quien confirma las horas de la unidad. */
  acciones?: AccionesDeConfirmacion;
}) {
  const suma = redondear(proyecto.participantes.reduce((total, uno) => total + uno.horas, 0));
  const carreras = proyecto.carreras.map(
    (codigo) =>
      proyecto.nombresDeCarreras?.find((carrera) => carrera.codigo === codigo)?.nombre ?? codigo,
  );
  const conPlanificacion = planificacion?.creado === true;
  const abierta = conPlanificacion && planificacion.etapaAbierta;
  const conAcciones = abierta && acciones !== undefined;

  const confirmadas = (docente: string) =>
    (planificacion?.confirmaciones ?? []).filter(
      (una) => una.docente === docente && una.proyecto === proyecto.codigo,
    );
  const deLasCarreras = (docente: string) =>
    (planificacion?.deLasCarreras ?? []).filter(
      (una) => una.docente === docente && una.proyecto === proyecto.codigo,
    );

  return (
    <>
      <Typography variant="body2">
        {`Resolución del OCS ${proyecto.resolucionOcs} del ${proyecto.fechaResolucion}.`}
      </Typography>
      <Typography variant="body2" sx={{ mb: 1 }}>
        {`Carreras: ${carreras.join(', ')}.`}
      </Typography>
      {acciones && planificacion && !planificacion.creado && (
        <Typography variant="body2" role="status" sx={{ mb: 1 }}>
          El periodo todavía no tiene distributivo: las horas se confirman cuando exista.
        </Typography>
      )}
      {acciones && conPlanificacion && !abierta && (
        <Typography variant="body2" role="status" sx={{ mb: 1 }}>
          Las horas se confirman solo en la planificación de investigación y vinculación; el
          distributivo está en otra etapa.
        </Typography>
      )}
      <Table aria-label={`Participantes de ${proyecto.codigo}`} size="small">
        <TableHead>
          <TableRow>
            <TableCell>Identificación</TableCell>
            <TableCell>Nombre</TableCell>
            <TableCell>Rol</TableCell>
            <TableCell>{conPlanificacion ? 'Aprobadas' : 'Horas semanales'}</TableCell>
            {conPlanificacion && <TableCell>Confirmadas</TableCell>}
            {conPlanificacion && <TableCell>De las carreras</TableCell>}
            {conPlanificacion && <TableCell>Quedan</TableCell>}
            {conAcciones && <TableCell>Acciones</TableCell>}
          </TableRow>
        </TableHead>
        <TableBody>
          {proyecto.participantes.map((participante) => {
            const suyas = confirmadas(participante.docente);
            const carrerasDelDocente = deLasCarreras(participante.docente);
            const confirmado = redondear(suyas.reduce((total, una) => total + una.horas, 0));
            const enCarreras = redondear(
              carrerasDelDocente.reduce((total, una) => total + una.horas, 0),
            );
            const quedan = redondear(participante.horas - confirmado - enCarreras);
            const nombre = participante.nombre ?? participante.docente;
            return (
              <TableRow key={participante.docente}>
                <TableCell>{participante.docente}</TableCell>
                <TableCell>{participante.nombre ?? '—'}</TableCell>
                <TableCell>{NOMBRE_DEL_ROL[participante.rol]}</TableCell>
                <TableCell>{horas(participante.horas)}</TableCell>
                {conPlanificacion && (
                  <TableCell>
                    {suyas.length === 0
                      ? '—'
                      : suyas
                          .map((una) => `${horas(una.horas)} h · ${una.nombreActividad}`)
                          .join('; ')}
                  </TableCell>
                )}
                {conPlanificacion && (
                  <TableCell>
                    {carrerasDelDocente.length === 0
                      ? '—'
                      : carrerasDelDocente
                          .map((una) => `${una.carrera}: ${horas(una.horas)} h`)
                          .join('; ')}
                  </TableCell>
                )}
                {conPlanificacion && <TableCell>{`${horas(quedan)} h`}</TableCell>}
                {conAcciones && (
                  <TableCell>
                    <Stack direction="row" spacing={1} useFlexGap sx={{ flexWrap: 'wrap' }}>
                      {quedan > 0 && (
                        <Button
                          size="small"
                          aria-label={`Confirmar horas de ${nombre}`}
                          onClick={() => acciones.confirmar(participante, quedan)}
                        >
                          Confirmar horas
                        </Button>
                      )}
                      {suyas.map((una) => (
                        <Stack key={una.actividad} direction="row" spacing={1}>
                          <Button
                            size="small"
                            aria-label={`Corregir las horas de ${nombre} en ${una.actividad}`}
                            onClick={() => acciones.corregir(participante, una, quedan)}
                          >
                            Corregir
                          </Button>
                          <Button
                            size="small"
                            color="error"
                            aria-label={`Quitar las horas de ${nombre} en ${una.actividad}`}
                            onClick={() => acciones.quitar(participante, una)}
                          >
                            Quitar
                          </Button>
                        </Stack>
                      ))}
                    </Stack>
                  </TableCell>
                )}
              </TableRow>
            );
          })}
        </TableBody>
      </Table>
      <Typography variant="body2" sx={{ mt: 1 }}>
        {`Suman ${horas(suma)} h de las ${horas(proyecto.horasAprobadas)} h aprobadas.`}
      </Typography>
    </>
  );
}
