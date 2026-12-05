// El motivo de un ajuste del Vicerrector (F11-H01, D-127): su etiqueta, su ayuda y su error, con
// el mismo criterio que el servidor. El error del servidor sobre el motivo también va aquí.
import TextField from '@mui/material/TextField';
import { useId } from 'react';
import type { MensajeDeError } from '../../errores/traducir';
import { AYUDA_DEL_MOTIVO, MOTIVO_MAXIMO } from './ajustes';
import { detalleDe } from './formulario';

export function CampoDeMotivo({
  valor,
  error,
  aviso,
  alCambiar,
}: {
  valor: string;
  /** Lo que el formulario encontró mal al enviar, o nada. */
  error: string | null;
  aviso: MensajeDeError | null;
  alCambiar: (valor: string) => void;
}) {
  // Con el id, MUI enlaza la ayuda con aria-describedby y marca aria-invalid con el error.
  const id = useId();
  const mensaje = error ?? detalleDe(aviso, 'motivo');
  return (
    <TextField
      id={id}
      label="Motivo del ajuste"
      value={valor}
      onChange={(evento) => alCambiar(evento.target.value)}
      multiline
      minRows={2}
      required
      error={Boolean(mensaje)}
      helperText={mensaje ? `${mensaje} ${AYUDA_DEL_MOTIVO}` : AYUDA_DEL_MOTIVO}
      slotProps={{ htmlInput: { maxLength: MOTIVO_MAXIMO + 50 } }}
    />
  );
}
