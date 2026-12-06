// La pestaña «Carga docente» del tablero (historia 3 de D-131, D-134): todo cambia con la unidad y
// la carrera elegidas. Los indicadores; las horas por carrera, de clase y no lectivas; las horas por
// dedicación; y los docentes a los que les faltan o les sobran horas frente a su límite, con las
// cifras de sus totales (RF-27, D-75). Cada gráfico se puede leer como tabla y cada diferencia va
// dicha con texto (FR-006).
import Button from '@mui/material/Button';
import Grid from '@mui/material/Grid';
import LinearProgress from '@mui/material/LinearProgress';
import Stack from '@mui/material/Stack';
import Table from '@mui/material/Table';
import TableBody from '@mui/material/TableBody';
import TableCell from '@mui/material/TableCell';
import TableHead from '@mui/material/TableHead';
import TableRow from '@mui/material/TableRow';
import Typography from '@mui/material/Typography';
import { BarChart } from '@mui/x-charts/BarChart';
import { useState } from 'react';
import { AvisoDeError } from '../../errores/AvisoDeError';
import type { Carrera } from './avance';
import { SIN_CARGAR } from './avisos';
import {
  DEDICACIONES,
  diferencia,
  docentesVisibles,
  fueraDeLaPolitica,
  horas,
  horasPorCarrera,
  horasPorDedicacion,
  indicadoresDeCarga,
  sinCargaAsignada,
  type FueraDeLaPolitica as Fuera,
  type HorasDeCarrera,
  type HorasDeDedicacion,
} from './carga';
import type { CargaDocenteDelTablero } from './consultas';
import { Etiqueta } from './Etiqueta';
import { IconoAvance, IconoBaja, IconoDocente, IconoTiempo } from './iconos';
import { Indicador } from './Indicador';
import { Tarjeta } from './Tarjeta';
import { TarjetaConTabla } from './TarjetaConTabla';
import { GRIS, SERIES, TONOS } from './tonos';
import { porcentaje } from './textos';

const CUANTOS_SE_VEN = 10;

function plural(numero: number, singular: string, varios: string) {
  return `${String(numero)} ${numero === 1 ? singular : varios}`;
}

function Pie({ children }: { children: string }) {
  return <Typography sx={{ fontSize: 13, color: GRIS }}>{children}</Typography>;
}

const COMO_HORAS = (valor: number | null) => (valor === null ? '' : horas(valor));

export function CargaDocente({
  carga,
  carreras,
  sinFiltros,
}: {
  carga: CargaDocenteDelTablero;
  /** Las carreras que dejan ver los filtros. */
  carreras: readonly Carrera[];
  sinFiltros: boolean;
}) {
  if (!carga.carga || carga.seccionesSinCargar.includes('CARGA')) {
    return <AvisoDeError mensaje={SIN_CARGAR} gravedad="warning" />;
  }
  if (sinCargaAsignada(carga.carga)) {
    return (
      <Typography role="status" sx={{ textAlign: 'center', color: GRIS, my: 3 }}>
        Todavía no hay carga asignada en este periodo.
      </Typography>
    );
  }
  const docentes = docentesVisibles(carga.carga, carreras, sinFiltros);
  const porCarrera = horasPorCarrera(docentes, carreras, sinFiltros);
  const porDedicacion = horasPorDedicacion(docentes, carreras, sinFiltros);
  const fuera = fueraDeLaPolitica(docentes);
  return (
    <Stack spacing={2}>
      <IndicadoresDeCarga indicadores={indicadoresDeCarga(docentes)} />
      <Grid container spacing={2}>
        <Grid size={{ xs: 12, lg: 7 }}>
          <HorasPorCarrera filas={porCarrera} />
        </Grid>
        <Grid size={{ xs: 12, lg: 5 }}>
          <HorasPorDedicacion filas={porDedicacion} />
        </Grid>
        <Grid size={{ xs: 12 }}>
          <ListaFueraDeLaPolitica fuera={fuera} />
        </Grid>
      </Grid>
    </Stack>
  );
}

