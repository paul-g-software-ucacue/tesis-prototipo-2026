// El bloque «Avance por carrera» del tablero (historia 2 de D-131, D-133): todo cambia con la unidad
// y la carrera elegidas. Los indicadores; los parciales por estado en una dona; los envíos en el
// tiempo frente a la fecha límite; la puntualidad de cada carrera; las devoluciones con su
// observación; y las inconsistencias duras y blandas de cada carrera. Cada gráfico se puede leer
// como tabla y cada número va con su texto (FR-009).
import Box from '@mui/material/Box';
import ButtonBase from '@mui/material/ButtonBase';
import Grid from '@mui/material/Grid';
import LinearProgress from '@mui/material/LinearProgress';
import Stack from '@mui/material/Stack';
import Typography from '@mui/material/Typography';
import { BarChart } from '@mui/x-charts/BarChart';
import { ChartsReferenceLine } from '@mui/x-charts/ChartsReferenceLine';
import { LineChart } from '@mui/x-charts/LineChart';
import { PieChart } from '@mui/x-charts/PieChart';
import { useState } from 'react';
import { AvisoDeError } from '../../errores/AvisoDeError';
import {
  devolucionesPorCarrera,
  enviosATiempo,
  enviosPorDia,
  ESTADOS_DEL_PARCIAL,
  fechaLimiteDelBorrador,
  inconsistenciasVisibles,
  parcialesVisibles,
  puntualidad,
  totalDeInconsistencias,
  type Carrera,
  type EstadoDelParcial,
  type ParcialVisible,
} from './avance';
import { SIN_CARGAR } from './avisos';
import type { AvanceDelPeriodo, RecorridoDelPeriodo } from './consultas';
import { Etiqueta } from './Etiqueta';
import { IconoDevolucion, IconoInconsistencia, IconoParcial, IconoTiempo } from './iconos';
import { Indicador } from './Indicador';
import { TarjetaConTabla } from './TarjetaConTabla';
import { GRIS, SERIES, TONOS } from './tonos';
import { limite, momento, porcentaje } from './textos';

const SIN_CARGAR_EN_TEXTO = 'No se pudo cargar esta sección.';

function plural(numero: number, singular: string, varios: string) {
  return `${String(numero)} ${numero === 1 ? singular : varios}`;
}

function Pie({ children }: { children: string }) {
  return <Typography sx={{ fontSize: 13, color: GRIS }}>{children}</Typography>;
}

export function AvancePorCarrera({
  recorrido,
  avance,
  carreras,
  sinFiltros,
}: {
  recorrido: RecorridoDelPeriodo;
  avance: AvanceDelPeriodo;
  /** Las carreras que dejan ver los filtros. */
  carreras: readonly Carrera[];
  sinFiltros: boolean;
}) {
  const parcialesSinCargar = avance.seccionesSinCargar.includes('PARCIALES');
  const inconsistenciasSinCargar = avance.seccionesSinCargar.includes('INCONSISTENCIAS');
  const recorridoSinCargar = recorrido.seccionesSinCargar.includes('RECORRIDO');
  const parciales = parcialesVisibles(avance, carreras);
  // La puntualidad, de las carreras con parcial; sin parciales, de las visibles.
  const conParcial = parcialesSinCargar
    ? carreras
    : parciales.map((uno) => ({ codigo: uno.carrera, nombre: uno.nombre }));
  const rangos = puntualidad(recorrido, conParcial);
  const fechaLimite = fechaLimiteDelBorrador(recorrido);
  const devoluciones = devolucionesPorCarrera(recorrido, carreras);
  const inconsistencias = inconsistenciasVisibles(avance, carreras, sinFiltros);
  return (
    <Stack spacing={2}>
      <IndicadoresDelAvance
        parciales={parciales}
        parcialesSinCargar={parcialesSinCargar}
        inconsistencias={totalDeInconsistencias(inconsistencias)}
        inconsistenciasSinCargar={inconsistenciasSinCargar}
        recorridoSinCargar={recorridoSinCargar}
        puntuales={enviosATiempo(rangos)}
        fechaLimite={fechaLimite}
        devoluciones={devoluciones.reduce((suma, una) => suma + una.observaciones.length, 0)}
        carrerasDevueltas={devoluciones.length}
      />
      <Grid container spacing={2}>
        <Grid size={{ xs: 12, lg: 5 }}>
          <ParcialesPorEstado parciales={parciales} sinCargar={parcialesSinCargar} />
        </Grid>
        <Grid size={{ xs: 12, lg: 7 }}>
          <EnviosEnElTiempo
            recorrido={recorrido}
            carreras={carreras}
            total={parcialesSinCargar ? carreras.length : parciales.length}
            fechaLimite={fechaLimite}
          />
        </Grid>
        <Grid size={{ xs: 12, lg: 6 }}>
          <Puntualidad rangos={rangos} fechaLimite={fechaLimite} sinCargar={recorridoSinCargar} />
        </Grid>
        <Grid size={{ xs: 12, lg: 6 }}>
          <Devoluciones devoluciones={devoluciones} sinCargar={recorridoSinCargar} />
        </Grid>
        <Grid size={{ xs: 12 }}>
          <InconsistenciasPorCarrera
            filas={inconsistencias}
            sinCargar={inconsistenciasSinCargar}
            sinFiltros={sinFiltros}
          />
        </Grid>
      </Grid>
    </Stack>
  );
}

