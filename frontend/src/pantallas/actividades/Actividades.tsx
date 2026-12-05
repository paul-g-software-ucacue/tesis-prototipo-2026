// La pantalla «Actividades no lectivas» (F06-H04, RF-26): por carrera y docente, las actividades del
// parcial con su suma por componente. La ven quienes leen la oferta; quien escribe la oferta asigna y
// quita en su carrera, salvo con el periodo cerrado. El panel completo de totales y la proporción
// 60/40 son de F07-H01.
import Alert from '@mui/material/Alert';
import Box from '@mui/material/Box';
import Button from '@mui/material/Button';
import Stack from '@mui/material/Stack';
import Table from '@mui/material/Table';
import TableBody from '@mui/material/TableBody';
import TableCell from '@mui/material/TableCell';
import TableContainer from '@mui/material/TableContainer';
import TableHead from '@mui/material/TableHead';
import TableRow from '@mui/material/TableRow';
import TextField from '@mui/material/TextField';
import Typography from '@mui/material/Typography';
import { useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { AvisoDeError } from '../../errores/AvisoDeError';
import { traducirError, type MensajeDeError } from '../../errores/traducir';
import { useTitulo } from '../../navegacion/useTitulo';
import { useFlujo } from '../comun/flujo';
import { ESCRITURA_DE_LA_PROPUESTA } from '../../sesion/funcionalidades';
import { tieneAlguno } from '../../sesion/permisos';
import { useSesionActual } from '../../sesion/useSesionActual';
import { useCarreras } from '../carreras/consultas';
import { DialogoConfirmar } from '../carreras/DialogosDeCarrera';
import { horas } from '../carreras/nombres';
import {
  AVISO_DEL_AJUSTE,
  anuncioDelAjuste,
  quitarActividadEnAjuste,
  useModoDeAjuste,
  type AjusteRegistrado,
  type DuenoDeLaActividad,
} from '../comun/ajustes';
import { CLAVE_CARGA_HORARIA, porComponente } from '../comun/cargaHoraria';
import { DialogoDeRetiroEnAjuste } from '../comun/DialogoDeRetiroEnAjuste';
import { SELECCION } from '../comun/formulario';
import { PanelDeCarga } from '../comun/PanelDeCarga';
import { useUnidades } from '../estructura/consultas';
import { usePeriodos } from '../periodos/consultas';
import { usePeriodoElegido } from '../periodos/periodoElegido';
import { NOMBRE_DEL_ESTADO } from '../periodos/estados';
import {
  CLAVE_ACTIVIDADES,
  literal,
  quitarActividad,
  useActividades,
  type ActividadAsignada,
  type ActividadesDelDocente,
} from './consultas';
import { DialogoAsignar } from './DialogoAsignar';

/** Lo que está abierto: asignar en una carrera o una unidad, o quitar una actividad. */
type Abierto =
  | { que: 'asignar'; dueno: DuenoDeLaActividad }
  | {
      que: 'quitar';
      dueno: DuenoDeLaActividad;
      docente: ActividadesDelDocente;
      actividad: ActividadAsignada;
    }
  | null;

/** Las actividades de una carrera o una unidad, por docente. */
interface Grupo {
  clave: string;
  dueno: DuenoDeLaActividad;
  nombre: string;
  docentes: ActividadesDelDocente[];
}

/** El docente del panel: el último que se guardó o se quitó, en un periodo. */
interface DocenteALaVista {
  periodo: string;
  docente: string;
  guardada: boolean;
}

export function Actividades() {
  useTitulo('Actividades no lectivas');
  const sesion = useSesionActual();
  const consultas = useQueryClient();
  const periodos = usePeriodos();
  const carreras = useCarreras();
  const unidades = useUnidades();
  const [abierto, setAbierto] = useState<Abierto>(null);
  const [fallo, setFallo] = useState<MensajeDeError | null>(null);
  const [aLaVista, setALaVista] = useState<DocenteALaVista | null>(null);
  // El de la dirección (el consolidado enlaza aquí); si no, el más reciente en Planificación, y si
  // no hay, el más reciente.
  const [periodo, elegir] = usePeriodoElegido(periodos.data);
  const estado = periodos.data?.find((uno) => uno.codigo === periodo)?.estado;
  const actividades = useActividades(periodo);
  const flujo = useFlujo(periodo);
  const enviadas = new Set(
    (flujo.data?.parciales ?? []).filter((uno) => uno.enviado).map((uno) => uno.carrera),
  );
  const puedeEscribir =
    tieneAlguno(sesion.data?.permisos, ESCRITURA_DE_LA_PROPUESTA) && estado !== 'CERRADO';
  // F11-H01, D-127: en la revisión, el Vicerrector ajusta todas las carreras y las unidades.
  const ajustando = useModoDeAjuste(periodo);
  const [anuncio, setAnuncio] = useState<string | null>(null);

  const recargar = () =>
    Promise.all([
      consultas.invalidateQueries({ queryKey: CLAVE_ACTIVIDADES }),
      consultas.invalidateQueries({ queryKey: CLAVE_CARGA_HORARIA }),
    ]);

  const quitar = async (
    carrera: string,
    docente: ActividadesDelDocente,
    actividad: ActividadAsignada,
  ) => {
    setAnuncio(null);
    setFallo(null);
    setAbierto(null);
    try {
      await quitarActividad(
        {
          periodo: periodo ?? '',
          carrera,
          docente: docente.docente,
          actividad: actividad.actividad,
        },
        actividad.proyecto,
      );
      setALaVista({ periodo: periodo ?? '', docente: docente.docente, guardada: false });
      await recargar();
    } catch (error) {
      setFallo(traducirError(error));
    }
  };

  const nombreDe = (carrera: string) =>
    carreras.data?.find((una) => una.codigo === carrera)?.nombre ?? carrera;
  const nombreDeLaUnidad = (unidad: string) =>
    unidades.data?.find((una) => una.codigo === unidad)?.nombre ?? unidad;

  const deLasCarreras: Grupo[] = (actividades.data?.carreras ?? []).map((carrera) => ({
    clave: `carrera-${carrera.carrera}`,
    dueno: { carrera: carrera.carrera },
    nombre: nombreDe(carrera.carrera),
    docentes: carrera.docentes,
  }));
  const deLasUnidades: Grupo[] = (actividades.data?.unidades ?? []).map((unidad) => ({
    clave: `unidad-${unidad.unidad}`,
    dueno: { unidad: unidad.unidad },
    nombre: nombreDeLaUnidad(unidad.unidad),
    docentes: unidad.docentes,
  }));

  return (
    <>
      <Typography component="h1" variant="h4" gutterBottom>
        Actividades no lectivas
      </Typography>
      {periodos.error && <AvisoDeError mensaje={traducirError(periodos.error)} />}
      {actividades.error && <AvisoDeError mensaje={traducirError(actividades.error)} />}
      {fallo && <AvisoDeError mensaje={fallo} />}
      {ajustando && (
        <Alert severity="info" sx={{ my: 1 }}>
          {AVISO_DEL_AJUSTE}
        </Alert>
      )}
      <Typography role="status" sx={anuncio ? { my: 1 } : { display: 'contents' }}>
        {anuncio ?? ''}
      </Typography>
      {periodos.data && (
        <TextField
          select
          label="Periodo"
          value={periodo ?? ''}
          onChange={(evento) => {
            setFallo(null);
            setAnuncio(null);
            elegir(evento.target.value);
          }}
          slotProps={SELECCION}
          sx={{ my: 1, minWidth: 280 }}
        >
          {periodos.data.length === 0 && <option value="">No hay periodos</option>}
          {periodos.data.map((uno) => (
            <option key={uno.codigo} value={uno.codigo}>
              {`${uno.codigo} · ${uno.nombre} · ${NOMBRE_DEL_ESTADO[uno.estado]}`}
            </option>
          ))}
        </TextField>
      )}
      {aLaVista && aLaVista.periodo === periodo && (
        <Box sx={{ my: 1 }}>
          <PanelDeCarga
            periodo={aLaVista.periodo}
            docente={aLaVista.docente}
            guardada={aLaVista.guardada}
          />
        </Box>
      )}
      {actividades.data && !actividades.data.creado && (
        <Alert severity="info" sx={{ my: 1 }}>
          El periodo todavía no tiene distributivo. Pide al Vicerrector académico que lo cree.
        </Alert>
      )}
      {actividades.data?.creado &&
        deLasCarreras.map((grupo) => (
          <ActividadesDelGrupo
            key={grupo.clave}
            grupo={grupo}
            nivel="h2"
            // Un parcial enviado ya no admite actividades (F12-H02, FR-005), salvo en el ajuste.
            puedeEscribir={
              ajustando ||
              (puedeEscribir && 'carrera' in grupo.dueno && !enviadas.has(grupo.dueno.carrera))
            }
            alAbrir={setAbierto}
          />
        ))}
      {actividades.data?.creado && deLasUnidades.length > 0 && (
        <Box component="section" aria-labelledby="titulo-planificacion-unidades" sx={{ mt: 4 }}>
          <Typography id="titulo-planificacion-unidades" component="h2" variant="h5">
            Planificación de las unidades
          </Typography>
          {!ajustando && (
            <Typography color="text.secondary">
              Solo lectura: cada unidad confirma sus horas en su planificación.
            </Typography>
          )}
          {deLasUnidades.map((grupo) => (
            <ActividadesDelGrupo
              key={grupo.clave}
              grupo={grupo}
              nivel="h3"
              puedeEscribir={ajustando}
              alAbrir={setAbierto}
            />
          ))}
        </Box>
      )}
      {abierto?.que === 'asignar' && periodo && (
        <DialogoAsignar
          periodo={periodo}
          dueno={abierto.dueno}
          ajustando={ajustando}
          alCerrar={() => setAbierto(null)}
          alGuardar={async (docente, ajuste) => {
            setFallo(null);
            setAnuncio(ajuste ? anuncioDelAjuste(ajuste) : null);
            setALaVista({ periodo, docente, guardada: true });
            await recargar();
            setAbierto(null);
          }}
        />
      )}
      {abierto?.que === 'quitar' && ajustando && periodo && (
        <DialogoDeRetiroEnAjuste
          id="titulo-quitar-actividad-en-ajuste"
          titulo={`Quitar ${abierto.actividad.actividad} de ${abierto.docente.nombreDocente}`}
          texto="La actividad deja de contar en las horas del docente. El ajuste queda en el consolidado y en la bitácora, con su motivo."
          alCerrar={() => setAbierto(null)}
          alEnviar={(motivo) =>
            quitarActividadEnAjuste(
              periodo,
              abierto.dueno,
              abierto.docente.docente,
              abierto.actividad.actividad,
              {
                motivo,
                ...(abierto.actividad.proyecto && { proyecto: abierto.actividad.proyecto }),
              },
            )
          }
          alGuardar={async (ajuste: AjusteRegistrado) => {
            setFallo(null);
            setAnuncio(anuncioDelAjuste(ajuste));
            setALaVista({ periodo, docente: abierto.docente.docente, guardada: false });
            await recargar();
            setAbierto(null);
          }}
        />
      )}
      {abierto?.que === 'quitar' && !ajustando && 'carrera' in abierto.dueno && (
        <DialogoConfirmar
          titulo={`Quitar ${abierto.actividad.actividad} de ${abierto.docente.nombreDocente}`}
          texto="La actividad deja de contar en las horas del docente, y el cambio queda registrado."
          accion="Quitar"
          alCerrar={() => setAbierto(null)}
          alConfirmar={() =>
            'carrera' in abierto.dueno &&
            void quitar(abierto.dueno.carrera, abierto.docente, abierto.actividad)
          }
        />
      )}
    </>
  );
}

/**
 * Una carrera o una unidad: una fila por docente, con sus actividades aquí y sus totales en todas
 * las carreras.
 */
function ActividadesDelGrupo({
  grupo,
  nivel,
  puedeEscribir,
  alAbrir,
}: {
  grupo: Grupo;
  nivel: 'h2' | 'h3';
  puedeEscribir: boolean;
  alAbrir: (abierto: Abierto) => void;
}) {
  const { dueno, nombre } = grupo;
  const idDelTitulo = `titulo-actividades-${grupo.clave}`;
  return (
    <Box component="section" aria-labelledby={idDelTitulo} sx={{ mt: 3 }}>
      <Typography id={idDelTitulo} component={nivel} variant={nivel === 'h2' ? 'h5' : 'h6'}>
        {nombre}
      </Typography>
      {puedeEscribir && (
        <Button
          variant="outlined"
          sx={{ my: 1 }}
          aria-label={'unidad' in dueno ? `Asignar actividad en ${nombre}` : undefined}
          onClick={() => alAbrir({ que: 'asignar', dueno })}
        >
          Asignar actividad
        </Button>
      )}
      {grupo.docentes.length === 0 ? (
        <Typography sx={{ mt: 1 }}>Todavía no hay actividades en este parcial.</Typography>
      ) : (
        <TableContainer>
          <Table aria-label={`Actividades de ${nombre}`} size="small">
            <TableHead>
              <TableRow>
                <TableCell>Docente</TableCell>
                <TableCell>Actividades</TableCell>
                <TableCell>Totales en todas las carreras</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {grupo.docentes.map((docente) => (
                <TableRow key={docente.docente}>
                  <TableCell>{docente.nombreDocente}</TableCell>
                  <TableCell>
                    <Stack spacing={1}>
                      {docente.actividades.map((actividad) => (
                        <Box key={`${actividad.actividad}-${actividad.proyecto ?? ''}`}>
                          <Typography variant="body2">
                            {`${literal(actividad.actividad)} ${actividad.nombre} · ${horas(actividad.horas)} h`}
                          </Typography>
                          {actividad.nombreProyecto && (
                            <Typography variant="body2" color="text.secondary">
                              {`Proyecto: ${actividad.nombreProyecto}`}
                            </Typography>
                          )}
                          {puedeEscribir && (
                            <Button
                              size="small"
                              aria-label={`Quitar ${actividad.actividad} de ${docente.nombreDocente}`}
                              onClick={() => alAbrir({ que: 'quitar', dueno, docente, actividad })}
                            >
                              Quitar
                            </Button>
                          )}
                        </Box>
                      ))}
                    </Stack>
                  </TableCell>
                  <TableCell>
                    {porComponente(docente.totales)
                      .filter(([, valor]) => valor > 0)
                      .map(([componente, valor]) => (
                        <Typography key={componente} variant="body2">
                          {`${componente}: ${horas(valor)} h`}
                        </Typography>
                      ))}
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </TableContainer>
      )}
    </Box>
  );
}
