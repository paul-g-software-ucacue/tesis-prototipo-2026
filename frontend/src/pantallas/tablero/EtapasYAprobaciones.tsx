// El bloque «Etapas y aprobaciones» del tablero (historia 1 de D-131, D-132), en tarjetas: los
// indicadores; la barra de progreso de las etapas; el árbol de firmas; los días en cada etapa frente
// a su plazo, que se pueden leer como tabla; y el recorrido como árbol, con cada tramo en orden y,
// al abrirlo, una rama por carrera en el borrador, una por paso en la firma, o los eventos en las
// demás etapas. Los estados se dicen con texto, no solo con color (FR-009).
import Box from '@mui/material/Box';
import Button from '@mui/material/Button';
import Grid from '@mui/material/Grid';
import Stack from '@mui/material/Stack';
import { BarChart } from '@mui/x-charts/BarChart';
import { SimpleTreeView } from '@mui/x-tree-view/SimpleTreeView';
import { TreeItem } from '@mui/x-tree-view/TreeItem';
import { useState } from 'react';
import { AvisoDeError } from '../../errores/AvisoDeError';
import { nombreDelRol } from '../../sesion/roles';
import type {
  CarreraDelRecorrido,
  EventoDelRecorrido,
  FirmasDeVersion,
  RecorridoDelPeriodo,
  TramoDelRecorrido,
} from './consultas';
import { ArbolDeFirmas } from './ArbolDeFirmas';
import { SIN_CARGAR } from './avisos';
import { TONOS } from './tonos';
import { Indicadores } from './Indicadores';
import { ProgresoDeEtapas } from './ProgresoDeEtapas';
import { resumenDeEtapas } from './resumen';
import { TablaDelGrafico } from './TablaDelGrafico';
import { Tarjeta } from './Tarjeta';
import {
  diaYMes,
  dias,
  diasDelTramo,
  limite,
  situacion,
  textoDelEvento,
  textoDelPaso,
  textoDelTramo,
} from './textos';

const BORRADOR = 'BORRADOR_CARRERA';
const EN_FIRMA = 'CONGELADO_EN_FIRMA';

/**
 * Los eventos de un tramo: los que salen de su etapa mientras el distributivo estuvo en ella. En
 * el borrador, también la devolución que lo abrió, en la rama de su carrera: es el motivo por el
 * que la carrera vuelve a trabajar.
 */
function eventosDelTramo(tramo: TramoDelRecorrido, eventos: readonly EventoDelRecorrido[]) {
  const llegada = Date.parse(tramo.llegada);
  const salida = tramo.salida ? Date.parse(tramo.salida) : Number.POSITIVE_INFINITY;
  return eventos.filter((evento) => {
    const cuando = Date.parse(evento.momento);
    const salioDeAqui = evento.desde === tramo.etapa && cuando >= llegada && cuando <= salida;
    const loAbrio =
      tramo.etapa === BORRADOR &&
      evento.tipo === 'DEVOLUCION' &&
      evento.hacia === BORRADOR &&
      cuando === llegada;
    return salioDeAqui || loAbrio;
  });
}

function DiasEnCadaEtapa({ recorrido }: { recorrido: RecorridoDelPeriodo }) {
  const [comoTabla, setComoTabla] = useState(false);
  const tramos = recorrido.tramos ?? [];
  const etiquetas = tramos.map(
    (tramo, indice) => `${String(indice + 1)}. ${tramo.nombreDeEtapa} (v${String(tramo.version)})`,
  );
  const diasDeCadaUno = tramos.map((tramo) => diasDelTramo(tramo, recorrido.consultadoEn));
  return (
    <Tarjeta
      titulo="Días en cada etapa"
      accion={
        <Button
          size="small"
          variant="text"
          aria-pressed={comoTabla}
          onClick={() => {
            setComoTabla((antes) => !antes);
          }}
        >
          {comoTabla ? 'Ver como gráfico' : 'Ver como tabla'}
        </Button>
      }
    >
      {!comoTabla && (
        <BarChart
          layout="horizontal"
          height={Math.max(180, 44 * tramos.length + 80)}
          yAxis={[{ scaleType: 'band', data: etiquetas, width: 200 }]}
          series={[
            { data: diasDeCadaUno, label: 'Días', color: TONOS.curso.trazo },
            {
              data: tramos.map((tramo) => tramo.plazo?.dias ?? null),
              label: 'Plazo en días',
              color: TONOS.neutro.trazo,
            },
          ]}
          borderRadius={6}
          aria-label="Días en cada etapa frente a su plazo"
        />
      )}
      {comoTabla && (
        <TablaDelGrafico
          titulo="Días en cada etapa"
          columnas={['Etapa', 'Versión', 'Llegada', 'Salida', 'Días', 'Plazo', 'Situación']}
          filas={tramos.map((tramo, indice) => [
            tramo.nombreDeEtapa,
            String(tramo.version),
            diaYMes(tramo.llegada),
            tramo.salida ? diaYMes(tramo.salida) : 'En curso',
            String(diasDeCadaUno[indice] ?? 0),
            tramo.plazo
              ? `${dias(tramo.plazo.dias)}, hasta el ${limite(tramo.plazo.fechaLimite)}`
              : 'Sin plazo',
            situacion(tramo) ?? '—',
          ])}
        />
      )}
    </Tarjeta>
  );
}

