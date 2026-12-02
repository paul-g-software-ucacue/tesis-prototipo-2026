// El acuse de recibo en «Mi distributivo» (F21-H02, RF-51, C-06, D-123, contracts/spa.md): el
// estado del acuse de la versión mostrada y, si está pendiente, el botón para registrarlo, con una
// confirmación que dice que no es una aprobación y que no se deshace. El resultado se anuncia a los
// lectores de pantalla (FR-022).
import Box from '@mui/material/Box';
import Button from '@mui/material/Button';
import Dialog from '@mui/material/Dialog';
import DialogActions from '@mui/material/DialogActions';
import DialogContent from '@mui/material/DialogContent';
import DialogContentText from '@mui/material/DialogContentText';
import DialogTitle from '@mui/material/DialogTitle';
import Typography from '@mui/material/Typography';
import { useQueryClient } from '@tanstack/react-query';
import { useCallback, useId, useState } from 'react';
import { AvisoDeError } from '../../errores/AvisoDeError';
import { FalloDeApi, traducirError, type MensajeDeError } from '../../errores/traducir';
import { tienePermiso } from '../../sesion/permisos';
import { useSesionActual } from '../../sesion/useSesionActual';
import { registrarMiAcuse, useMiAcuse } from './consultas';

const YA_REGISTRADO = 'REPORTING_ACUSE_YA_REGISTRADO';

// La fecha y la hora en la zona de la institución, como «Reportes».
const MOMENTO = new Intl.DateTimeFormat('es-EC', {
  dateStyle: 'short',
  timeStyle: 'short',
  hourCycle: 'h23',
  timeZone: 'America/Guayaquil',
});

function fecha(momento: string): string {
  return MOMENTO.format(new Date(momento));
}

function codigoDe(fallo: unknown): string | undefined {
  if (!(fallo instanceof FalloDeApi) || typeof fallo.cuerpo !== 'object' || !fallo.cuerpo) {
    return undefined;
  }
  const { codigo } = fallo.cuerpo as { codigo?: unknown };
  return typeof codigo === 'string' ? codigo : undefined;
}

function Confirmacion({
  periodo,
  version,
  alCerrar,
  alTerminar,
}: {
  periodo: string;
  version: number;
  alCerrar: () => void;
  alTerminar: (anuncio: string) => Promise<void>;
}) {
  const [aviso, setAviso] = useState<MensajeDeError | null>(null);
  const [enviando, setEnviando] = useState(false);
  const idDelTitulo = useId();
  const idDelTexto = useId();
  // El foco va a «Cancelar» al abrirse: el acuse no se deshace.
  const enfocar = useCallback((boton: HTMLButtonElement | null) => {
    boton?.focus();
  }, []);

  const acusar = async () => {
    setAviso(null);
    setEnviando(true);
    try {
      await registrarMiAcuse(periodo);
      await alTerminar('Acuse registrado.');
    } catch (fallo) {
      if (codigoDe(fallo) === YA_REGISTRADO) {
        await alTerminar('Ya habías acusado recibo de esta versión.');
        return;
      }
      setAviso(traducirError(fallo));
      setEnviando(false);
    }
  };

  return (
    <Dialog
      open
      onClose={enviando ? undefined : alCerrar}
      aria-labelledby={idDelTitulo}
      aria-describedby={idDelTexto}
    >
      <DialogTitle id={idDelTitulo}>{`Acusar recibo de la versión ${String(version)}`}</DialogTitle>
      <DialogContent>
        <DialogContentText id={idDelTexto}>
          El acuse deja constancia de que conoces tu carga de esta versión. No es una aprobación y
          no se puede deshacer.
        </DialogContentText>
        {aviso && <AvisoDeError mensaje={aviso} />}
      </DialogContent>
      <DialogActions>
        <Button ref={enfocar} onClick={alCerrar} disabled={enviando}>
          Cancelar
        </Button>
        <Button variant="contained" disabled={enviando} onClick={() => void acusar()}>
          Acusar recibo
        </Button>
      </DialogActions>
    </Dialog>
  );
}

/** La sección «Acuse de recibo» del periodo elegido, cuando el docente tiene carga en él. */
export function AcuseDeRecibo({ periodo }: { periodo: string }) {
  const estado = useMiAcuse(periodo);
  const sesion = useSesionActual();
  const cliente = useQueryClient();
  const [confirmando, setConfirmando] = useState(false);
  const [anuncio, setAnuncio] = useState('');
  const idDelTitulo = useId();
  const acusa = tienePermiso(sesion.data?.permisos, 'MI_DISTRIBUTIVO', 'ESCRITURA');

  const terminar = async (texto: string) => {
    await cliente.invalidateQueries({ queryKey: ['mi-distributivo', periodo, 'acuse'] });
    setConfirmando(false);
    setAnuncio(texto);
  };

  let contenido = null;
  if (estado.error) {
    // Sin publicación, sin carga o sin docente: la pantalla ya lo dice arriba.
    const enLaPantalla =
      estado.error instanceof FalloDeApi && [404, 409].includes(estado.error.estado);
    contenido = enLaPantalla ? null : (
      <AvisoDeError mensaje={traducirError(estado.error)} gravedad="warning" />
    );
  } else if (estado.data) {
    const { version, acuse, anterior } = estado.data;
    contenido = acuse ? (
      <Typography>{`Acusaste recibo de la versión ${String(version)} el ${fecha(acuse.registradoEn)}.`}</Typography>
    ) : (
      <>
        <Typography>{`Todavía no acusaste recibo de la versión ${String(version)}.`}</Typography>
        {anterior && (
          <Typography>
            {`Acusaste la versión ${String(anterior.version)} el ${fecha(anterior.registradoEn)}.`}
          </Typography>
        )}
        {acusa && (
          <Button variant="contained" sx={{ mt: 1 }} onClick={() => setConfirmando(true)}>
            Acusar recibo
          </Button>
        )}
        {confirmando && (
          <Confirmacion
            periodo={periodo}
            version={version}
            alCerrar={() => setConfirmando(false)}
            alTerminar={terminar}
          />
        )}
      </>
    );
  }

  return (
    <Box component="section" aria-labelledby={idDelTitulo} sx={{ my: 2 }}>
      {(contenido !== null || anuncio !== '') && (
        <Typography id={idDelTitulo} component="h2" variant="h6">
          Acuse de recibo
        </Typography>
      )}
      {contenido}
      <Typography role="status" aria-live="polite" sx={{ mt: 1 }}>
        {anuncio}
      </Typography>
    </Box>
  );
}
