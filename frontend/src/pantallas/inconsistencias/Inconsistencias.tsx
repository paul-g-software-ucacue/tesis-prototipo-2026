// La pantalla «Panel de inconsistencias» (F10-H01, RF-29, MD-07): lo que impide enviar a revisión,
// con su regla y qué hacer, y lo ya justificado aparte. El servidor evalúa y ordena: aquí solo se
// muestra. Lo leen Consolidación y el Vicerrectorado; justifica Consolidación las blandas (D-87).
import Alert from '@mui/material/Alert';
import Button from '@mui/material/Button';
import Chip from '@mui/material/Chip';
import Stack from '@mui/material/Stack';
import Table from '@mui/material/Table';
import TableBody from '@mui/material/TableBody';
import TableCell from '@mui/material/TableCell';
import TableContainer from '@mui/material/TableContainer';
import TableHead from '@mui/material/TableHead';
import TableRow from '@mui/material/TableRow';
import TextField from '@mui/material/TextField';
import Typography from '@mui/material/Typography';
import { useQueryClient } from '@tanstack/react-query';
import { useRef, useState } from 'react';
import { Link as RouterLink } from 'react-router';
import { AvisoDeError } from '../../errores/AvisoDeError';
import { traducirError } from '../../errores/traducir';
import { useTitulo } from '../../navegacion/useTitulo';
import {
  ESCRITURA_DEL_PANEL,
  LECTURA_DE_LA_OFERTA,
  LECTURA_DE_LOS_DOCENTES,
} from '../../sesion/funcionalidades';
import { tieneAlguno, type PermisoRequerido } from '../../sesion/permisos';
import { useSesionActual } from '../../sesion/useSesionActual';
import { useCarreras } from '../carreras/consultas';
import {
  AVISO_DEL_AJUSTE,
  anuncioDelAjuste,
  justificarEnAjuste,
  useModoDeAjuste,
  type AjusteRegistrado,
} from '../comun/ajustes';
import { ayuda, detalleDe, SELECCION } from '../comun/formulario';
import { Avisos, Marco } from '../comun/Formulario';
import { useFlujo } from '../comun/flujo';
import { useEnvio } from '../comun/useEnvio';
import { usePeriodos } from '../periodos/consultas';
import { usePeriodoElegido } from '../periodos/periodoElegido';
import { NOMBRE_DEL_ESTADO } from '../periodos/estados';
import {
  CLAVE_PANEL,
  justificarInconsistencia,
  usePanel,
  type InconsistenciaDelPanel,
} from './consultas';

const LARGO_MINIMO = 10;
const LARGO_MAXIMO = 500;
const TEXTO_OBLIGATORIO = `Escribe por qué se acepta, de ${String(LARGO_MINIMO)} a ${String(LARGO_MAXIMO)} caracteres.`;

const PANTALLAS: Record<
  InconsistenciaDelPanel['pantalla'],
  { ruta: string; texto: string; permisos: readonly PermisoRequerido[] }
> = {
  OFERTA: { ruta: '/oferta', texto: 'Ir a la oferta', permisos: LECTURA_DE_LA_OFERTA },
  ACTIVIDADES: {
    ruta: '/actividades',
    texto: 'Ir a las actividades',
    permisos: LECTURA_DE_LA_OFERTA,
  },
  CARGOS: { ruta: '/cargos', texto: 'Ir a los cargos', permisos: LECTURA_DE_LOS_DOCENTES },
};

/** Una frase como «2 duras y 1 blanda abiertas». */
function totales(duras: number, blandas: number) {
  const parte = (cuantas: number, singular: string, plural: string) =>
    `${String(cuantas)} ${cuantas === 1 ? singular : plural}`;
  return `${parte(duras, 'dura', 'duras')} y ${parte(blandas, 'blanda', 'blandas')} abiertas`;
}

/** Las blandas que evalúa el panel; RN-19 se justifica en su propuesta (FR-025). */
function sePuedeJustificar(una: InconsistenciaDelPanel) {
  return una.severidad === 'BLANDA' && una.tipo !== 'EXCEPCION_DE_AFINIDAD';
}

