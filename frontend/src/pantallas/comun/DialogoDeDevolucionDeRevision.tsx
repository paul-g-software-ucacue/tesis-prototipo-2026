// Devolver el consolidado desde la revisión (F11-H02, D-129, contracts/spa.md): el Vicerrector
// escribe qué hay que corregir y confirma. El diálogo dice qué pasará, enfoca «Cancelar» al abrirse
// y no envía una observación de menos de 10 caracteres. El error de la observación va junto al
// campo; los demás, en el diálogo, como al aprobar.
import Button from '@mui/material/Button';
import Dialog from '@mui/material/Dialog';
import DialogActions from '@mui/material/DialogActions';
import DialogContent from '@mui/material/DialogContent';
import DialogContentText from '@mui/material/DialogContentText';
import DialogTitle from '@mui/material/DialogTitle';
import TextField from '@mui/material/TextField';
import { useCallback, useId, useState } from 'react';
import { AvisoDeError } from '../../errores/AvisoDeError';
import { traducirError, type MensajeDeError } from '../../errores/traducir';
import { devolverDesdeLaRevision } from './flujo';

const MINIMO = 10;
const MAXIMO = 500;
const AYUDA = 'Escribe qué hay que corregir, de 10 a 500 caracteres.';

/** @param alDevolver se llama después de devolver, para recargar */
export function DialogoDeDevolucionDeRevision({
  periodo,
  alCerrar,
  alDevolver,
}: {
  periodo: string;
  alCerrar: () => void;
  alDevolver: () => Promise<void>;
}) {
  const [observacion, setObservacion] = useState('');
  const [tocado, setTocado] = useState(false);
  const [aviso, setAviso] = useState<MensajeDeError | null>(null);
  const [enviando, setEnviando] = useState(false);
  const idDelTitulo = useId();
  const idDelTexto = useId();
  // Al montarse, el foco va a «Cancelar»: la trampa de foco del diálogo lo deja ahí.
  const enfocar = useCallback((boton: HTMLButtonElement | null) => {
    boton?.focus();
  }, []);
  const limpio = observacion.trim();
  const valido = limpio.length >= MINIMO && limpio.length <= MAXIMO;
  // El 400 del servidor trae el detalle del campo: va junto a él, no en el aviso.
  const delCampo = aviso?.detalles.find((detalle) => detalle.campo === 'observacion');
  const conError = (tocado && !valido) || Boolean(delCampo);

  const devolver = async () => {
    setAviso(null);
    setEnviando(true);
    try {
      await devolverDesdeLaRevision(periodo, limpio);
      await alDevolver();
    } catch (fallo) {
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
      fullWidth
    >
      <DialogTitle id={idDelTitulo}>Devolver a consolidación</DialogTitle>
      <DialogContent>
        <DialogContentText id={idDelTexto} sx={{ mb: 2 }}>
          El distributivo vuelve a consolidación con la misma versión y sus ajustes. Quien consolida
          recibe la observación, corrige y lo envía otra vez a revisión.
        </DialogContentText>
        <TextField
          label="Observación"
          value={observacion}
          onChange={(evento) => {
            setTocado(true);
            setAviso(null);
            setObservacion(evento.target.value);
          }}
          multiline
          minRows={3}
          required
          fullWidth
          disabled={enviando}
          error={conError}
          helperText={`${conError ? `${delCampo?.descripcion ?? AYUDA} ` : ''}${String(observacion.length)} de ${String(MAXIMO)} caracteres.`}
          slotProps={{ htmlInput: { maxLength: MAXIMO } }}
        />
        {aviso && !delCampo && <AvisoDeError mensaje={aviso} />}
      </DialogContent>
      <DialogActions>
        <Button ref={enfocar} onClick={alCerrar} disabled={enviando}>
          Cancelar
        </Button>
        <Button variant="contained" disabled={enviando || !valido} onClick={() => void devolver()}>
          Devolver
        </Button>
      </DialogActions>
    </Dialog>
  );
}
