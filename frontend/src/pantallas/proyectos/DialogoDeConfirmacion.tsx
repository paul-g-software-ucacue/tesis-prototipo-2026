// El diálogo de confirmar las horas de un participante en la planificación de la unidad (F08-H02,
// D-125). Solo ofrece las actividades del catálogo que el servidor permite con ese proyecto (RN-25):
// si hay una sola, va elegida. Las horas se validan aquí y en el servidor (principio XIV): con
// hasta dos decimales, hasta 40 y hasta lo que queda de las aprobadas. El tope común y las reglas
// duras los decide el servidor; su 409 se muestra como llega.
import TextField from '@mui/material/TextField';
import Typography from '@mui/material/Typography';
import { useState } from 'react';
import { AvisoDeError } from '../../errores/AvisoDeError';
import { traducirError } from '../../errores/traducir';
import { Avisos, Marco } from '../comun/Formulario';
import { SELECCION, ayuda, detalleDe } from '../comun/formulario';
import { useEnvio } from '../comun/useEnvio';
import { literal, useActividadesPosibles } from '../actividades/consultas';
import { confirmarHoras } from './consultas';
import { horas as textoDeHoras } from './nombres';
import { horasEscritas } from './validacionDeProyecto';

const CAMPOS = ['horas', 'proyecto'];
const HORAS_NO_VALIDAS = 'Escribe unas horas mayores que 0 y hasta 40, con hasta dos decimales.';

/** Lo que se corrige: la actividad ya confirmada y sus horas. */
export interface Corregida {
  actividad: string;
  nombreActividad: string;
  horas: number;
}

export function DialogoDeConfirmacion({
  periodo,
  unidad,
  proyecto,
  docente,
  nombre,
  quedan,
  corregida,
  alCerrar,
  alGuardar,
}: {
  periodo: string;
  unidad: string;
  proyecto: { codigo: string; nombre: string };
  docente: string;
  nombre: string;
  /** Lo que queda de las aprobadas, sin contar lo que se corrige. */
  quedan: number;
  corregida?: Corregida;
  alCerrar: () => void;
  /** Se llama al guardar: recarga, cierra y anuncia. */
  alGuardar: () => Promise<void>;
}) {
  const [codigo, setCodigo] = useState(corregida?.actividad ?? '');
  const [texto, setTexto] = useState(corregida ? String(corregida.horas) : '');
  const [malas, setMalas] = useState<string | null>(null);
  const [sinActividad, setSinActividad] = useState(false);
  const posibles = useActividadesPosibles(periodo, corregida ? '' : docente);
  const envio = useEnvio(alGuardar);
  // Las del catálogo que el servidor permite con este proyecto (RN-25).
  const delProyecto = (posibles.data?.actividades ?? []).filter(
    (una) => una.disponible && una.proyectos.some((uno) => uno.codigo === proyecto.codigo),
  );
  const sola = delProyecto.length === 1 ? delProyecto[0] : undefined;
  const elegida = corregida ? corregida.actividad : codigo || sola?.actividad || '';
  const hasta = Math.round((quedan + (corregida?.horas ?? 0)) * 100) / 100;

  const guardar = () => {
    const valor = horasEscritas(texto);
    setSinActividad(!elegida);
    if (valor === undefined) {
      setMalas(HORAS_NO_VALIDAS);
    } else if (valor > hasta) {
      setMalas(`Pasa las ${textoDeHoras(hasta)} h que quedan de las aprobadas.`);
    } else {
      setMalas(null);
    }
    if (!elegida || valor === undefined || valor > hasta) {
      return;
    }
    envio.enviar(() =>
      confirmarHoras({ periodo, unidad, docente, actividad: elegida }, valor, proyecto.codigo),
    );
  };

  return (
    <Marco
      id="titulo-confirmar"
      titulo={corregida ? 'Corregir horas' : 'Confirmar horas'}
      accion={corregida ? 'Guardar' : 'Confirmar'}
      enviando={envio.enviando}
      alCerrar={alCerrar}
      alEnviar={guardar}
    >
      <Typography>{`${nombre} en ${proyecto.codigo} · ${proyecto.nombre}.`}</Typography>
      <Avisos aviso={envio.aviso} campos={CAMPOS} />
      {posibles.error && <AvisoDeError mensaje={traducirError(posibles.error)} />}
      {corregida ? (
        <Typography>{`Actividad: ${literal(corregida.actividad)} ${corregida.nombreActividad}.`}</Typography>
      ) : sola ? (
        <Typography>{`Actividad: ${literal(sola.actividad)} ${sola.nombre}.`}</Typography>
      ) : (
        <TextField
          select
          label="Actividad"
          value={codigo}
          onChange={(evento) => {
            setSinActividad(false);
            setCodigo(evento.target.value);
          }}
          slotProps={SELECCION}
          error={sinActividad}
          disabled={delProyecto.length === 0}
          helperText={
            sinActividad
              ? 'Elige la actividad.'
              : posibles.isPending
                ? 'Cargando las actividades.'
                : delProyecto.length === 0
                  ? 'El catálogo no tiene una actividad para este proyecto y este docente.'
                  : 'Las actividades del catálogo para el tipo del proyecto.'
          }
        >
          <option value="">Elige una actividad</option>
          {delProyecto.map((una) => (
            <option key={una.actividad} value={una.actividad}>
              {`${literal(una.actividad)} ${una.nombre}`}
            </option>
          ))}
        </TextField>
      )}
      <TextField
        label="Horas semanales"
        value={texto}
        onChange={(evento) => {
          setMalas(null);
          setTexto(evento.target.value);
        }}
        error={Boolean(malas) || Boolean(detalleDe(envio.aviso, 'horas'))}
        helperText={
          malas ??
          ayuda(
            envio.aviso,
            'horas',
            `Con hasta dos decimales. Quedan ${textoDeHoras(hasta)} h de las aprobadas.`,
          )
        }
        slotProps={{ htmlInput: { inputMode: 'decimal', maxLength: 5 } }}
      />
    </Marco>
  );
}
