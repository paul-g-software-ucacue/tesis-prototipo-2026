// La pestaña «Tablero» del Dashboard (RF-49, D-131, D-132, D-133, D-134): el avance de cada carrera y el
// recorrido del periodo por las etapas, filtrados por periodo, unidad y carrera. El periodo consulta
// de nuevo; la unidad y la carrera filtran lo que ya llegó (research §6), y cambian los indicadores
// y los gráficos del avance. Los tres quedan en la dirección (FR-012). Solo lectura: el servidor lo
// arma con los datos de sus dueños, y una sección que no se pudo leer se dice sin esconder las
// demás. Al estilo de macOS: fondo blanco, la letra del sistema y los filtros al centro. Las
// métricas van en tres pestañas, «Avance por carrera», «Carga docente» y «Etapas y aprobaciones»,
// para que el inicio no sea tan largo; la elegida queda en la dirección (`?vista=carga`).
import Alert from '@mui/material/Alert';
import Box from '@mui/material/Box';
import Button from '@mui/material/Button';
import Chip from '@mui/material/Chip';
import Paper from '@mui/material/Paper';
import Stack from '@mui/material/Stack';
import Tab from '@mui/material/Tab';
import Tabs from '@mui/material/Tabs';
import TextField from '@mui/material/TextField';
import Typography from '@mui/material/Typography';
import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router';
import { AvisoDeError } from '../../errores/AvisoDeError';
import { traducirError } from '../../errores/traducir';
import { useTitulo } from '../../navegacion/useTitulo';
import { SELECCION } from '../comun/formulario';
import { PestanasDelDashboard } from '../estado-del-periodo/PestanasDelDashboard';
import { usePeriodos } from '../periodos/consultas';
import { NOMBRE_DEL_ESTADO } from '../periodos/estados';
import { usePeriodoDelDashboard } from '../estado-del-periodo/periodoDelDashboard';
import { AvancePorCarrera } from './AvancePorCarrera';
import { CargaDocente } from './CargaDocente';
import { useAvance, useCarga, useRecorrido, type CarreraDelRecorrido } from './consultas';
import { EtapasYAprobaciones } from './EtapasYAprobaciones';
import { hora } from './textos';
import { GRIS, LETRA } from './tonos';

type Vista = 'avance' | 'carga' | 'etapas';

// El título de cada pestaña, para el lector de pantalla: a la vista ya está en la pestaña.
const OCULTO = {
  border: 0,
  clip: 'rect(0 0 0 0)',
  height: '1px',
  margin: '-1px',
  overflow: 'hidden',
  padding: 0,
  position: 'absolute',
  whiteSpace: 'nowrap',
  width: '1px',
} as const;

const VISTAS: readonly { valor: Vista; nombre: string }[] = [
  { valor: 'avance', nombre: 'Avance por carrera' },
  { valor: 'carga', nombre: 'Carga docente' },
  { valor: 'etapas', nombre: 'Etapas y aprobaciones' },
];

interface Unidad {
  codigo: string;
  nombre: string;
}

function unidadesDe(carreras: readonly CarreraDelRecorrido[]): Unidad[] {
  const porCodigo = new Map<string, string>();
  for (const carrera of carreras) {
    if (carrera.sede) {
      porCodigo.set(carrera.sede, carrera.nombreDeSede ?? carrera.sede);
    }
  }
  return [...porCodigo]
    .map(([codigo, nombre]) => ({ codigo, nombre }))
    .sort((una, otra) => una.nombre.localeCompare(otra.nombre, 'es'));
}

