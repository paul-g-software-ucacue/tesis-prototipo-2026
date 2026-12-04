// La pantalla «Proyectos» (F03-H05, RF-18, RN-25): los proyectos aprobados por el OCS y, en el
// periodo elegido, si cada uno es asignable o por qué no (su estado o su vigencia). La ven quienes
// leen los docentes; con «Docentes», «Catálogos y datos maestros» o «Distributivo del periodo» de
// escritura se registran y se corrigen (D-70). Ninguno se borra: cambia de estado.
// Desde F08-H01 la ve también el Gestor de investigación o de vinculación, en solo lectura y con
// solo los proyectos de su unidad, que filtra el servidor (D-124). Cada fila despliega su detalle,
// con los participantes y sus horas, y la lista se filtra por asignables o no asignables.
// Desde F08-H02 (D-125), el Gestor confirma, corrige y quita en el detalle las horas de los
// participantes, en la planificación de su unidad, mientras el distributivo está en ella.
import Alert from '@mui/material/Alert';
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
import { Fragment, useState } from 'react';
import { AvisoDeError } from '../../errores/AvisoDeError';
import { traducirError } from '../../errores/traducir';
import { useTitulo } from '../../navegacion/useTitulo';
import { EstadoDelFlujoDelPeriodo } from '../comun/EstadoDelFlujo';
import { CONFIRMACION_DE_HORAS, ESCRITURA_DE_LOS_DOCENTES } from '../../sesion/funcionalidades';
import { tieneAlguno } from '../../sesion/permisos';
import { useSesionActual } from '../../sesion/useSesionActual';
import { SELECCION } from '../comun/formulario';
import { useDocentes, useReferenciasDeDocentes } from '../docentes/consultas';
import {
  CLAVE_PLANIFICACIONES,
  CLAVE_PROYECTOS,
  quitarHoras,
  usePlanificacionDeUnidad,
  useProyectos,
  type PeriodoDeReferencia,
  type Proyecto,
} from './consultas';
import { DetalleDelProyecto, type AccionesDeConfirmacion } from './DetalleDelProyecto';
import { DialogoDeConfirmacion, type Corregida } from './DialogoDeConfirmacion';
import { DialogoProyecto } from './DialogoProyecto';
import {
  NOMBRE_DEL_ESTADO_DEL_PROYECTO,
  NOMBRE_DEL_TIPO_DE_PROYECTO,
  POR_QUE_NO_ES_ASIGNABLE,
  horas,
  proyectos,
} from './nombres';

/** Lo que está abierto: el diálogo de registrar o el de un proyecto. */
type Abierto = { que: 'registrar' } | { que: 'corregir'; proyecto: Proyecto } | null;

/** La confirmación que se está escribiendo (F08-H02). */
interface EnConfirmacion {
  proyecto: Proyecto;
  docente: string;
  nombre: string;
  quedan: number;
  corregida?: Corregida;
}

/** El detalle con la planificación de la unidad del proyecto, para quien confirma (D-125). */
function DetalleConPlanificacion({
  proyecto,
  periodo,
  acciones,
}: {
  proyecto: Proyecto;
  periodo: string;
  acciones: AccionesDeConfirmacion;
}) {
  const planificacion = usePlanificacionDeUnidad(periodo, proyecto.unidad);
  return (
    <>
      {planificacion.error && <AvisoDeError mensaje={traducirError(planificacion.error)} />}
      <DetalleDelProyecto
        proyecto={proyecto}
        planificacion={planificacion.data}
        acciones={acciones}
      />
    </>
  );
}

/** Qué proyectos se muestran según su condición en el periodo (FR-010). */
type Filtro = 'TODOS' | 'ASIGNABLES' | 'NO_ASIGNABLES';

function pasa(proyecto: Proyecto, filtro: Filtro) {
  if (filtro === 'ASIGNABLES') {
    return proyecto.asignable === true;
  }
  if (filtro === 'NO_ASIGNABLES') {
    return proyecto.asignable === false;
  }
  return true;
}

function proyectoUnidad(en: EnConfirmacion) {
  return en.proyecto.unidad ?? '';
}

/** El periodo que empieza más tarde: el que se elige al abrir la pantalla. */
function masReciente(periodos: readonly PeriodoDeReferencia[]) {
  return [...periodos].sort((uno, otro) => otro.inicio.localeCompare(uno.inicio))[0]?.codigo ?? '';
}

/** «Asignable» o por qué no, en el periodo elegido. */
function asignabilidad(proyecto: Proyecto) {
  if (proyecto.asignable === undefined) {
    return '—';
  }
  if (proyecto.asignable) {
    return 'Asignable';
  }
  const motivos = (proyecto.motivos ?? []).map((motivo) => POR_QUE_NO_ES_ASIGNABLE[motivo]);
  return `No asignable: ${motivos.join(' y ')}`;
}