function IndicadoresDelAvance({
  parciales,
  parcialesSinCargar,
  inconsistencias,
  inconsistenciasSinCargar,
  recorridoSinCargar,
  puntuales,
  fechaLimite,
  devoluciones,
  carrerasDevueltas,
}: {
  parciales: readonly ParcialVisible[];
  parcialesSinCargar: boolean;
  inconsistencias: { duras: number; blandas: number; justificadas: number };
  inconsistenciasSinCargar: boolean;
  recorridoSinCargar: boolean;
  puntuales: { aTiempo: number; enviaron: number };
  fechaLimite: string | undefined;
  devoluciones: number;
  carrerasDevueltas: number;
}) {
  const enviados = parciales.filter((uno) => uno.estado === 'ENVIADO').length;
  const abiertas = inconsistencias.duras + inconsistencias.blandas;
  const unaSola = parciales.length === 1 ? parciales[0] : undefined;
  const estadoDeLaUnica = ESTADOS_DEL_PARCIAL.find((uno) => uno.estado === unaSola?.estado);
  return (
    <Grid container spacing={2}>
      <Grid size={{ xs: 12, sm: 6, lg: 3 }}>
        <Indicador
          titulo="Parciales enviados"
          Icono={IconoParcial}
          tono={parciales.length > 0 && enviados === parciales.length ? 'bien' : 'curso'}
          valor={
            parcialesSinCargar ? 'Sin cargar' : `${String(enviados)} de ${String(parciales.length)}`
          }
          pie={
            parcialesSinCargar ? (
              <Pie>{SIN_CARGAR_EN_TEXTO}</Pie>
            ) : unaSola && estadoDeLaUnica ? (
              <Etiqueta tono={estadoDeLaUnica.tono}>{estadoDeLaUnica.deUna}</Etiqueta>
            ) : (
              <Pie>{`${porcentaje(enviados, parciales.length)} de las carreras`}</Pie>
            )
          }
        >
          {!parcialesSinCargar && (
            <LinearProgress
              variant="determinate"
              value={parciales.length > 0 ? Math.round((enviados * 100) / parciales.length) : 0}
              aria-label="Parciales enviados"
              sx={{
                mt: 1.5,
                height: 6,
                borderRadius: 3,
                bgcolor: TONOS.neutro.fondo,
                '& .MuiLinearProgress-bar': { bgcolor: SERIES.verde },
              }}
            />
          )}
        </Indicador>
      </Grid>
      <Grid size={{ xs: 12, sm: 6, lg: 3 }}>
        <Indicador
          titulo="Inconsistencias abiertas"
          Icono={IconoInconsistencia}
          tono={inconsistencias.duras > 0 ? 'mal' : abiertas > 0 ? 'aviso' : 'bien'}
          valor={inconsistenciasSinCargar ? 'Sin cargar' : String(abiertas)}
          pie={
            inconsistenciasSinCargar ? (
              <Pie>{SIN_CARGAR_EN_TEXTO}</Pie>
            ) : (
              <Stack direction="row" spacing={1} sx={{ alignItems: 'center', flexWrap: 'wrap' }}>
                <Etiqueta tono={inconsistencias.duras > 0 ? 'mal' : 'neutro'}>
                  {plural(inconsistencias.duras, 'dura', 'duras')}
                </Etiqueta>
                <Etiqueta tono={inconsistencias.blandas > 0 ? 'aviso' : 'neutro'}>
                  {plural(inconsistencias.blandas, 'blanda', 'blandas')}
                </Etiqueta>
                <Pie>{plural(inconsistencias.justificadas, 'justificada', 'justificadas')}</Pie>
              </Stack>
            )
          }
        />
      </Grid>
      <Grid size={{ xs: 12, sm: 6, lg: 3 }}>
        <Indicador
          titulo="Envíos a tiempo"
          Icono={IconoTiempo}
          tono={puntuales.aTiempo < puntuales.enviaron ? 'aviso' : 'bien'}
          valor={
            recorridoSinCargar
              ? 'Sin cargar'
              : puntuales.enviaron > 0
                ? porcentaje(puntuales.aTiempo, puntuales.enviaron)
                : '—'
          }
          pie={
            <Pie>
              {recorridoSinCargar
                ? SIN_CARGAR_EN_TEXTO
                : !fechaLimite
                  ? 'El borrador no tiene plazo.'
                  : puntuales.enviaron === 0
                    ? 'Todavía no hay envíos.'
                    : `${String(puntuales.aTiempo)} de ${plural(puntuales.enviaron, 'carrera', 'carreras')} hasta el ${limite(fechaLimite)}`}
            </Pie>
          }
        />
      </Grid>
      <Grid size={{ xs: 12, sm: 6, lg: 3 }}>
        <Indicador
          titulo="Devoluciones"
          Icono={IconoDevolucion}
          tono={devoluciones > 0 ? 'aviso' : 'bien'}
          valor={recorridoSinCargar ? 'Sin cargar' : String(devoluciones)}
          pie={
            <Pie>
              {recorridoSinCargar
                ? SIN_CARGAR_EN_TEXTO
                : devoluciones > 0
                  ? `En ${plural(carrerasDevueltas, 'carrera', 'carreras')}`
                  : 'Ninguna carrera fue devuelta.'}
            </Pie>
          }
        />
      </Grid>
    </Grid>
  );
}

