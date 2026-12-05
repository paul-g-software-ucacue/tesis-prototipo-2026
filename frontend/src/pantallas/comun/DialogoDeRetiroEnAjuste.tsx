// Quitar algo del consolidado como un ajuste del Vicerrector (F11-H01, D-127): la confirmación de
// siempre, con el motivo. El motivo se valida antes de enviar, con el criterio del servidor.
import Typography from '@mui/material/Typography';
import { useState } from 'react';
import { CampoDeMotivo } from './CampoDeMotivo';
import { Avisos, Marco } from './Formulario';
import { errorDelMotivo, type AjusteRegistrado } from './ajustes';
import { useEnvio } from './useEnvio';

export function DialogoDeRetiroEnAjuste({
  id,
  titulo,
  texto,
  alCerrar,
  alEnviar,
  alGuardar,
}: {
  id: string;
  titulo: string;
  texto: string;
  alCerrar: () => void;
  alEnviar: (motivo: string) => Promise<AjusteRegistrado>;
  alGuardar: (ajuste: AjusteRegistrado) => Promise<void>;
}) {
  const [motivo, setMotivo] = useState('');
  const [error, setError] = useState<string | null>(null);
  // alGuardar va dentro de la operación: necesita el ajuste que respondió el servidor.
  const { aviso, enviando, enviar } = useEnvio(() => Promise.resolve());

  const quitar = () => {
    const falta = errorDelMotivo(motivo);
    setError(falta);
    if (!falta) {
      enviar(async () => {
        await alGuardar(await alEnviar(motivo.trim()));
      });
    }
  };

  return (
    <Marco
      id={id}
      titulo={titulo}
      accion="Quitar"
      enviando={enviando}
      alCerrar={alCerrar}
      alEnviar={quitar}
    >
      <Typography>{texto}</Typography>
      <Avisos aviso={aviso} campos={['motivo']} />
      <CampoDeMotivo
        valor={motivo}
        error={error}
        aviso={aviso}
        alCambiar={(valor) => {
          setMotivo(valor);
          setError(null);
        }}
      />
    </Marco>
  );
}
