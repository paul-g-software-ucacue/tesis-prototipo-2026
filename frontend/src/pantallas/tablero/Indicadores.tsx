// La fila de indicadores del tablero (D-132): la etapa actual con su plazo, el avance por las
// etapas, las firmas de la versión vigente y el tiempo del proceso. Cada número va con su texto.
import Box from '@mui/material/Box';
import Grid from '@mui/material/Grid';
import LinearProgress from '@mui/material/LinearProgress';
import Stack from '@mui/material/Stack';
import Typography from '@mui/material/Typography';
import { Gauge } from '@mui/x-charts/Gauge';
import type { RecorridoDelPeriodo } from './consultas';
import { Etiqueta } from './Etiqueta';
import { Indicador } from './Indicador';
import { GRIS, TONOS } from './tonos';
import { IconoAvance, IconoEtapa, IconoFirma, IconoTiempo } from './iconos';
import { avance, firmasVigentes, tiempoDelProceso, type ResumenDeEtapa } from './resumen';
import { dias } from './textos';

export function Indicadores({
  recorrido,
  etapas,
}: {
  recorrido: RecorridoDelPeriodo;
  etapas: readonly ResumenDeEtapa[];
}) {
  const actual = etapas.find((una) => una.estado === 'EN_CURSO');
  const tramoActual = recorrido.tramos?.at(-1);
  const progreso = avance(etapas);
  const firmas = firmasVigentes(recorrido.firmas ?? []);
  const firmados = firmas?.pasos.filter((paso) => paso.estado === 'FIRMADO').length ?? 0;
  const enTurno = firmas?.pasos.find((paso) => paso.estado === 'EN_TURNO');
  const tiempo = tiempoDelProceso(recorrido);
  const firmasSinCargar = recorrido.seccionesSinCargar.includes('FIRMAS');
  return (
    <Grid container spacing={2}>
      <Grid size={{ xs: 12, sm: 6, lg: 3 }}>
        <Indicador
          titulo="Etapa actual"
          Icono={IconoEtapa}
          tono={actual?.tono ?? 'curso'}
          valor={actual?.nombre ?? tramoActual?.nombreDeEtapa ?? '—'}
          pie={
            <Stack direction="row" spacing={1} sx={{ alignItems: 'center', flexWrap: 'wrap' }}>
              {tramoActual && (
                <Typography variant="body2" sx={{ color: GRIS }}>
                  {`Versión ${String(tramoActual.version)}`}
                </Typography>
              )}
              {actual?.situacion && <Etiqueta tono={actual.tono}>{actual.situacion}</Etiqueta>}
            </Stack>
          }
        />
      </Grid>
      <Grid size={{ xs: 12, sm: 6, lg: 3 }}>
        <Indicador
          titulo="Avance del recorrido"
          Icono={IconoAvance}
          tono="curso"
          valor={`${String(progreso.porcentaje)} %`}
          pie={
            <Typography variant="body2" sx={{ color: GRIS }}>
              {`Etapa ${String(progreso.actual)} de ${String(progreso.total)}`}
            </Typography>
          }
        >
          <LinearProgress
            variant="determinate"
            value={progreso.porcentaje}
            aria-label="Avance del recorrido"
            sx={{ mt: 1.5, height: 6, borderRadius: 3, bgcolor: TONOS.neutro.fondo }}
          />
        </Indicador>
      </Grid>
      <Grid size={{ xs: 12, sm: 6, lg: 3 }}>
        <Indicador
          titulo="Firmas"
          Icono={IconoFirma}
          tono={firmas && firmados === firmas.pasos.length ? 'bien' : 'curso'}
          valor={
            firmasSinCargar
              ? 'Sin cargar'
              : firmas
                ? `${String(firmados)} de ${String(firmas.pasos.length)}`
                : 'Sin firmas'
          }
          pie={
            <Typography variant="body2" sx={{ color: GRIS }}>
              {firmasSinCargar
                ? 'No se pudo cargar esta sección.'
                : enTurno
                  ? `En turno: F${String(enTurno.orden)} · ${enTurno.rotulo}`
                  : firmas
                    ? `Versión ${String(firmas.version)}`
                    : 'Todavía no hay documento en firma.'}
            </Typography>
          }
          lateral={
            firmas && !firmasSinCargar ? (
              <AnilloDeFirmas firmados={firmados} total={firmas.pasos.length} />
            ) : undefined
          }
        />
      </Grid>
      <Grid size={{ xs: 12, sm: 6, lg: 3 }}>
        <Indicador
          titulo="Tiempo del proceso"
          Icono={IconoTiempo}
          tono={tiempo.vencidos > 0 ? 'mal' : 'bien'}
          valor={dias(tiempo.dias)}
          pie={
            tiempo.vencidos > 0 ? (
              <Etiqueta tono="mal">
                {tiempo.vencidos === 1
                  ? '1 etapa fuera de plazo'
                  : `${String(tiempo.vencidos)} etapas fuera de plazo`}
              </Etiqueta>
            ) : (
              <Etiqueta tono="bien">Todas las etapas en plazo</Etiqueta>
            )
          }
        />
      </Grid>
    </Grid>
  );
}

/** El anillo de las firmas: decorativo, el número va en texto en la tarjeta. */
function AnilloDeFirmas({ firmados, total }: { firmados: number; total: number }) {
  return (
    <Box aria-hidden sx={{ width: 72, height: 72, my: -1 }}>
      <Gauge
        width={72}
        height={72}
        value={firmados}
        valueMax={Math.max(total, 1)}
        startAngle={0}
        endAngle={360}
        innerRadius="78%"
        text=""
        sx={{ '& .MuiGauge-valueArc': { fill: TONOS.bien.trazo } }}
      />
    </Box>
  );
}