function ParcialesPorEstado({
  parciales,
  sinCargar,
}: {
  parciales: readonly ParcialVisible[];
  sinCargar: boolean;
}) {
  const [abierto, setAbierto] = useState<EstadoDelParcial | undefined>();
  const total = parciales.length;
  const estados = ESTADOS_DEL_PARCIAL.map((uno) => ({
    ...uno,
    carreras: parciales.filter((parcial) => parcial.estado === uno.estado).map((p) => p.nombre),
  }));
  const enviados = estados[0]?.carreras.length ?? 0;
  return (
    <TarjetaConTabla
      titulo="Parciales por estado"
      subtitulo={sinCargar ? undefined : plural(total, 'carrera', 'carreras')}
      columnas={['Estado', 'Carreras', 'Porcentaje', 'Cuáles']}
      filas={estados.map((uno) => [
        uno.nombre,
        String(uno.carreras.length),
        porcentaje(uno.carreras.length, total),
        uno.carreras.join(', ') || '—',
      ])}
    >
      {sinCargar && <AvisoDeError mensaje={SIN_CARGAR} gravedad="warning" />}
      {!sinCargar && total === 0 && <Pie>No hay parciales de estas carreras.</Pie>}
      {!sinCargar && total > 0 && (
        <Stack direction={{ xs: 'column', sm: 'row' }} spacing={3} sx={{ alignItems: 'center' }}>
          <Box sx={{ position: 'relative', width: 180, height: 180, flexShrink: 0 }}>
            <PieChart
              width={180}
              height={180}
              hideLegend
              margin={0}
              series={[
                {
                  data: estados.map((uno) => ({
                    id: uno.estado,
                    value: uno.carreras.length,
                    label: uno.nombre,
                    color: uno.color,
                  })),
                  innerRadius: 62,
                  outerRadius: 88,
                  paddingAngle: 2,
                  cornerRadius: 4,
                },
              ]}
              aria-label="Parciales por estado"
            />
            <Box
              aria-hidden
              sx={{
                position: 'absolute',
                inset: 0,
                display: 'grid',
                placeContent: 'center',
                textAlign: 'center',
                pointerEvents: 'none',
              }}
            >
              <Typography sx={{ fontSize: 28, fontWeight: 600, lineHeight: 1 }}>
                {porcentaje(enviados, total)}
              </Typography>
              <Typography sx={{ fontSize: 12, color: GRIS }}>enviados</Typography>
            </Box>
          </Box>
          <Box
            component="ul"
            aria-label="Estados de los parciales"
            sx={{ p: 0, m: 0, flex: 1, listStyle: 'none' }}
          >
            {estados.map((uno) => {
              const expandido = abierto === uno.estado;
              return (
                <Box component="li" key={uno.estado} sx={{ py: 0.5 }}>
                  <ButtonBase
                    aria-expanded={expandido}
                    disabled={uno.carreras.length === 0}
                    onClick={() => {
                      setAbierto(expandido ? undefined : uno.estado);
                    }}
                    sx={{
                      width: '100%',
                      justifyContent: 'flex-start',
                      gap: 1,
                      borderRadius: 2,
                      px: 1,
                      py: 0.5,
                      textAlign: 'left',
                      '&:hover': { bgcolor: TONOS.neutro.fondo },
                    }}
                  >
                    <Box
                      aria-hidden
                      sx={{ width: 10, height: 10, borderRadius: '50%', bgcolor: uno.color }}
                    />
                    <Typography sx={{ flex: 1, fontSize: 14 }}>{uno.nombre}</Typography>
                    <Typography sx={{ fontSize: 14, fontWeight: 600 }}>
                      {String(uno.carreras.length)}
                    </Typography>
                    <Typography
                      sx={{ fontSize: 13, color: GRIS, minWidth: 44, textAlign: 'right' }}
                    >
                      {porcentaje(uno.carreras.length, total)}
                    </Typography>
                  </ButtonBase>
                  {expandido && (
                    <Typography sx={{ fontSize: 13, color: GRIS, pl: 3.5, pr: 1 }}>
                      {uno.carreras.join(', ')}
                    </Typography>
                  )}
                </Box>
              );
            })}
          </Box>
        </Stack>
      )}
    </TarjetaConTabla>
  );
}

