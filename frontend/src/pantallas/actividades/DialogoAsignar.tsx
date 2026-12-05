// El diálogo de asignar una actividad (F06-H04, RF-26). Solo ofrece lo que responde el servidor: cada
// actividad dice si está disponible y por qué no, y qué proyectos se pueden elegir. Las horas se
// validan aquí y en el servidor (principio XIV).
import Box from '@mui/material/Box';
import TextField from '@mui/material/TextField';
import Typography from '@mui/material/Typography';
import { useRef, useState } from 'react';
import { AvisoDeError } from '../../errores/AvisoDeError';
import { traducirError } from '../../errores/traducir';
import {
  ajustarActividad,
  errorDelMotivo,
  type AjusteRegistrado,
  type DuenoDeLaActividad,
} from '../comun/ajustes';
import { CampoDeMotivo } from '../comun/CampoDeMotivo';
import { EleccionBuscable } from '../comun/Campos';
import { Avisos, Marco } from '../comun/Formulario';
import { ayuda, detalleDe, queFalta } from '../comun/formulario';
import { useEnvio } from '../comun/useEnvio';
import { PanelDeCarga } from '../comun/PanelDeCarga';
import { useDocentes } from '../docentes/consultas';
import {
  NOMBRE_DEL_COMPONENTE,
  asignarActividad,
  literal,
  useActividadesPosibles,
  type ActividadPosible,
  type Componente,
} from './consultas';
import { SelectorLargo } from './SelectorLargo';

const CAMPOS = ['horas', 'proyecto', 'motivo'];
const COMPONENTES = Object.keys(NOMBRE_DEL_COMPONENTE) as Componente[];
const HORAS = /^\d{1,2}([.,]\d{1,2})?$/;
const TOPE_DE_HORAS = 40;
const HORAS_NO_VALIDAS = 'Escribe unas horas mayores que 0 y hasta 40, con hasta dos decimales.';
const PISTA_DE_HORAS = 'Horas semanales, con hasta dos decimales.';

type ProyectoPosible = ActividadPosible['proyectos'][number];

function textoDeLaActividad(una: ActividadPosible) {
  return `${literal(una.actividad)} ${una.nombre}`;
}

function textoDelProyecto(uno: ProyectoPosible) {
  return `${uno.codigo} · ${uno.nombre}`;
}

/** Las horas escritas, o nada si no son válidas. */
function horasEscritas(texto: string) {
  const limpio = texto.trim();
  if (!HORAS.test(limpio)) {
    return undefined;
  }
  const valor = Number(limpio.replace(',', '.'));
  return valor > 0 && valor <= TOPE_DE_HORAS ? valor : undefined;
}

