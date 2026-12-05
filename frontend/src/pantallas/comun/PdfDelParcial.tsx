// El PDF del parcial en la tarjeta del flujo (F09-H01, D-126, contracts/spa.md). En la fila del
// parcial propio, su estado: sin PDF, generándose, generado con su huella y «Descargar el PDF», o
// «El PDF no se pudo generar» con el motivo y, con la acción, «Generar el PDF»; y los envíos
// anteriores en un desplegable. En la fila de cada carrera del consolidado, la descarga del último.
import Alert from '@mui/material/Alert';
import AlertTitle from '@mui/material/AlertTitle';
import Box from '@mui/material/Box';
import Button from '@mui/material/Button';
import Typography from '@mui/material/Typography';
import { useQueryClient } from '@tanstack/react-query';
import { useId, useState } from 'react';
import { AvisoDeError } from '../../errores/AvisoDeError';
import { traducirError, type MensajeDeError } from '../../errores/traducir';
import type { ParcialDelFlujo } from './flujo';
import { HuellaCopiable } from './HuellaCopiable';
import {
  CLAVE_PDFS_DEL_PARCIAL,
  descargarPdfDelParcial,
  generarPdfDelParcial,
  ultimoDe,
  type PdfDelParcial as Pdf,
} from './pdfDelParcial';

const MOMENTO = new Intl.DateTimeFormat('es-EC', {
  dateStyle: 'long',
  timeStyle: 'short',
  hourCycle: 'h23',
  timeZone: 'America/Guayaquil',
});

// La huella abreviada del parcial, como en la constancia.
const LARGO_DEL_HASH = 12;

function enviadoEl(pdf: Pdf) {
  return MOMENTO.format(new Date(pdf.enviadoEn));
}

function estadoEnTexto(pdf: Pdf) {
  switch (pdf.estado) {
    case 'GENERADA':
      return 'PDF generado';
    case 'FALLIDA':
      return 'El PDF no se pudo generar';
    default:
      return 'Generando el PDF';
  }
}

/** Descarga un PDF y muestra el error, si lo hay. */
function useDescarga(periodo: string) {
  const [aviso, setAviso] = useState<MensajeDeError | null>(null);
  const [descargando, setDescargando] = useState(false);
  const descargar = async (pdf: Pdf) => {
    setAviso(null);
    setDescargando(true);
    try {
      await descargarPdfDelParcial(periodo, pdf);
    } catch (fallo) {
      setAviso(traducirError(fallo));
    } finally {
      setDescargando(false);
    }
  };
  return { aviso, descargando, descargar };
}

/** Los envíos anteriores de la carrera, del más reciente al más viejo, en un desplegable. */
function EnviosAnteriores({ periodo, anteriores }: { periodo: string; anteriores: Pdf[] }) {
  const [abierta, setAbierta] = useState(false);
  const idDeLaLista = useId();
  const { aviso, descargando, descargar } = useDescarga(periodo);
  return (
    <Box sx={{ mt: 1 }}>
      <Button
        size="small"
        aria-expanded={abierta}
        aria-controls={idDeLaLista}
        onClick={() => setAbierta(!abierta)}
      >
        {`Envíos anteriores (${String(anteriores.length)})`}
      </Button>
      {abierta && (
        <Box component="ul" id={idDeLaLista} sx={{ m: 0, pl: 3 }}>
          {anteriores.map((pdf) => (
            <Typography component="li" variant="body2" key={pdf.envio}>
              {`Enviado el ${enviadoEl(pdf)} · versión ${String(pdf.version)} · hash ${pdf.hashParcial.slice(0, LARGO_DEL_HASH)}… · ${estadoEnTexto(pdf)}`}
              {pdf.estado === 'GENERADA' && (
                <Button
                  size="small"
                  sx={{ ml: 1 }}
                  disabled={descargando}
                  aria-label={`Descargar el PDF del envío del ${enviadoEl(pdf)}`}
                  onClick={() => void descargar(pdf)}
                >
                  Descargar el PDF
                </Button>
              )}
            </Typography>
          ))}
        </Box>
      )}
      {aviso && <AvisoDeError mensaje={aviso} />}
    </Box>
  );
}

/**
 * El PDF del parcial propio, en su fila de la tarjeta del flujo.
 *
 * @param periodo el periodo
 * @param parcial el parcial, con su último envío
 * @param envios los envíos de su carrera en la lista de Firma, del más reciente al más viejo
 */