export default function Tablero() {
  useTitulo('Tablero');
  const periodos = usePeriodos();
  const [periodo, elegirPeriodo] = usePeriodoDelDashboard(periodos.data);
  const [parametros, setParametros] = useSearchParams();
  const recorrido = useRecorrido(periodo);
  const avance = useAvance(periodo);
  const carga = useCarga(periodo);
  const [anuncio, setAnuncio] = useState('');
  const datos = recorrido.data;

  const todas = [...(datos?.carreras ?? [])].sort((una, otra) =>
    una.nombre.localeCompare(otra.nombre, 'es'),
  );
  const unidades = unidadesDe(todas);
  // Una unidad o una carrera que no existe en el periodo se ignora (research §6).
  const pedidaUnidad = parametros.get('unidad');
  const unidad = unidades.find((una) => una.codigo === pedidaUnidad);
  const deLaUnidad = unidad ? todas.filter((carrera) => carrera.sede === unidad.codigo) : todas;
  const pedidaCarrera = parametros.get('carrera');
  const carrera = deLaUnidad.find((una) => una.codigo === pedidaCarrera);
  const visibles = carrera ? [carrera] : deLaUnidad;

  // La pestaña de métricas: el avance por omisión, sin ponerlo en la dirección (D-133).
  const pedidaVista = parametros.get('vista');
  const vista: Vista =
    VISTAS.find((una) => una.valor === pedidaVista && una.valor !== 'avance')?.valor ?? 'avance';

  const filtrar = (cambios: {
    unidad?: string | null;
    carrera?: string | null;
    vista?: string | null;
  }) => {
    setParametros(
      (antes) => {
        const nuevos = new URLSearchParams(antes);
        if (periodo) {
          nuevos.set('periodo', periodo);
        }
        for (const [clave, valor] of Object.entries(cambios)) {
          if (valor) {
            nuevos.set(clave, valor);
          } else {
            nuevos.delete(clave);
          }
        }
        return nuevos;
      },
      { replace: true },
    );
  };

  // Una unidad o una carrera que no existe en el periodo se quita de la dirección (research §6).
  const sobraUnidad = Boolean(datos?.creado && pedidaUnidad && !unidad);
  const sobraCarrera = Boolean(datos?.creado && pedidaCarrera && !carrera);
  useEffect(() => {
    if (sobraUnidad || sobraCarrera) {
      setParametros(
        (antes) => {
          const nuevos = new URLSearchParams(antes);
          if (sobraUnidad) {
            nuevos.delete('unidad');
          }
          if (sobraCarrera) {
            nuevos.delete('carrera');
          }
          return nuevos;
        },
        { replace: true },
      );
    }
  }, [sobraUnidad, sobraCarrera, setParametros]);

  const actualizar = async () => {
    setAnuncio('');
    const [resultado, delAvance, deLaCarga] = await Promise.all([
      recorrido.refetch(),
      avance.refetch(),
      carga.refetch(),
    ]);
    if (resultado.isSuccess && delAvance.isSuccess && deLaCarga.isSuccess) {
      setAnuncio('Tablero actualizado');
    }
  };

  const alcance = carrera
    ? `Solo ${carrera.nombre}`
    : unidad
      ? `${unidad.nombre} · ${String(visibles.length)} carreras`
      : `Todas las carreras · ${String(visibles.length)}`;

  return (
    <Box
      sx={{
        fontFamily: LETRA,
        '& .MuiTypography-root, & .MuiButtonBase-root, & .MuiInputBase-root, & .MuiFormLabel-root, & .MuiChip-root, & .MuiTableCell-root, & .MuiAlert-root, & text':
          { fontFamily: 'inherit' },
      }}
    >
      <PestanasDelDashboard periodo={periodo} />
      <Typography
        component="h1"
        sx={{ fontSize: 30, fontWeight: 700, letterSpacing: '-0.02em', mt: 1, mb: 1 }}
      >
        Tablero
      </Typography>
      {periodos.error && <AvisoDeError mensaje={traducirError(periodos.error)} />}
      {periodos.data?.length === 0 && (
        <Alert severity="info" role="status" sx={{ my: 2 }}>
          Todavía no hay periodos académicos.
        </Alert>
      )}
      {periodos.data && periodos.data.length > 0 && (
        <Stack sx={{ alignItems: 'center' }}>
          <Paper
            elevation={0}
            role="group"
            aria-label="Filtros del tablero"
            sx={{
              display: 'flex',
              flexDirection: { xs: 'column', md: 'row' },
              gap: 1.5,
              p: 1.25,
              borderRadius: { xs: 4, md: 999 },
              bgcolor: '#F5F5F7',
              '& .MuiInputBase-root': { bgcolor: '#fff', borderRadius: 999 },
              '& .MuiOutlinedInput-notchedOutline': { borderColor: 'rgba(0, 0, 0, 0.08)' },
            }}
          >
            <TextField
              select
              size="small"
              label="Periodo"
              value={periodo ?? ''}
              onChange={(evento) => {
                setAnuncio('');
                elegirPeriodo(evento.target.value);
              }}
              slotProps={SELECCION}
              sx={{ minWidth: 220 }}
            >
              {periodos.data.map((uno) => (
                <option key={uno.codigo} value={uno.codigo}>
                  {`${uno.codigo} · ${NOMBRE_DEL_ESTADO[uno.estado]}`}
                </option>
              ))}
            </TextField>
            {datos?.creado && (
              <>
                <TextField
                  select
                  size="small"
                  label="Unidad"
                  value={unidad?.codigo ?? ''}
                  onChange={(evento) => {
                    filtrar({ unidad: evento.target.value, carrera: null });
                  }}
                  slotProps={SELECCION}
                  sx={{ minWidth: 220 }}
                >
                  <option value="">Todas</option>
                  {unidades.map((una) => (
                    <option key={una.codigo} value={una.codigo}>
                      {una.nombre}
                    </option>
                  ))}
                </TextField>
                <TextField
                  select
                  size="small"
                  label="Carrera"
                  value={carrera?.codigo ?? ''}
                  onChange={(evento) => {
                    filtrar({ carrera: evento.target.value });
                  }}
                  slotProps={SELECCION}
                  sx={{ minWidth: 260 }}
                >
                  <option value="">Todas</option>
                  {deLaUnidad.map((una) => (
                    <option key={una.codigo} value={una.codigo}>
                      {una.nombre}
                    </option>
                  ))}
                </TextField>
              </>
            )}
          </Paper>
          <Stack
            direction="row"
            spacing={1.5}
            sx={{ alignItems: 'center', justifyContent: 'center', flexWrap: 'wrap', my: 1.5 }}
          >
            {(unidad ?? carrera) && (
              <Stack direction="row" spacing={1} aria-label="Filtros aplicados">
                {unidad && (
                  <Chip
                    size="small"
                    label={`Unidad: ${unidad.nombre}`}
                    onDelete={() => {
                      filtrar({ unidad: null, carrera: null });
                    }}
                  />
                )}
                {carrera && (
                  <Chip
                    size="small"
                    label={`Carrera: ${carrera.nombre}`}
                    onDelete={() => {
                      filtrar({ carrera: null });
                    }}
                  />
                )}
              </Stack>
            )}
            {periodo && datos && (
              <Typography sx={{ fontSize: 13, color: GRIS }}>
                {`Consultado a las ${hora(datos.consultadoEn)}`}
              </Typography>
            )}
            {periodo && (
              <Button
                size="small"
                variant="outlined"
                disabled={recorrido.isFetching || avance.isFetching || carga.isFetching}
                onClick={() => void actualizar()}
                sx={{ borderRadius: 999, textTransform: 'none' }}
              >
                Actualizar
              </Button>
            )}
          </Stack>
        </Stack>
      )}
      <Typography
        role="status"
        aria-live="polite"
        sx={anuncio ? { my: 1, textAlign: 'center' } : { display: 'contents' }}
      >
        {anuncio}
      </Typography>
      {recorrido.error && <AvisoDeError mensaje={traducirError(recorrido.error)} />}
      {datos && !datos.creado && (
        <Alert severity="info" role="status" sx={{ my: 2 }}>
          Este periodo todavía no tiene distributivo.
        </Alert>
      )}
      {datos?.creado && (
        <>
          <Stack sx={{ alignItems: 'center', mt: 2, mb: 2.5 }}>
            <Tabs
              value={vista}
              onChange={(_evento, nueva: Vista) => {
                filtrar({ vista: nueva === 'avance' ? null : nueva });
              }}
              aria-label="Métricas del tablero"
              sx={{
                minHeight: 0,
                p: 0.5,
                borderRadius: 999,
                bgcolor: '#F5F5F7',
                '& .MuiTabs-indicator': { display: 'none' },
                '& .MuiTab-root': {
                  minHeight: 0,
                  py: 0.75,
                  px: 2.5,
                  borderRadius: 999,
                  textTransform: 'none',
                  fontSize: 14,
                  fontWeight: 500,
                  color: GRIS,
                },
                '& .MuiTab-root.Mui-selected': {
                  color: '#1D1D1F',
                  bgcolor: '#fff',
                  boxShadow: '0 1px 3px rgba(0, 0, 0, 0.12)',
                },
              }}
            >
              {VISTAS.map((una) => (
                <Tab
                  key={una.valor}
                  value={una.valor}
                  label={una.nombre}
                  id={`pestana-${una.valor}`}
                  aria-controls={`panel-${una.valor}`}
                />
              ))}
            </Tabs>
            {vista !== 'etapas' && (
              <Typography sx={{ fontSize: 13, color: GRIS, mt: 1 }}>{alcance}</Typography>
            )}
          </Stack>
          {vista === 'avance' && (
            <Box role="tabpanel" id="panel-avance" aria-labelledby="pestana-avance">
              <Typography component="h2" sx={OCULTO}>
                Avance por carrera
              </Typography>
              {avance.error && <AvisoDeError mensaje={traducirError(avance.error)} />}
              {avance.data?.creado && (
                <AvancePorCarrera
                  recorrido={datos}
                  avance={avance.data}
                  carreras={visibles}
                  sinFiltros={!unidad && !carrera}
                />
              )}
            </Box>
          )}
          {vista === 'carga' && (
            <Box role="tabpanel" id="panel-carga" aria-labelledby="pestana-carga">
              <Typography component="h2" sx={OCULTO}>
                Carga docente
              </Typography>
              {carga.error && <AvisoDeError mensaje={traducirError(carga.error)} />}
              {carga.data?.creado && (
                <CargaDocente
                  carga={carga.data}
                  carreras={visibles}
                  sinFiltros={!unidad && !carrera}
                />
              )}
            </Box>
          )}
          {vista === 'etapas' && (
            <Box role="tabpanel" id="panel-etapas" aria-labelledby="pestana-etapas">
              <Typography component="h2" sx={OCULTO}>
                Etapas y aprobaciones
              </Typography>
              <EtapasYAprobaciones recorrido={datos} carreras={visibles} />
            </Box>
          )}
        </>
      )}
    </Box>
  );
}