function EnviosEnElTiempo({
  recorrido,
  carreras,
  total,
  fechaLimite,
}: {
  recorrido: RecorridoDelPeriodo;
  carreras: readonly Carrera[];
  total: number;
  fechaLimite: string | undefined;
}) {
  const sinCargar = recorrido.seccionesSinCargar.includes('RECORRIDO');
  const dias = enviosPorDia(recorrido, carreras);
  const etiquetas = dias.map((uno) => limite(uno.dia));
  // En el gráfico, si el primer día ya tiene envíos, la serie parte de cero un punto antes, para que
  // se vea el salto; la tabla queda con los días reales.
  const desdeCero = (dias[0]?.envios ?? 0) > 0;
  const ejeX = desdeCero ? ['Inicio', ...etiquetas] : etiquetas;
  const serie = [...(desdeCero ? [0] : []), ...dias.map((uno) => uno.acumulados)];
  const marcaDelLimite = fechaLimite ? limite(fechaLimite) : undefined;
  return (
    <TarjetaConTabla
      titulo="Envíos en el tiempo"
      subtitulo={
        fechaLimite
          ? `Envíos acumulados, con los reenvíos; fecha límite el ${limite(fechaLimite)}`
          : 'Envíos acumulados, con los reenvíos'
      }
      columnas={['Día', 'Envíos', 'Acumulados']}
      filas={dias.map((uno, indice) => [
        etiquetas[indice] ?? uno.dia,
        String(uno.envios),
        String(uno.acumulados),
      ])}
    >
      {sinCargar && <AvisoDeError mensaje={SIN_CARGAR} gravedad="warning" />}
      {!sinCargar && dias.length === 0 && <Pie>Todavía no hay envíos de estas carreras.</Pie>}
      {!sinCargar && dias.length > 0 && (
        <LineChart
          height={240}
          xAxis={[{ scaleType: 'point', data: ejeX }]}
          yAxis={[
            { tickMinStep: 1, min: 0, max: Math.max(total, dias.at(-1)?.acumulados ?? 0, 1) },
          ]}
          series={[
            {
              data: serie,
              label: 'Envíos acumulados',
              color: SERIES.azul,
              area: true,
              curve: 'linear',
              showMark: true,
            },
          ]}
          hideLegend
          sx={{ '& .MuiLineChart-area': { fillOpacity: 0.12 } }}
          aria-label="Envíos acumulados por día"
        >
          {total > 0 && (
            <ChartsReferenceLine
              y={total}
              label={plural(total, 'carrera', 'carreras')}
              lineStyle={{ stroke: SERIES.gris, strokeDasharray: '4 4' }}
              labelStyle={{ fontSize: 12, fill: GRIS }}
            />
          )}
          {marcaDelLimite && etiquetas.includes(marcaDelLimite) && (
            <ChartsReferenceLine
              x={marcaDelLimite}
              label="Fecha límite"
              lineStyle={{ stroke: SERIES.coral, strokeDasharray: '4 4' }}
              labelStyle={{ fontSize: 12, fill: TONOS.mal.texto }}
            />
          )}
        </LineChart>
      )}
    </TarjetaConTabla>
  );
}