function DialogoDeJustificacion({
  periodo,
  inconsistencia,
  nombre,
  ajustando,
  alCerrar,
  alGuardar,
}: {
  periodo: string;
  inconsistencia: InconsistenciaDelPanel;
  nombre: string;
  /** F11-H01, FR-016: en la revisión, la justificación es un ajuste y su texto es el motivo. */
  ajustando: boolean;
  alCerrar: () => void;
  alGuardar: (ajuste?: AjusteRegistrado) => Promise<void>;
}) {
  const [texto, setTexto] = useState(inconsistencia.justificacion?.texto ?? '');
  const [falta, setFalta] = useState(false);
  // Una referencia: se lee justo después de guardar, antes de volver a pintar.
  const ajuste = useRef<AjusteRegistrado | undefined>(undefined);
  const { aviso, enviando, enviar } = useEnvio(() => alGuardar(ajuste.current));
  const pista = `${String(texto.length)} de ${String(LARGO_MAXIMO)} caracteres.`;

  const guardar = () => {
    const limpio = texto.trim();
    const corto = limpio.length < LARGO_MINIMO;
    setFalta(corto);
    if (corto) {
      return;
    }
    if (ajustando) {
      enviar(async () => {
        const resultado = await justificarEnAjuste(
          periodo,
          inconsistencia.tipo,
          inconsistencia.objeto.clave,
          limpio,
        );
        ajuste.current = resultado.ajuste;
      });
      return;
    }
    enviar(() =>
      justificarInconsistencia(periodo, {
        tipo: inconsistencia.tipo,
        objeto: inconsistencia.objeto.clave,
        texto: limpio,
      }),
    );
  };

  return (
    <Marco
      id="titulo-justificar-inconsistencia"
      titulo={`Justificar: ${nombre}`}
      accion="Guardar justificación"
      enviando={enviando}
      alCerrar={alCerrar}
      alEnviar={guardar}
    >
      <Typography>{inconsistencia.detalle}</Typography>
      {ajustando && (
        <Typography>
          La justificación queda como un ajuste de la revisión: su texto es el motivo, y queda en el
          consolidado y en la bitácora.
        </Typography>
      )}
      <Avisos aviso={aviso} campos={['texto']} />
      <TextField
        label="Justificación"
        value={texto}
        onChange={(evento) => {
          setFalta(false);
          setTexto(evento.target.value);
        }}
        multiline
        minRows={3}
        required
        error={falta || Boolean(detalleDe(aviso, 'texto'))}
        helperText={falta ? `${TEXTO_OBLIGATORIO} ${pista}` : ayuda(aviso, 'texto', pista)}
        slotProps={{ htmlInput: { maxLength: LARGO_MAXIMO } }}
      />
    </Marco>
  );
}

function EnlaceALaPantalla({
  inconsistencia,
  nombre,
  permisos,
}: {
  inconsistencia: InconsistenciaDelPanel;
  nombre: string;
  permisos: readonly string[] | undefined;
}) {
  const destino = PANTALLAS[inconsistencia.pantalla];
  if (!tieneAlguno(permisos, destino.permisos)) {
    return null;
  }
  return (
    <Button
      component={RouterLink}
      to={destino.ruta}
      size="small"
      aria-label={`${destino.texto}: ${nombre}`}
    >
      {destino.texto}
    </Button>
  );
}