function IndicadoresDeCarga({
  indicadores,
}: {
  indicadores: ReturnType<typeof indicadoresDeCarga>;
}) {
  const { docentes, asignadas, limites, conFaltan, faltan, conSobran, sobran } = indicadores;
  return (
    <Grid container spacing={2}>
      <Grid size={{ xs: 12, sm: 6, lg: 3 }}>
        <Indicador
          titulo="Docentes"
          Icono={IconoDocente}
          tono="curso"
          valor={String(docentes)}
          pie={<Pie>Con carga en estas carreras o de ellas</Pie>}
        />
      </Grid>
      <Grid size={{ xs: 12, sm: 6, lg: 3 }}>
        <Indicador
          titulo="Horas asignadas"
          Icono={IconoTiempo}
          tono={asignadas > limites ? 'aviso' : 'curso'}
          valor={horas(asignadas)}
          pie={<Pie>{`${porcentaje(asignadas, limites)} de ${horas(limites)} de sus límites`}</Pie>}
        >
          <LinearProgress
            variant="determinate"
            value={limites > 0 ? Math.min(100, Math.round((asignadas * 100) / limites)) : 0}
            aria-label="Horas asignadas frente a sus límites"
            sx={{
              mt: 1.5,
              height: 6,
              borderRadius: 3,
              bgcolor: TONOS.neutro.fondo,
              '& .MuiLinearProgress-bar': { bgcolor: SERIES.azul },
            }}
          />
        </Indicador>
      </Grid>
      <Grid size={{ xs: 12, sm: 6, lg: 3 }}>
        <Indicador
          titulo="Les faltan horas"
          Icono={IconoBaja}
          tono={conFaltan > 0 ? 'aviso' : 'bien'}
          valor={String(conFaltan)}
          pie={
            <Pie>
              {conFaltan > 0
                ? `${plural(conFaltan, 'docente', 'docentes')} · faltan ${horas(faltan)}`
                : 'A nadie le faltan horas.'}
            </Pie>
          }
        />
      </Grid>
      <Grid size={{ xs: 12, sm: 6, lg: 3 }}>
        <Indicador
          titulo="Les sobran horas"
          Icono={IconoAvance}
          tono={conSobran > 0 ? 'mal' : 'bien'}
          valor={String(conSobran)}
          pie={
            <Pie>
              {conSobran > 0
                ? `${plural(conSobran, 'docente', 'docentes')} · sobran ${horas(sobran)}`
                : 'A nadie le sobran horas.'}
            </Pie>
          }
        />
      </Grid>
    </Grid>
  );
}

function HorasPorCarrera({ filas }: { filas: readonly HorasDeCarrera[] }) {
  const clase = filas.reduce((suma, una) => suma + una.clase, 0);
  const total = filas.reduce((suma, una) => suma + una.clase + una.noLectivas, 0);
  return (
    <TarjetaConTabla
      titulo="Horas por carrera"
      subtitulo={`${horas(total)} · ${porcentaje(clase, total)} de clase`}
      columnas={['Carrera', 'Clase', 'No lectivas', 'Total']}
      filas={filas.map((una) => [
        una.nombre,
        horas(una.clase),
        horas(una.noLectivas),
        horas(una.clase + una.noLectivas),
      ])}
    >
      {filas.length === 0 ? (
        <Pie>No hay horas asignadas en estas carreras.</Pie>
      ) : (
        <BarChart
          layout="horizontal"
          height={Math.max(160, 40 * filas.length + 80)}
          yAxis={[{ scaleType: 'band', data: filas.map((una) => una.nombre), width: 200 }]}
          xAxis={[{ min: 0, valueFormatter: COMO_HORAS }]}
          series={[
            {
              data: filas.map((una) => una.clase),
              label: 'Clase',
              stack: 'horas',
              color: SERIES.azul,
              valueFormatter: COMO_HORAS,
            },
            {
              data: filas.map((una) => una.noLectivas),
              label: 'No lectivas',
              stack: 'horas',
              color: SERIES.lila,
              valueFormatter: COMO_HORAS,
            },
          ]}
          borderRadius={4}
          aria-label="Horas de clase y no lectivas por carrera"
        />
      )}
    </TarjetaConTabla>
  );
}