export function Proyectos() {
  useTitulo('Proyectos');
  const sesion = useSesionActual();
  const escritura = tieneAlguno(sesion.data?.permisos, ESCRITURA_DE_LOS_DOCENTES);
  const confirma = tieneAlguno(sesion.data?.permisos, CONFIRMACION_DE_HORAS);
  const [enConfirmacion, setEnConfirmacion] = useState<EnConfirmacion | null>(null);
  const [anuncio, setAnuncio] = useState('');
  const [falloAlQuitar, setFalloAlQuitar] = useState<unknown>(null);
  const consultas = useQueryClient();
  const referencias = useReferenciasDeDocentes();
  // La lista de docentes solo la usa el diálogo de registrar y corregir (F08-H01).
  const docentes = useDocentes({ texto: '', carrera: '', estado: '' }, escritura);
  const [elegido, setElegido] = useState<string | null>(null);
  const periodo = elegido ?? masReciente(referencias.data?.periodos ?? []);
  const lista = useProyectos(periodo);
  const [abierto, setAbierto] = useState<Abierto>(null);
  const [filtro, setFiltro] = useState<Filtro>('TODOS');
  const [desplegados, setDesplegados] = useState<ReadonlySet<string>>(new Set());
  const sinPeriodos = referencias.data?.periodos.length === 0;
  const filtroActivo = periodo ? filtro : 'TODOS';
  const visibles = (lista.data ?? []).filter((proyecto) => pasa(proyecto, filtroActivo));
  const columnas = escritura ? 10 : 9;

  const alternar = (codigo: string) =>
    setDesplegados((actuales) => {
      const nuevos = new Set(actuales);
      if (nuevos.has(codigo)) {
        nuevos.delete(codigo);
      } else {
        nuevos.add(codigo);
      }
      return nuevos;
    });

  const terminar = async () => {
    await consultas.invalidateQueries({ queryKey: CLAVE_PROYECTOS });
    setAbierto(null);
  };

  const acciones = (proyecto: Proyecto): AccionesDeConfirmacion => ({
    confirmar: (participante, quedan) =>
      setEnConfirmacion({
        proyecto,
        docente: participante.docente,
        nombre: participante.nombre ?? participante.docente,
        quedan,
      }),
    corregir: (participante, confirmacion, quedan) =>
      setEnConfirmacion({
        proyecto,
        docente: participante.docente,
        nombre: participante.nombre ?? participante.docente,
        quedan,
        corregida: {
          actividad: confirmacion.actividad,
          nombreActividad: confirmacion.nombreActividad,
          horas: confirmacion.horas,
        },
      }),
    quitar: (participante, confirmacion) => {
      setAnuncio('');
      setFalloAlQuitar(null);
      void (async () => {
        try {
          await quitarHoras(
            {
              periodo,
              unidad: proyecto.unidad ?? '',
              docente: participante.docente,
              actividad: confirmacion.actividad,
            },
            proyecto.codigo,
          );
          await consultas.invalidateQueries({ queryKey: CLAVE_PLANIFICACIONES });
          setAnuncio(`Horas quitadas a ${participante.nombre ?? participante.docente}.`);
        } catch (fallo) {
          setFalloAlQuitar(fallo);
        }
      })();
    },
  });

  const confirmadas = async () => {
    const nombre = enConfirmacion?.nombre ?? '';
    await consultas.invalidateQueries({ queryKey: CLAVE_PLANIFICACIONES });
    setEnConfirmacion(null);
    setAnuncio(`Horas guardadas para ${nombre}.`);
  };

  return (
    <>
      <Typography component="h1" variant="h4" gutterBottom>
        Proyectos
      </Typography>
      {lista.error && <AvisoDeError mensaje={traducirError(lista.error)} />}
      {falloAlQuitar !== null && <AvisoDeError mensaje={traducirError(falloAlQuitar)} />}
      {/* El resultado de confirmar o quitar, anunciado (F08-H02). */}
      <Typography component="p" role="status" sx={{ minHeight: anuncio ? undefined : 0 }}>
        {anuncio}
      </Typography>
      {referencias.error && <AvisoDeError mensaje={traducirError(referencias.error)} />}
      {!escritura && sesion.data && (
        <Alert severity="info" role="status" sx={{ my: 1 }}>
          Solo lectura: tu rol no registra ni corrige proyectos.
        </Alert>
      )}
      <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2} sx={{ my: 2 }}>
        <TextField
          select
          label="Periodo"
          value={periodo}
          onChange={(evento) => setElegido(evento.target.value)}
          slotProps={SELECCION}
          helperText="Solo un proyecto aprobado o en ejecución, con su vigencia en el periodo, recibe horas."
          sx={{ minWidth: 280 }}
        >
          <option value="">Sin periodo</option>
          {(referencias.data?.periodos ?? []).map((uno) => (
            <option key={uno.codigo} value={uno.codigo}>
              {`${uno.codigo} · ${uno.inicio} a ${uno.fin}`}
            </option>
          ))}
        </TextField>
        <TextField
          select
          label="Mostrar"
          value={filtroActivo}
          onChange={(evento) => setFiltro(evento.target.value as Filtro)}
          slotProps={SELECCION}
          disabled={!periodo}
          helperText={periodo ? undefined : 'Elige un periodo para filtrar.'}
          sx={{ minWidth: 220 }}
        >
          <option value="TODOS">Todos</option>
          <option value="ASIGNABLES">Asignables</option>
          <option value="NO_ASIGNABLES">No asignables</option>
        </TextField>
      </Stack>
      {sinPeriodos && (
        <Typography component="p" role="status" sx={{ mb: 2 }}>
          Todavía no hay periodos registrados.
        </Typography>
      )}
      {/* El Gestor de unidad avanza BORRADOR_UNIDADES, si está activa (F12-H02, US3). */}
      <EstadoDelFlujoDelPeriodo periodo={periodo || undefined} soloEn={['BORRADOR_UNIDADES']} />
      {escritura && (
        <Button variant="outlined" sx={{ mb: 2 }} onClick={() => setAbierto({ que: 'registrar' })}>
          Registrar proyecto
        </Button>
      )}
      {lista.data && !referencias.error && !sinPeriodos && (
        <>
          <Typography component="p" sx={{ mb: 1 }}>
            {filtroActivo === 'TODOS'
              ? proyectos(lista.data.length)
              : `${proyectos(visibles.length)} de ${String(lista.data.length)}`}
          </Typography>
          <TableContainer>
            <Table aria-label="Proyectos" size="small">
              <TableHead>
                <TableRow>
                  <TableCell>Código</TableCell>
                  <TableCell>Nombre</TableCell>
                  <TableCell>Tipo</TableCell>
                  <TableCell>Estado</TableCell>
                  <TableCell>Vigencia</TableCell>
                  <TableCell>Director</TableCell>
                  <TableCell>Horas aprobadas</TableCell>
                  <TableCell>{periodo ? `En ${periodo}` : 'Asignable'}</TableCell>
                  <TableCell>Detalle</TableCell>
                  {escritura && <TableCell>Acciones</TableCell>}
                </TableRow>
              </TableHead>
              <TableBody>
                {visibles.map((proyecto) => (
                  <Fragment key={proyecto.codigo}>
                    <TableRow>
                      <TableCell>{proyecto.codigo}</TableCell>
                      <TableCell>{proyecto.nombre}</TableCell>
                      <TableCell>{NOMBRE_DEL_TIPO_DE_PROYECTO[proyecto.tipo]}</TableCell>
                      <TableCell>{NOMBRE_DEL_ESTADO_DEL_PROYECTO[proyecto.estado]}</TableCell>
                      <TableCell>{`${proyecto.vigenciaInicio} a ${proyecto.vigenciaFin}`}</TableCell>
                      <TableCell>{proyecto.nombreDelDirector ?? proyecto.director}</TableCell>
                      <TableCell>{horas(proyecto.horasAprobadas)}</TableCell>
                      <TableCell>{asignabilidad(proyecto)}</TableCell>
                      <TableCell>
                        <Button
                          size="small"
                          aria-label={`Ver participantes de ${proyecto.codigo}`}
                          aria-expanded={desplegados.has(proyecto.codigo)}
                          aria-controls={`detalle-${proyecto.codigo}`}
                          onClick={() => alternar(proyecto.codigo)}
                        >
                          {/* El texto no cambia: el estado lo dice aria-expanded, y el nombre
                            accesible tiene que contener el texto visible (WCAG 2.5.3). */}
                          Ver participantes
                        </Button>
                      </TableCell>
                      {escritura && (
                        <TableCell>
                          <Button
                            size="small"
                            aria-label={`Corregir el proyecto ${proyecto.codigo}`}
                            onClick={() => setAbierto({ que: 'corregir', proyecto })}
                          >
                            Corregir
                          </Button>
                        </TableCell>
                      )}
                    </TableRow>
                    {desplegados.has(proyecto.codigo) && (
                      <TableRow id={`detalle-${proyecto.codigo}`}>
                        <TableCell colSpan={columnas}>
                          {confirma && periodo && proyecto.unidad ? (
                            <DetalleConPlanificacion
                              proyecto={proyecto}
                              periodo={periodo}
                              acciones={acciones(proyecto)}
                            />
                          ) : (
                            <DetalleDelProyecto proyecto={proyecto} />
                          )}
                        </TableCell>
                      </TableRow>
                    )}
                  </Fragment>
                ))}
              </TableBody>
            </Table>
          </TableContainer>
        </>
      )}
      {enConfirmacion && proyectoUnidad(enConfirmacion) && (
        <DialogoDeConfirmacion
          periodo={periodo}
          unidad={proyectoUnidad(enConfirmacion)}
          proyecto={enConfirmacion.proyecto}
          docente={enConfirmacion.docente}
          nombre={enConfirmacion.nombre}
          quedan={enConfirmacion.quedan}
          corregida={enConfirmacion.corregida}
          alCerrar={() => setEnConfirmacion(null)}
          alGuardar={confirmadas}
        />
      )}
      {abierto && (
        <DialogoProyecto
          proyecto={abierto.que === 'corregir' ? abierto.proyecto : undefined}
          docentes={docentes.data ?? []}
          referencias={referencias.data}
          alCerrar={() => setAbierto(null)}
          alGuardar={terminar}
        />
      )}
    </>
  );
}
