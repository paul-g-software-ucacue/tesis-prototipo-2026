// La barra de progreso de las etapas (D-132): arriba, una barra partida en las etapas activas del
// periodo (hechas, la actual y las que faltan); debajo, cada etapa con sus días frente a su plazo.
// El estado de cada una va en texto; los colores lo acompañan (FR-009).
import Box from '@mui/material/Box';
import LinearProgress from '@mui/material/LinearProgress';
import Stack from '@mui/material/Stack';
import Typography from '@mui/material/Typography';
import { Etiqueta } from './Etiqueta';
import { TONOS } from './tonos';
import { IconoHecho } from './iconos';
import { diasFrenteAlPlazo, usoDelPlazo, type ResumenDeEtapa } from './resumen';

const NOMBRE_DEL_ESTADO = { HECHA: 'Hecha', EN_CURSO: 'En curso', PENDIENTE: 'Pendiente' };

function Marca({ etapa, numero }: { etapa: ResumenDeEtapa; numero: number }) {
  const colores = TONOS[etapa.tono];
  const llena = etapa.estado !== 'PENDIENTE';
  return (
    <Box
      aria-hidden
      sx={{
        flex: 'none',
        width: 32,
        height: 32,
        borderRadius: '50%',
        display: 'grid',
        placeItems: 'center',
        fontSize: '0.8rem',
        fontWeight: 600,
        border: 2,
        borderColor: llena ? colores.texto : colores.trazo,
        color: llena ? '#fff' : colores.texto,
        bgcolor: llena ? colores.texto : '#fff',
        boxShadow: etapa.estado === 'EN_CURSO' ? `0 0 0 4px ${colores.fondo}` : 'none',
      }}
    >
      {etapa.estado === 'HECHA' ? <IconoHecho sx={{ fontSize: 18 }} /> : numero}
    </Box>
  );
}

export function ProgresoDeEtapas({ etapas }: { etapas: readonly ResumenDeEtapa[] }) {
  if (etapas.length === 0) {
    return <Typography color="text.secondary">El periodo no tiene etapas activas.</Typography>;
  }
  return (
    <>
      <Stack direction="row" spacing={0.5} aria-hidden sx={{ mb: 2.5 }}>
        {etapas.map((etapa) => (
          <Box
            key={etapa.etapa}
            sx={{
              flex: 1,
              height: 10,
              borderRadius: 5,
              bgcolor: etapa.estado === 'PENDIENTE' ? TONOS.neutro.fondo : TONOS[etapa.tono].trazo,
              backgroundImage:
                etapa.estado === 'EN_CURSO'
                  ? 'repeating-linear-gradient(45deg, rgba(255,255,255,.35) 0 6px, transparent 6px 12px)'
                  : 'none',
            }}
          />
        ))}
      </Stack>
      <Box component="ol" aria-label="Etapas del periodo" sx={{ listStyle: 'none', m: 0, p: 0 }}>
        {etapas.map((etapa, indice) => {
          const texto = diasFrenteAlPlazo(etapa);
          return (
            <Box
              component="li"
              key={etapa.etapa}
              sx={{ display: 'flex', gap: 1.5, alignItems: 'center', py: 1 }}
            >
              <Marca etapa={etapa} numero={indice + 1} />
              <Box sx={{ flex: 1, minWidth: 0 }}>
                <Stack
                  direction="row"
                  spacing={1}
                  sx={{ alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap' }}
                >
                  <Typography
                    variant="body2"
                    sx={{ fontWeight: etapa.estado === 'EN_CURSO' ? 600 : 400 }}
                  >
                    {etapa.nombre}
                  </Typography>
                  <Stack direction="row" spacing={1} sx={{ alignItems: 'center' }}>
                    <Typography variant="caption" color="text.secondary">
                      {texto}
                    </Typography>
                    <Etiqueta tono={etapa.tono}>
                      {etapa.situacion ?? NOMBRE_DEL_ESTADO[etapa.estado]}
                    </Etiqueta>
                  </Stack>
                </Stack>
                <LinearProgress
                  variant="determinate"
                  value={usoDelPlazo(etapa)}
                  aria-label={`${etapa.nombre}: ${NOMBRE_DEL_ESTADO[etapa.estado]}, ${texto}`}
                  sx={{
                    mt: 0.75,
                    height: 6,
                    borderRadius: 3,
                    bgcolor: TONOS.neutro.fondo,
                    '& .MuiLinearProgress-bar': {
                      borderRadius: 3,
                      bgcolor: TONOS[etapa.tono].trazo,
                    },
                  }}
                />
              </Box>
            </Box>
          );
        })}
      </Box>
    </>
  );
}