function HorasPorDedicacion({ filas }: { filas: readonly HorasDeDedicacion[] }) {
  const etiquetas = filas.map(
    (una) => `${una.nombre} · ${plural(una.docentes, 'docente', 'docentes')}`,
  );
  return (
    <TarjetaConTabla
      titulo="Horas por dedicación"
      columnas={['Dedicación', 'Docentes', 'Clase', 'No lectivas', 'Total']}
      filas={filas.map((una) => [
        una.nombre,
        String(una.docentes),
        horas(una.clase),
        horas(una.noLectivas),
        horas(una.clase + una.noLectivas),
      ])}
    >
      <BarChart
        height={260}
        xAxis={[{ scaleType: 'band', data: etiquetas, tickLabelStyle: { fontSize: 11 } }]}
        yAxis={[{ min: 0, valueFormatter: COMO_HORAS }]}
        series={[
          {
            data: filas.map((una) => una.clase),
            label: 'Clase',
            stack: 'horas',
            color: SERIES.azul,
            valueFormatter: COMO_HORAS,
          },
          {
            data: filas.map((una) => una.noLectivas),
            label: 'No lectivas',
            stack: 'horas',
            color: SERIES.lila,
            valueFormatter: COMO_HORAS,
          },
        ]}
        borderRadius={4}
        aria-label="Horas de clase y no lectivas por dedicación"
      />
    </TarjetaConTabla>
  );
}

const NOMBRE_DE_LA_DEDICACION = Object.fromEntries(
  DEDICACIONES.map((una) => [una.dedicacion, una.nombre]),
);

function ListaFueraDeLaPolitica({ fuera }: { fuera: readonly Fuera[] }) {
  const [todos, setTodos] = useState(false);
  const vistos = todos ? fuera : fuera.slice(0, CUANTOS_SE_VEN);
  return (
    <Tarjeta
      titulo="Fuera de la política"
      subtitulo="Sus horas asignadas frente a su límite: sus horas contratadas o el tope del periodo"
    >
      {fuera.length === 0 ? (
        <Pie>Todos los docentes tienen las horas de su límite.</Pie>
      ) : (
        <>
          <Table size="small">
            <caption>Docentes con horas distintas de su límite</caption>
            <TableHead>
              <TableRow>
                {['Docente', 'Dedicación', 'Horas', 'Límite', 'Diferencia'].map((columna) => (
                  <TableCell key={columna} component="th" scope="col">
                    {columna}
                  </TableCell>
                ))}
              </TableRow>
            </TableHead>
            <TableBody>
              {vistos.map((uno) => (
                <TableRow key={uno.nombre}>
                  <TableCell component="th" scope="row">
                    {uno.nombre}
                  </TableCell>
                  <TableCell>{NOMBRE_DE_LA_DEDICACION[uno.dedicacion]}</TableCell>
                  <TableCell>{horas(uno.asignadas)}</TableCell>
                  <TableCell>{horas(uno.limite)}</TableCell>
                  <TableCell>
                    <Etiqueta tono={uno.sobran > 0 ? 'mal' : 'aviso'}>{diferencia(uno)}</Etiqueta>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          {fuera.length > CUANTOS_SE_VEN && (
            <Button
              size="small"
              onClick={() => {
                setTodos((antes) => !antes);
              }}
              sx={{ mt: 1, textTransform: 'none' }}
            >
              {todos
                ? `Ver los primeros ${String(CUANTOS_SE_VEN)}`
                : `Ver los ${String(fuera.length)}`}
            </Button>
          )}
        </>
      )}
    </Tarjeta>
  );
}