export function DialogoAsignar({
  periodo,
  dueno,
  ajustando = false,
  alCerrar,
  alGuardar,
}: {
  periodo: string;
  /** La carrera del parcial o, solo en el ajuste, la unidad (F11-H01). */
  dueno: DuenoDeLaActividad;
  /** F11-H01, D-127: el Vicerrector asigna en la revisión, con un motivo. */
  ajustando?: boolean;
  alCerrar: () => void;
  /** Se llama con lo guardado y, si fue un ajuste, con el ajuste que quedó: recarga y cierra. */
  alGuardar: (docente: string, ajuste?: AjusteRegistrado) => Promise<void>;
}) {
  const [docente, setDocente] = useState('');
  const [codigo, setCodigo] = useState('');
  const [proyecto, setProyecto] = useState('');
  const [textoDeHoras, setTextoDeHoras] = useState('');
  const [falta, setFalta] = useState<string | null>(null);
  const [malasHoras, setMalasHoras] = useState(false);
  const [motivo, setMotivo] = useState('');
  const [errorMotivo, setErrorMotivo] = useState<string | null>(null);
  // Una referencia: se lee justo después de guardar, antes de volver a pintar.
  const ajuste = useRef<AjusteRegistrado | undefined>(undefined);
  const docentes = useDocentes({ texto: '', carrera: '', estado: 'ACTIVO' });
  const posibles = useActividadesPosibles(periodo, docente);
  const envio = useEnvio(() => alGuardar(docente, ajuste.current));
  const actividades = posibles.data?.actividades ?? [];
  const ordenadas = COMPONENTES.flatMap((componente) =>
    actividades.filter((una) => una.componente === componente),
  );
  const elegida: ActividadPosible | undefined = actividades.find((una) => una.actividad === codigo);
  const proyectoElegido = elegida?.proyectos.find((uno) => uno.codigo === proyecto);

  const elegirDocente = (valor: string) => {
    setDocente(valor);
    setCodigo('');
    setProyecto('');
  };

  const guardar = () => {
    const pide = elegida?.exigeProyecto ?? false;
    const pendiente = queFalta([
      ['docente', Boolean(docente)],
      ['actividad', Boolean(elegida)],
      ['proyecto', !pide || Boolean(proyecto)],
    ]);
    const valor = horasEscritas(textoDeHoras);
    const sinMotivo = ajustando ? errorDelMotivo(motivo) : null;
    setFalta(pendiente);
    setMalasHoras(valor === undefined);
    setErrorMotivo(sinMotivo);
    if (pendiente || valor === undefined || !elegida || sinMotivo) {
      return;
    }
    const cuerpo = { horas: valor, ...(pide && { proyecto }) };
    if (!ajustando && 'carrera' in dueno) {
      envio.enviar(() =>
        asignarActividad(
          { periodo, carrera: dueno.carrera, docente, actividad: elegida.actividad },
          cuerpo,
        ),
      );
      return;
    }
    // Sin ajuste en la respuesta, no cambió nada (D-94): no hay versión que anunciar.
    envio.enviar(async () => {
      const resultado = await ajustarActividad(periodo, dueno, docente, elegida.actividad, {
        ...cuerpo,
        motivo: motivo.trim(),
      });
      ajuste.current = resultado.ajuste;
    });
  };

  return (
    <Marco
      id="titulo-asignar"
      titulo={'unidad' in dueno ? `Asignar actividad en ${dueno.unidad}` : 'Asignar actividad'}
      accion="Asignar"
      enviando={envio.enviando || elegida?.disponible === false}
      alCerrar={alCerrar}
      alEnviar={guardar}
    >
      <Avisos aviso={envio.aviso} campos={CAMPOS} />
      {docentes.error && <AvisoDeError mensaje={traducirError(docentes.error)} />}
      {posibles.error && <AvisoDeError mensaje={traducirError(posibles.error)} />}
      {falta && <Typography color="error">{falta}</Typography>}
      <EleccionBuscable
        etiqueta="Docente"
        campo="docente"
        valor={docente}
        opciones={(docentes.data ?? []).map(
          (uno) => [uno.identificacion, `${uno.nombreCompleto} · ${uno.identificacion}`] as const,
        )}
        aviso={envio.aviso}
        pista="Solo los docentes activos. Escribe su nombre o su cédula."
        alCambiar={elegirDocente}
      />
      {docente && <PanelDeCarga periodo={periodo} docente={docente} />}
      <SelectorLargo
        etiqueta="Actividad"
        opciones={ordenadas}
        elegida={elegida ?? null}
        claveDe={(una) => una.actividad}
        textoDe={textoDeLaActividad}
        grupoDe={(una) => NOMBRE_DEL_COMPONENTE[una.componente]}
        alElegir={(una) => {
          setCodigo(una?.actividad ?? '');
          setProyecto('');
        }}
        disabled={actividades.length === 0}
        error={elegida?.disponible === false}
        ayuda={
          elegida ? (
            <>
              {textoDeLaActividad(elegida)}
              {elegida.motivo && (
                <Box component="span" sx={{ display: 'block' }}>
                  {elegida.motivo}
                </Box>
              )}
            </>
          ) : docente ? undefined : (
            'Elige primero el docente.'
          )
        }
      />
      {elegida?.exigeProyecto && elegida.disponible && (
        <SelectorLargo
          etiqueta="Proyecto"
          opciones={elegida.proyectos}
          elegida={proyectoElegido ?? null}
          claveDe={(uno) => uno.codigo}
          textoDe={textoDelProyecto}
          alElegir={(uno) => setProyecto(uno?.codigo ?? '')}
          error={Boolean(detalleDe(envio.aviso, 'proyecto'))}
          ayuda={
            proyectoElegido
              ? textoDelProyecto(proyectoElegido)
              : ayuda(envio.aviso, 'proyecto', 'Los proyectos asignables del docente.')
          }
        />
      )}
      <TextField
        label="Horas semanales"
        value={textoDeHoras}
        onChange={(evento) => {
          setMalasHoras(false);
          setTextoDeHoras(evento.target.value);
        }}
        error={malasHoras || Boolean(detalleDe(envio.aviso, 'horas'))}
        helperText={malasHoras ? HORAS_NO_VALIDAS : ayuda(envio.aviso, 'horas', PISTA_DE_HORAS)}
        slotProps={{ htmlInput: { inputMode: 'decimal', maxLength: 5 } }}
      />
      {ajustando && (
        <CampoDeMotivo
          valor={motivo}
          error={errorMotivo}
          aviso={envio.aviso}
          alCambiar={(valor) => {
            setMotivo(valor);
            setErrorMotivo(null);
          }}
        />
      )}
    </Marco>
  );
}