function Puntualidad({
  rangos,
  fechaLimite,
  sinCargar,
}: {
  rangos: ReturnType<typeof puntualidad>;
  fechaLimite: string | undefined;
  sinCargar: boolean;
}) {
  const nombres = rangos.map((uno) => uno.nombre);
  return (
    <TarjetaConTabla
      titulo="Puntualidad de los envíos"
      subtitulo={
        fechaLimite ? `El primer envío de cada carrera frente al ${limite(fechaLimite)}` : undefined
      }
      columnas={['Cuándo', 'Carreras', 'Cuáles']}
      filas={rangos.map((uno) => [
        uno.nombre,
        String(uno.carreras.length),
        uno.carreras.join(', ') || '—',
      ])}
    >
      {sinCargar && <AvisoDeError mensaje={SIN_CARGAR} gravedad="warning" />}
      {!sinCargar && !fechaLimite && <Pie>El borrador no tiene plazo.</Pie>}
      {!sinCargar && fechaLimite && (
        <BarChart
          height={240}
          xAxis={[
            {
              scaleType: 'band',
              data: nombres,
              colorMap: {
                type: 'ordinal',
                values: nombres,
                colors: rangos.map((uno) => uno.color),
              },
              tickLabelStyle: { fontSize: 11 },
            },
          ]}
          yAxis={[{ tickMinStep: 1, min: 0 }]}
          series={[{ data: rangos.map((uno) => uno.carreras.length), label: 'Carreras' }]}
          hideLegend
          borderRadius={6}
          aria-label="Carreras por cuándo enviaron su parcial"
        />
      )}
    </TarjetaConTabla>
  );
}