function Tabla({
  titulo,
  filas,
  nombreDe,
  puedeJustificar,
  permisos,
  alJustificar,
}: {
  titulo: string;
  filas: InconsistenciaDelPanel[];
  nombreDe: (una: InconsistenciaDelPanel) => string;
  puedeJustificar: boolean;
  permisos: readonly string[] | undefined;
  alJustificar: (una: InconsistenciaDelPanel) => void;
}) {
  return (
    <TableContainer sx={{ mb: 3 }}>
      <Table aria-label={titulo} size="small">
        <TableHead>
          <TableRow>
            <TableCell>Regla</TableCell>
            <TableCell>Severidad</TableCell>
            <TableCell>Qué afecta</TableCell>
            <TableCell>Qué pasa y qué hacer</TableCell>
            <TableCell>Acciones</TableCell>
          </TableRow>
        </TableHead>
        <TableBody>
          {filas.map((una) => {
            const nombre = nombreDe(una);
            return (
              <TableRow key={`${una.tipo}/${una.objeto.clave}`}>
                <TableCell>{una.regla}</TableCell>
                <TableCell>
                  <Chip
                    size="small"
                    variant="outlined"
                    color={una.severidad === 'DURA' ? 'error' : 'default'}
                    label={una.severidad === 'DURA' ? 'Dura' : 'Blanda'}
                  />
                </TableCell>
                <TableCell>{nombre}</TableCell>
                <TableCell>
                  <Typography variant="body2">{una.detalle}</Typography>
                  <Typography variant="body2" color="text.secondary">
                    {una.indicacion}
                  </Typography>
                  {una.justificacion && (
                    <>
                      <Typography variant="body2" sx={{ mt: 1 }}>
                        {una.justificacion.texto}
                      </Typography>
                      <Typography variant="body2" color="text.secondary">
                        {`${una.justificacion.por} · ${new Date(una.justificacion.en).toLocaleString('es-EC')}`}
                      </Typography>
                    </>
                  )}
                </TableCell>
                <TableCell>
                  <Stack direction="row" spacing={1} sx={{ flexWrap: 'wrap' }}>
                    <EnlaceALaPantalla inconsistencia={una} nombre={nombre} permisos={permisos} />
                    {puedeJustificar && sePuedeJustificar(una) && (
                      <Button
                        size="small"
                        aria-label={`${una.justificacion ? 'Cambiar justificación' : 'Justificar'}: ${nombre}`}
                        onClick={() => alJustificar(una)}
                      >
                        {una.justificacion ? 'Cambiar justificación' : 'Justificar'}
                      </Button>
                    )}
                  </Stack>
                </TableCell>
              </TableRow>
            );
          })}
        </TableBody>
      </Table>
    </TableContainer>
  );
}