function RamasDelBorrador({
  id,
  eventos,
  carreras,
}: {
  id: string;
  eventos: readonly EventoDelRecorrido[];
  carreras: readonly CarreraDelRecorrido[];
}) {
  return carreras.map((carrera) => {
    const suyos = eventos.filter((evento) => evento.carrera === carrera.codigo);
    return (
      <TreeItem key={carrera.codigo} itemId={`${id}-${carrera.codigo}`} label={carrera.nombre}>
        {suyos.length === 0 ? (
          <TreeItem itemId={`${id}-${carrera.codigo}-nada`} label="Sin envíos en este tramo" />
        ) : (
          suyos.map((evento, indice) => (
            <TreeItem
              key={`${evento.momento}-${String(indice)}`}
              itemId={`${id}-${carrera.codigo}-${String(indice)}`}
              label={textoDelEvento(evento, nombreDelRol)}
            />
          ))
        )}
      </TreeItem>
    );
  });
}

function RamasDeLaFirma({
  id,
  version,
  firmas,
  sinCargar,
}: {
  id: string;
  version: number;
  firmas: readonly FirmasDeVersion[];
  sinCargar: boolean;
}) {
  if (sinCargar) {
    return <TreeItem itemId={`${id}-sin-cargar`} label={SIN_CARGAR.descripcion} />;
  }
  const deLaVersion = firmas.find((una) => una.version === version);
  if (!deLaVersion) {
    return <TreeItem itemId={`${id}-sin-documento`} label="Sin documento firmable" />;
  }
  return (
    <>
      {deLaVersion.anulada && (
        <TreeItem itemId={`${id}-anulada`} label={`Versión ${String(version)} · firmas anuladas`} />
      )}
      {deLaVersion.pasos.map((paso) => (
        <TreeItem
          key={paso.orden}
          itemId={`${id}-paso-${String(paso.orden)}`}
          label={textoDelPaso(paso)}
        />
      ))}
    </>
  );
}

export function EtapasYAprobaciones({
  recorrido,
  carreras,
}: {
  recorrido: RecorridoDelPeriodo;
  /** Las carreras que dejan ver los filtros, en orden. */
  carreras: readonly CarreraDelRecorrido[];
}) {
  if (recorrido.seccionesSinCargar.includes('RECORRIDO')) {
    return <AvisoDeError mensaje={SIN_CARGAR} gravedad="warning" />;
  }
  const visibles = new Set(carreras.map((carrera) => carrera.codigo));
  const eventos = (recorrido.eventos ?? []).filter(
    (evento) => evento.carrera === undefined || visibles.has(evento.carrera),
  );
  const firmasSinCargar = recorrido.seccionesSinCargar.includes('FIRMAS');
  const etapas = resumenDeEtapas(recorrido);
  return (
    <Box>
      <Stack spacing={2}>
        <Indicadores recorrido={recorrido} etapas={etapas} />
        <Grid container spacing={2}>
          <Grid size={{ xs: 12, lg: 7 }}>
            <Tarjeta titulo="Etapas">
              <ProgresoDeEtapas etapas={etapas} />
            </Tarjeta>
          </Grid>
          <Grid size={{ xs: 12, lg: 5 }}>
            <Tarjeta titulo="Árbol de firmas">
              <ArbolDeFirmas firmas={recorrido.firmas ?? []} sinCargar={firmasSinCargar} />
            </Tarjeta>
          </Grid>
          <Grid size={{ xs: 12, lg: 6 }}>
            <DiasEnCadaEtapa recorrido={recorrido} />
          </Grid>
          <Grid size={{ xs: 12, lg: 6 }}>
            <Tarjeta titulo="Recorrido">
              <SimpleTreeView aria-label="Recorrido del distributivo">
                {(recorrido.tramos ?? []).map((tramo, indice) => {
                  const id = `tramo-${String(indice)}`;
                  const suyos = eventosDelTramo(tramo, eventos);
                  return (
                    <TreeItem
                      key={id}
                      itemId={id}
                      label={textoDelTramo(tramo, recorrido.consultadoEn)}
                    >
                      {tramo.etapa === BORRADOR && (
                        <RamasDelBorrador id={id} eventos={suyos} carreras={carreras} />
                      )}
                      {tramo.etapa === EN_FIRMA && (
                        <RamasDeLaFirma
                          id={id}
                          version={tramo.version}
                          firmas={recorrido.firmas ?? []}
                          sinCargar={firmasSinCargar}
                        />
                      )}
                      {tramo.etapa !== BORRADOR &&
                        tramo.etapa !== EN_FIRMA &&
                        suyos.map((evento, numero) => (
                          <TreeItem
                            key={`${evento.momento}-${String(numero)}`}
                            itemId={`${id}-${String(numero)}`}
                            label={textoDelEvento(evento, nombreDelRol)}
                          />
                        ))}
                      {tramo.etapa !== BORRADOR &&
                        tramo.etapa !== EN_FIRMA &&
                        suyos.length === 0 && (
                          <TreeItem
                            itemId={`${id}-nada`}
                            label={
                              tramo.salida
                                ? 'Sin acciones registradas'
                                : 'Esperando la acción de esta etapa'
                            }
                          />
                        )}
                    </TreeItem>
                  );
                })}
              </SimpleTreeView>
            </Tarjeta>
          </Grid>
        </Grid>
      </Stack>
    </Box>
  );
}
