// El árbol de firmas (D-132): de cada versión que llegó a firma cuelga su cadena, F1, F2, F3, con
// quién firmó y cuándo, quién está en turno y qué falta. Una versión anulada o rechazada lo dice.
import Box from '@mui/material/Box';
import Stack from '@mui/material/Stack';
import Typography from '@mui/material/Typography';
import type { FirmasDeVersion, PasoDeFirma } from './consultas';
import { Etiqueta } from './Etiqueta';
import { TONOS, type Tono } from './tonos';
import { IconoHecho } from './iconos';
import { diaYMes } from './textos';

const DEL_PASO: Record<PasoDeFirma['estado'], { texto: string; tono: Tono }> = {
  FIRMADO: { texto: 'Firmado', tono: 'bien' },
  EN_TURNO: { texto: 'En turno', tono: 'curso' },
  PENDIENTE: { texto: 'Pendiente', tono: 'neutro' },
  RECHAZADO: { texto: 'Rechazado', tono: 'mal' },
};

function estadoDeLaVersion(firmas: FirmasDeVersion): { texto: string; tono: Tono } {
  if (firmas.anulada) {
    return { texto: 'Firmas anuladas', tono: 'neutro' };
  }
  if (firmas.rechazada) {
    return { texto: 'Rechazada', tono: 'mal' };
  }
  return firmas.pasos.every((paso) => paso.estado === 'FIRMADO')
    ? { texto: 'Firmada', tono: 'bien' }
    : { texto: 'En firma', tono: 'curso' };
}

function Paso({ paso, ultimo }: { paso: PasoDeFirma; ultimo: boolean }) {
  const { texto, tono } = DEL_PASO[paso.estado];
  const colores = TONOS[tono];
  const lleno = paso.estado === 'FIRMADO' || paso.estado === 'RECHAZADO';
  return (
    <Box
      component="li"
      sx={{ display: 'flex', gap: 1.5, position: 'relative', pb: ultimo ? 0 : 2 }}
    >
      {!ultimo && (
        <Box
          aria-hidden
          sx={{
            position: 'absolute',
            left: 17,
            top: 36,
            bottom: 0,
            width: 2,
            bgcolor: paso.estado === 'FIRMADO' ? TONOS.bien.trazo : 'divider',
          }}
        />
      )}
      <Box
        aria-hidden
        sx={{
          flex: 'none',
          width: 36,
          height: 36,
          borderRadius: '50%',
          display: 'grid',
          placeItems: 'center',
          fontWeight: 600,
          fontSize: '0.8rem',
          border: 2,
          borderColor: lleno ? colores.texto : colores.trazo,
          color: lleno ? '#fff' : colores.texto,
          bgcolor: lleno ? colores.texto : '#fff',
          boxShadow: paso.estado === 'EN_TURNO' ? `0 0 0 4px ${colores.fondo}` : 'none',
        }}
      >
        {paso.estado === 'FIRMADO' ? (
          <IconoHecho sx={{ fontSize: 18 }} />
        ) : (
          `F${String(paso.orden)}`
        )}
      </Box>
      <Box sx={{ minWidth: 0, pt: 0.25 }}>
        <Typography variant="body2" sx={{ fontWeight: 600 }}>
          {`F${String(paso.orden)} · ${paso.rotulo}`}
        </Typography>
        <Typography variant="body2" color="text.secondary">
          {paso.firmante ?? 'Firmante por designar'}
        </Typography>
        <Stack direction="row" spacing={1} sx={{ alignItems: 'center', mt: 0.5 }}>
          <Etiqueta tono={tono}>{texto}</Etiqueta>
          {paso.firmadoEn && (
            <Typography variant="caption" color="text.secondary">
              {`el ${diaYMes(paso.firmadoEn)}`}
            </Typography>
          )}
        </Stack>
      </Box>
    </Box>
  );
}

export function ArbolDeFirmas({
  firmas,
  sinCargar,
}: {
  firmas: readonly FirmasDeVersion[];
  sinCargar: boolean;
}) {
  if (sinCargar) {
    return (
      <Typography color="text.secondary">
        No se pudo cargar esta sección. Intenta actualizar.
      </Typography>
    );
  }
  if (firmas.length === 0) {
    return <Typography color="text.secondary">Todavía no hay documento en firma.</Typography>;
  }
  const porVersion = [...firmas].sort((una, otra) => otra.version - una.version);
  return (
    <Stack spacing={2.5}>
      {porVersion.map((version) => {
        const estado = estadoDeLaVersion(version);
        return (
          <Box key={version.version} sx={{ opacity: version.anulada ? 0.7 : 1 }}>
            <Stack direction="row" spacing={1} sx={{ alignItems: 'center', mb: 1.5 }}>
              <Typography component="h4" variant="body1" sx={{ fontWeight: 600 }}>
                {`Versión ${String(version.version)}`}
              </Typography>
              <Etiqueta tono={estado.tono}>{estado.texto}</Etiqueta>
            </Stack>
            <Box
              component="ol"
              aria-label={`Firmas de la versión ${String(version.version)}`}
              sx={{ listStyle: 'none', m: 0, p: 0, pl: 1 }}
            >
              {version.pasos.map((paso, indice) => (
                <Paso key={paso.orden} paso={paso} ultimo={indice === version.pasos.length - 1} />
              ))}
            </Box>
          </Box>
        );
      })}
    </Stack>
  );
}