export function Inconsistencias() {
  useTitulo('Panel de inconsistencias');
  const sesion = useSesionActual();
  const permisos = sesion.data?.permisos;
  const consultas = useQueryClient();
  const periodos = usePeriodos();
  const carreras = useCarreras();
  const [porJustificar, setPorJustificar] = useState<InconsistenciaDelPanel | null>(null);
  const [anuncio, setAnuncio] = useState<string | null>(null);
  // El de la dirección (el consolidado enlaza aquí); si no, el más reciente en Planificación, y si
  // no hay, el más reciente.
  const [periodo, elegir] = usePeriodoElegido(periodos.data);
  const panel = usePanel(periodo);
  // F11-H01, D-127: en la revisión, el Vicerrector justifica como un ajuste.
  const ajustando = useModoDeAjuste(periodo);

  const nombreDe = (una: InconsistenciaDelPanel) => {
    if (una.objeto.clase === 'CARRERA') {
      return (
        carreras.data?.find((carrera) => carrera.codigo === una.objeto.clave)?.nombre ??
        una.objeto.nombre
      );
    }
    return una.objeto.nombre;
  };

  const datos = panel.data;
  // F18-H01: la etapa, solo con la versión congelada; publicar exige haberla congelado.
  const flujo = useFlujo(datos?.versionCongelada ? periodo : undefined);
  const publicada = flujo.data?.etapa === 'PUBLICADO';
  // #215, D-99: desde la revisión del Vicerrectorado ya no se justifica; F13-H01, D-100: tampoco
  // con la versión congelada.
  const puedeJustificar =
    ajustando ||
    (tieneAlguno(permisos, ESCRITURA_DEL_PANEL) &&
      Boolean(datos?.modificable && !datos.enRevision && !datos.versionCongelada));
  const abiertas = datos?.inconsistencias.filter((una) => una.estado === 'ABIERTA') ?? [];
  const justificadas = datos?.inconsistencias.filter((una) => una.estado === 'JUSTIFICADA') ?? [];

  const terminar = async (ajuste?: AjusteRegistrado) => {
    setAnuncio(ajuste ? anuncioDelAjuste(ajuste) : null);
    await consultas.invalidateQueries({ queryKey: CLAVE_PANEL });
    setPorJustificar(null);
  };

  const tabla = {
    nombreDe,
    puedeJustificar,
    permisos,
    alJustificar: setPorJustificar,
  };

  return (
    <>
      <Typography component="h1" variant="h4" gutterBottom>
        Panel de inconsistencias
      </Typography>
      {periodos.error && <AvisoDeError mensaje={traducirError(periodos.error)} />}
      {panel.error && <AvisoDeError mensaje={traducirError(panel.error)} />}
      {periodos.data && (
        <TextField
          select
          label="Periodo"
          value={periodo ?? ''}
          onChange={(evento) => {
            setAnuncio(null);
            elegir(evento.target.value);
          }}
          slotProps={SELECCION}
          sx={{ my: 1, minWidth: 280, display: 'block' }}
        >
          {periodos.data.length === 0 && <option value="">No hay periodos</option>}
          {periodos.data.map((uno) => (
            <option key={uno.codigo} value={uno.codigo}>
              {`${uno.codigo} · ${uno.nombre} · ${NOMBRE_DEL_ESTADO[uno.estado]}`}
            </option>
          ))}
        </TextField>
      )}
      {datos && !datos.creado && (
        <Alert severity="info" role="status" sx={{ my: 2 }}>
          Este periodo todavía no tiene distributivo: no hay nada que evaluar.
        </Alert>
      )}
      {datos?.creado && (
        <>
          {/* F13-H01: el aviso de la versión congelada reemplaza al de la revisión (#215). F18-H01:
              publicada, lo dice. */}
          {datos.versionCongelada ? (
            <Alert severity="info" role="status" sx={{ my: 2 }}>
              {`La versión ${String(datos.version ?? '')} está ${publicada ? 'publicada' : 'congelada'}: ya no cambia.`}
            </Alert>
          ) : ajustando ? (
            <Alert severity="info" sx={{ my: 2 }}>
              {AVISO_DEL_AJUSTE}
            </Alert>
          ) : (
            datos.enRevision && (
              <Alert severity="info" role="status" sx={{ my: 2 }}>
                El distributivo está en revisión del Vicerrectorado: el consolidado ya no cambia.
              </Alert>
            )
          )}
          <Typography role="status" sx={anuncio ? { my: 1 } : { display: 'contents' }}>
            {anuncio ?? ''}
          </Typography>
          {abiertas.length === 0 ? (
            <Alert severity="success" role="status" sx={{ my: 2 }}>
              No hay inconsistencias abiertas.
            </Alert>
          ) : (
            <>
              <Typography component="h2" variant="h5" sx={{ mt: 2 }}>
                {totales(datos.abiertas.duras, datos.abiertas.blandas)}
              </Typography>
              <Tabla titulo="Inconsistencias abiertas" filas={abiertas} {...tabla} />
            </>
          )}
          {justificadas.length > 0 && (
            <>
              <Typography component="h2" variant="h5" sx={{ mt: 2 }}>
                Justificadas
              </Typography>
              <Tabla titulo="Inconsistencias justificadas" filas={justificadas} {...tabla} />
            </>
          )}
        </>
      )}
      {datos && (
        <Alert severity="info" role="status" sx={{ my: 2 }}>
          {`El panel todavía no evalúa ${datos.sinEvaluar.join(', ')}: puede salir vacío aunque alguna se incumpla.`}
        </Alert>
      )}
      {porJustificar && periodo && (
        <DialogoDeJustificacion
          periodo={periodo}
          inconsistencia={porJustificar}
          nombre={nombreDe(porJustificar)}
          ajustando={ajustando}
          alCerrar={() => setPorJustificar(null)}
          alGuardar={terminar}
        />
      )}
    </>
  );
}