export function PdfDelParcial({
  periodo,
  parcial,
  envios,
}: {
  periodo: string;
  parcial: ParcialDelFlujo;
  envios: readonly Pdf[];
}) {
  const consultas = useQueryClient();
  const { aviso, descargando, descargar } = useDescarga(periodo);
  const [avisoDelReintento, setAvisoDelReintento] = useState<MensajeDeError | null>(null);
  const [generando, setGenerando] = useState(false);
  const { ultimoEnvio } = parcial;
  if (!ultimoEnvio) {
    return null;
  }
  const ultimo = ultimoDe(parcial, envios);
  const anteriores = envios.filter((uno) => uno.envio !== ultimoEnvio.id);

  const generar = async (pdf: Pdf) => {
    setAvisoDelReintento(null);
    setGenerando(true);
    try {
      await generarPdfDelParcial(periodo, pdf.envio);
    } catch (fallo) {
      setAvisoDelReintento(traducirError(fallo));
    } finally {
      await consultas.invalidateQueries({ queryKey: CLAVE_PDFS_DEL_PARCIAL });
      setGenerando(false);
    }
  };

  return (
    <Box sx={{ mt: 0.5, mb: 1 }}>
      <Box role="status">
        {!ultimoEnvio.conPdf && 'Este envío no tiene PDF.'}
        {ultimoEnvio.conPdf &&
          (!ultimo || ultimo.estado === 'EN_CURSO') &&
          'Se está generando el PDF del parcial.'}
        {ultimo?.estado === 'GENERADA' &&
          `PDF del parcial: versión ${String(ultimo.version)}, enviado el ${enviadoEl(ultimo)}.`}
      </Box>
      {ultimo?.estado === 'GENERADA' && ultimo.sha256 && (
        <Box sx={{ pl: 1, borderLeft: 3, borderColor: 'success.main' }}>
          <HuellaCopiable etiqueta="Huella del PDF" hash={ultimo.sha256} />
          <Button
            variant="outlined"
            size="small"
            disabled={descargando}
            aria-label={`Descargar el PDF del envío del ${enviadoEl(ultimo)}`}
            onClick={() => void descargar(ultimo)}
          >
            Descargar el PDF
          </Button>
        </Box>
      )}
      {ultimo?.estado === 'FALLIDA' && (
        <Alert severity="error" role="alert" sx={{ mt: 1 }}>
          <AlertTitle>El PDF no se pudo generar</AlertTitle>
          {ultimo.motivo}
          {ultimo.acciones.includes('GENERAR') && (
            <Box sx={{ mt: 1 }}>
              <Button
                variant="contained"
                size="small"
                disabled={generando}
                onClick={() => void generar(ultimo)}
              >
                Generar el PDF
              </Button>
            </Box>
          )}
        </Alert>
      )}
      {avisoDelReintento && (
        <AvisoDeError mensaje={avisoDelReintento}>
          {avisoDelReintento.detalles.map((detalle) => (
            <Typography variant="body2" key={detalle.campo + detalle.descripcion}>
              {detalle.descripcion}
            </Typography>
          ))}
        </AvisoDeError>
      )}
      {aviso && <AvisoDeError mensaje={aviso} />}
      {anteriores.length > 0 && <EnviosAnteriores periodo={periodo} anteriores={anteriores} />}
    </Box>
  );
}

/**
 * El PDF del último envío de una carrera, en su fila del consolidado (FR-015, aclaración 5): con
 * el PDF generado, «Descargar el PDF del parcial de {carrera}»; si no, su estado en texto.
 *
 * @param nombre el nombre de la carrera, para el botón
 */
export function PdfDeLaCarrera({
  periodo,
  parcial,
  envios,
  nombre,
}: {
  periodo: string;
  parcial: ParcialDelFlujo;
  envios: readonly Pdf[];
  nombre: string;
}) {
  const { aviso, descargando, descargar } = useDescarga(periodo);
  const ultimo = ultimoDe(parcial, envios);
  if (!ultimo) {
    return null;
  }
  return (
    <Box sx={{ mt: 0.5 }}>
      {ultimo.estado === 'GENERADA' ? (
        <Button
          variant="outlined"
          size="small"
          disabled={descargando}
          onClick={() => void descargar(ultimo)}
        >
          {`Descargar el PDF del parcial de ${nombre}`}
        </Button>
      ) : (
        <Box role="status">
          {ultimo.estado === 'FALLIDA'
            ? 'PDF del parcial: no se pudo generar'
            : 'PDF del parcial: generándose'}
        </Box>
      )}
      {aviso && <AvisoDeError mensaje={aviso} />}
    </Box>
  );
}