function Devoluciones({
  devoluciones,
  sinCargar,
}: {
  devoluciones: ReturnType<typeof devolucionesPorCarrera>;
  sinCargar: boolean;
}) {
  return (
    <TarjetaConTabla
      titulo="Devoluciones por carrera"
      columnas={['Carrera', 'Devoluciones', 'Última observación']}
      filas={devoluciones.map((una) => [
        una.nombre,
        String(una.observaciones.length),
        una.observaciones.at(-1)?.observacion ?? '—',
      ])}
    >
      {sinCargar && <AvisoDeError mensaje={SIN_CARGAR} gravedad="warning" />}
      {!sinCargar && devoluciones.length === 0 && <Pie>Ninguna carrera fue devuelta.</Pie>}
      {!sinCargar && devoluciones.length > 0 && (
        <>
          <BarChart
            layout="horizontal"
            height={Math.max(140, 40 * devoluciones.length + 60)}
            yAxis={[{ scaleType: 'band', data: devoluciones.map((una) => una.nombre), width: 170 }]}
            xAxis={[{ tickMinStep: 1, min: 0 }]}
            series={[
              {
                data: devoluciones.map((una) => una.observaciones.length),
                label: 'Devoluciones',
                color: SERIES.ambar,
              },
            ]}
            hideLegend
            borderRadius={6}
            aria-label="Devoluciones por carrera"
          />
          <Box component="ul" aria-label="Observaciones de las devoluciones" sx={{ m: 0, pl: 2.5 }}>
            {devoluciones.flatMap((una) =>
              una.observaciones.map((devolucion) => (
                <Typography
                  component="li"
                  key={`${una.carrera}-${devolucion.momento}`}
                  sx={{ fontSize: 13, color: GRIS, py: 0.25 }}
                >
                  {`${una.nombre} · ${momento(devolucion.momento)} · ${devolucion.quien}`}
                  {devolucion.observacion ? `: «${devolucion.observacion}»` : ''}
                </Typography>
              )),
            )}
          </Box>
        </>
      )}
    </TarjetaConTabla>
  );
}

function InconsistenciasPorCarrera({
  filas,
  sinCargar,
  sinFiltros,
}: {
  filas: ReturnType<typeof inconsistenciasVisibles>;
  sinCargar: boolean;
  sinFiltros: boolean;
}) {
  const conAlguna = filas.filter((una) => una.duras + una.blandas + una.justificadas > 0);
  const total = totalDeInconsistencias(filas);
  const blandas = total.blandas + total.justificadas;
  return (
    <TarjetaConTabla
      titulo="Inconsistencias por carrera"
      subtitulo={
        sinCargar
          ? undefined
          : `${porcentaje(total.justificadas, blandas)} de las blandas justificadas${
              sinFiltros ? '' : ' · sin las que no son de una carrera'
            }`
      }
      columnas={['Carrera', 'Duras', 'Blandas', 'Justificadas']}
      filas={filas.map((una) => [
        una.nombre,
        String(una.duras),
        String(una.blandas),
        String(una.justificadas),
      ])}
    >
      {sinCargar && <AvisoDeError mensaje={SIN_CARGAR} gravedad="warning" />}
      {!sinCargar && conAlguna.length === 0 && <Pie>No hay inconsistencias en estas carreras.</Pie>}
      {!sinCargar && conAlguna.length > 0 && (
        <BarChart
          layout="horizontal"
          height={Math.max(160, 40 * conAlguna.length + 80)}
          yAxis={[{ scaleType: 'band', data: conAlguna.map((una) => una.nombre), width: 200 }]}
          xAxis={[{ tickMinStep: 1, min: 0 }]}
          series={[
            {
              data: conAlguna.map((una) => una.duras),
              label: 'Duras',
              stack: 'abiertas',
              color: SERIES.coral,
            },
            {
              data: conAlguna.map((una) => una.blandas),
              label: 'Blandas',
              stack: 'abiertas',
              color: SERIES.ambar,
            },
            {
              data: conAlguna.map((una) => una.justificadas),
              label: 'Justificadas',
              stack: 'abiertas',
              color: SERIES.lila,
            },
          ]}
          borderRadius={4}
          aria-label="Inconsistencias duras, blandas y justificadas por carrera"
        />
      )}
    </TarjetaConTabla>
  );
}
