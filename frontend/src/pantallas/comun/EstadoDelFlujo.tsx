// El estado del flujo del distributivo (F12-H02, RF-34, contracts/spa.md): la etapa actual con su
// versión, el envío de cada parcial y un botón por cada acción que la API dice que el usuario puede
// hacer. Lo usan «Oferta del periodo» (el coordinador envía su parcial), «Consolidado del periodo»
// (el Responsable y el Vicerrector ven la etapa; desde F10-H03, el Responsable envía a revisión y ve
// lo que falta; desde F12-H05, devuelve parciales, y el coordinador ve la observación; desde
// F13-H01, el Vicerrector aprueba el contenido y todos ven la constancia de la versión congelada;
// desde F13-H02, en firma, el documento firmable; desde F14-H04, el rechazo en firma con su
// observación; desde F09-H01, el PDF del parcial de cada envío; desde F11-H02, el Vicerrector
// devuelve el consolidado y todos ven su observación) y
// «Proyectos» (el Gestor de unidad avanza BORRADOR_UNIDADES). El servidor valida el permiso, el rol
// de la etapa, la carrera y las condiciones.
import Alert from '@mui/material/Alert';
import AlertTitle from '@mui/material/AlertTitle';
import Box from '@mui/material/Box';
import Button from '@mui/material/Button';
import Stack from '@mui/material/Stack';
import Typography from '@mui/material/Typography';
import { useQueryClient } from '@tanstack/react-query';
import { useId, useState } from 'react';
import { AvisoDeError } from '../../errores/AvisoDeError';
import { FalloDeApi, traducirError, type MensajeDeError } from '../../errores/traducir';
import { useCarreras } from '../carreras/consultas';
import { DialogoConfirmar } from '../carreras/DialogosDeCarrera';
import { DialogoDeAprobacion } from './DialogoDeAprobacion';
import { DialogoDePublicacion } from './DialogoDePublicacion';
import { DialogoDeReforma } from './DialogoDeReforma';
import { DocumentoFirmable } from './DocumentoFirmable';
import { DialogoDeDevolucion } from './DialogoDeDevolucion';
import { DialogoDeDevolucionDeRevision } from './DialogoDeDevolucionDeRevision';
import { PdfDeLaCarrera, PdfDelParcial } from './PdfDelParcial';
import { CLAVE_PDFS_DEL_PARCIAL, usePdfsDeLosParciales } from './pdfDelParcial';
import { HuellaCopiable } from './HuellaCopiable';
import { ConstanciaDeLaResolucion, RegistroDeLaResolucion } from './ResolucionDelOcs';
import {
  CLAVE_FLUJO,
  avanzarEtapa,
  enviarARevision,
  enviarParcial,
  useFlujo,
  type CongelacionDeLaVersion,
  type DevolucionDeRevisionDelFlujo,
  type EstadoDelFlujo,
  type EtapaDelDistributivo,
  type ParcialDelFlujo,
  type PlazoDeLaEtapa,
  type PublicacionDelDistributivo,
  type ReformaDelDistributivo,
  type RechazoEnFirmaDelFlujo,
} from './flujo';

const MOMENTO = new Intl.DateTimeFormat('es-EC', {
  dateStyle: 'short',
  timeStyle: 'short',
  hourCycle: 'h23',
  timeZone: 'America/Guayaquil',
});

// La carrera con su nombre, como en la tabla del consolidado; sin permiso para leerlo, el código.
function estadoDe(parcial: ParcialDelFlujo, nombre: string) {
  if (parcial.devolucion) {
    const { por, en } = parcial.devolucion;
    return `${nombre}: devuelto por ${por} el ${MOMENTO.format(new Date(en))}`;
  }
  if (parcial.enviado) {
    const cuando = parcial.enviadoEn ? ` el ${MOMENTO.format(new Date(parcial.enviadoEn))}` : '';
    return `${nombre}: enviado${parcial.enviadoPor ? ` por ${parcial.enviadoPor}` : ''}${cuando}`;
  }
  return parcial.pendienteDeConfirmar
    ? `${nombre}: enviado, falta confirmar`
    : `${nombre}: pendiente`;
}

type Confirmar =
  | 'enviar'
  | 'avanzar'
  | 'revisar'
  | 'devolver'
  | 'devolverDeRevision'
  | 'aprobar'
  | 'publicar'
  | 'reformar'
  | null;

// La constancia de la versión congelada (F13-H01, FR-013): quién, cuándo y la huella, con un botón
// para copiarla entera. «Huella copiada» se anuncia en una región viva.
function Constancia({ congelacion }: { congelacion: CongelacionDeLaVersion }) {
  const { version, quien, momento, hash } = congelacion;
  return (
    <Box sx={{ mt: 1, mb: 1, pl: 1, borderLeft: 3, borderColor: 'info.main' }}>
      <Typography variant="body2" sx={{ fontWeight: 'bold' }}>
        {`Versión ${String(version)} congelada por ${quien} el ${MOMENTO.format(new Date(momento))}`}
      </Typography>
      <HuellaCopiable etiqueta="Huella" hash={hash} />
    </Box>
  );
}

// La constancia de la publicación (F18-H01, D-111): la versión publicada, quién y cuándo. La ve
// todo el que lee el estado del flujo.
function ConstanciaDeLaPublicacion({
  publicacion,
  enReforma,
}: {
  publicacion: PublicacionDelDistributivo;
  enReforma: boolean;
}) {
  return (
    <Box sx={{ mt: 1, mb: 1, pl: 1, borderLeft: 3, borderColor: 'success.main' }}>
      <Typography variant="body2" sx={{ fontWeight: 'bold' }}>
        {`Versión ${String(publicacion.version)} publicada por ${publicacion.publicadaPor} el ${MOMENTO.format(new Date(publicacion.publicadaEn))}`}
      </Typography>
      {/* F18-H02: durante una reforma, la publicada sigue siendo la oficial (D-113). */}
      {enReforma && (
        <Typography variant="body2">Vigente hasta que se publique la reforma.</Typography>
      )}
    </Box>
  );
}

// La reforma en curso (F18-H02, D-113): de qué versión, la nueva, quién, cuándo y el motivo. La ve
// todo el que lee el estado del flujo.
function ConstanciaDeLaReforma({ reforma }: { reforma: ReformaDelDistributivo }) {
  return (
    <Box sx={{ mt: 1, mb: 1, pl: 1, borderLeft: 3, borderColor: 'warning.main' }}>
      <Typography variant="body2" sx={{ fontWeight: 'bold' }}>
        {`Reforma de la versión ${String(reforma.versionPublicada)} en curso: versión ${String(reforma.version)}, iniciada por ${reforma.iniciadaPor} el ${MOMENTO.format(new Date(reforma.iniciadaEn))}`}
      </Typography>
      <Typography variant="body2" sx={{ whiteSpace: 'pre-line', fontStyle: 'italic' }}>
        {reforma.motivo}
      </Typography>
    </Box>
  );
}

// Las fechas del plazo, en días de Ecuador (D-89). La fecha límite ya es un día, sin hora: se
// formatea en UTC para que la zona del navegador no la corra.
const DIA = new Intl.DateTimeFormat('es-EC', {
  day: '2-digit',
  month: '2-digit',
  year: 'numeric',
  timeZone: 'America/Guayaquil',
});
const DIA_SIN_HORA = new Intl.DateTimeFormat('es-EC', {
  day: '2-digit',
  month: '2-digit',
  year: 'numeric',
  timeZone: 'UTC',
});

function dias(cantidad: number) {
  return cantidad === 1 ? '1 día' : `${String(cantidad)} días`;
}

function situacionDelPlazo(plazo: PlazoDeLaEtapa) {
  switch (plazo.estado) {
    case 'A_TIEMPO':
      return plazo.diasRestantes === 1
        ? 'Falta 1 día.'
        : `Faltan ${String(plazo.diasRestantes)} días.`;
    case 'VENCE_HOY':
      return 'Vence hoy.';
    case 'VENCIDO':
      return `Vencido hace ${dias(-plazo.diasRestantes)}.`;
  }
}

// El plazo de la etapa actual (F12-H03, D-114): desde cuándo, la fecha límite y si vence o venció.
// El estado vencido se dice con texto y un ícono, no solo con el color (WCAG 1.4.1).
function PlazoDeLaEtapaActual({ plazo, nombre }: { plazo: PlazoDeLaEtapa; nombre: string }) {
  const titulo = useId();
  const vencido = plazo.estado === 'VENCIDO';
  return (
    <Box
      role="group"
      aria-labelledby={titulo}
      sx={{
        mt: 1,
        mb: 1,
        pl: 1,
        borderLeft: 3,
        borderColor: vencido ? 'error.main' : 'divider',
      }}
    >
      <Typography id={titulo} variant="body2" sx={{ fontWeight: 'bold' }}>
        Plazo de la etapa
      </Typography>
      {vencido && (
        <Typography variant="body2" color="error">
          <span aria-hidden="true">⚠ </span>
          <strong>Plazo vencido</strong>
        </Typography>
      )}
      <Typography variant="body2">
        {`En «${nombre}» desde el ${DIA.format(new Date(plazo.llegada))}. Fecha límite: ${DIA_SIN_HORA.format(new Date(`${plazo.fechaLimite}T00:00:00Z`))}. ${situacionDelPlazo(plazo)}`}
      </Typography>
    </Box>
  );
}

// Las etapas activas del distributivo con su plazo (F12-H03); la actual, marcada también con texto.
function EtapasDelFlujo({ etapas }: { etapas: EtapaDelDistributivo[] }) {
  const titulo = useId();
  return (
    <Box sx={{ mt: 1, mb: 1 }}>
      <Typography id={titulo} variant="body2" sx={{ fontWeight: 'bold' }}>
        Etapas del flujo
      </Typography>
      <Box component="ol" aria-labelledby={titulo} sx={{ m: 0, pl: 3 }}>
        {etapas.map((una) => (
          <Typography
            component="li"
            variant="body2"
            key={una.etapa}
            aria-current={una.actual ? 'step' : undefined}
            sx={una.actual ? { fontWeight: 'bold' } : undefined}
          >
            {`${una.nombre}${una.plazoDias === undefined ? '' : ` · ${dias(una.plazoDias)}`}${una.actual ? ' (actual)' : ''}`}
          </Typography>
        ))}
      </Box>
    </Box>
  );
}

// El rechazo en firma de la versión vigente (F14-H04, D-105): quién, en qué paso, cuándo y la
// observación. Desde F12-H04 (D-106), la versión que se anuló y con cuál se sigue; sin versión
// nueva todavía, no se aprueba otra vez.
function RechazoEnFirma({ rechazo }: { rechazo: RechazoEnFirmaDelFlujo }) {
  const titulo = useId();
  return (
    <Alert severity="warning" role="status" aria-labelledby={titulo} sx={{ my: 1 }}>
      <AlertTitle id={titulo}>Rechazado en firma</AlertTitle>
      <Typography variant="body2">
        {`Paso ${String(rechazo.orden)} · ${rechazo.rol}, por ${rechazo.por} el ${MOMENTO.format(new Date(rechazo.en))}`}
      </Typography>
      <Typography variant="body2" sx={{ mt: 0.5, whiteSpace: 'pre-line', fontStyle: 'italic' }}>
        {rechazo.observacion}
      </Typography>
      <Typography variant="body2" sx={{ mt: 0.5 }}>
        {rechazo.versionNueva === undefined
          ? 'Para aprobar otra vez hace falta una versión nueva.'
          : `La versión ${String(rechazo.versionAnulada)} quedó anulada con sus firmas; el distributivo sigue con la versión ${String(rechazo.versionNueva)}.`}
      </Typography>
    </Alert>
  );
}

// La devolución desde la revisión vigente (F11-H02, D-129, FR-012): quién, cuándo y la observación,
// hasta que el distributivo vuelve a la revisión. La ve todo el que lee el estado del flujo.
function DevolucionDeRevision({ devolucion }: { devolucion: DevolucionDeRevisionDelFlujo }) {
  const titulo = useId();
  return (
    <Box
      role="note"
      aria-labelledby={titulo}
      sx={{ mt: 1, mb: 1, pl: 1, borderLeft: 3, borderColor: 'warning.main' }}
    >
      <Typography id={titulo} variant="body2" sx={{ fontWeight: 'bold' }}>
        {`Devuelto desde la revisión por ${devolucion.por} el ${MOMENTO.format(new Date(devolucion.en))}`}
      </Typography>
      <Typography variant="body2" sx={{ whiteSpace: 'pre-line', fontStyle: 'italic' }}>
        {devolucion.observacion}
      </Typography>
    </Box>
  );
}

/**
 * El estado del flujo del periodo. Sin distributivo no muestra nada: las pantallas ya dicen cómo
 * crearlo.
 *
 * @param carrera la carrera cuyo parcial envía el usuario; solo la usa la acción de enviar
 * @param alCambiar se llama después de enviar o avanzar, para recargar la pantalla
 * @param faltan lo que le falta al consolidado para enviarlo a revisión; con algo, el botón queda
 *   deshabilitado y lo lista
 */
export function EstadoDelFlujoDelPeriodo({
  periodo,
  carrera,
  alCambiar,
  soloEn,
  faltan = [],
}: {
  periodo: string | undefined;
  carrera?: string | undefined;
  alCambiar?: () => void;
  /** Si llega, solo se muestra en esas etapas (en Proyectos, BORRADOR_UNIDADES). */
  soloEn?: readonly EstadoDelFlujo['etapa'][];
  faltan?: readonly string[] | undefined;
}) {
  const flujo = useFlujo(periodo);
  // F09-H01: el PDF de cada envío, solo de las carreras que el usuario lee.
  const pdfs = usePdfsDeLosParciales(periodo ?? '', flujo.data?.parciales ?? []);
  const carreras = useCarreras();
  const consultas = useQueryClient();
  const [confirmar, setConfirmar] = useState<Confirmar>(null);
  const [aviso, setAviso] = useState<MensajeDeError | null>(null);
  const [enviando, setEnviando] = useState(false);
  const idFaltan = useId();

  if (flujo.error) {
    // Sin distributivo, nada que mostrar; otro fallo, el aviso común.
    return flujo.error instanceof FalloDeApi && flujo.error.estado === 404 ? null : (
      <AvisoDeError mensaje={traducirError(flujo.error)} />
    );
  }
  if (!flujo.data || !periodo) {
    return null;
  }
  const {
    etapa,
    nombreDeEtapa,
    version,
    parciales,
    acciones,
    congelacion,
    rechazoEnFirma,
    devolucionDeRevision,
    resolucion,
    publicacion,
    reforma,
    plazo,
    etapas,
  } = flujo.data;
  if (soloEn && !soloEn.includes(etapa)) {
    return null;
  }
  const propio = parciales.find((uno) => uno.carrera === carrera);
  const nombreDe = (codigo: string) =>
    carreras.data?.find((una) => una.codigo === codigo)?.nombre ?? codigo;
  const puedeEnviar = acciones.includes('ENVIAR_PARCIAL') && Boolean(carrera);
  const puedeAvanzar = acciones.includes('AVANZAR');
  const puedeRevisar = acciones.includes('ENVIAR_A_REVISION');
  const puedeDevolver = acciones.includes('DEVOLVER_PARCIALES');
  const puedeAprobar = acciones.includes('APROBAR_CONTENIDO');
  const puedeDevolverDeRevision = acciones.includes('DEVOLVER_CONSOLIDADO');
  const puedePublicar = acciones.includes('PUBLICAR');
  const puedeReformar = acciones.includes('INICIAR_REFORMA');

  const ejecutar = async (accion: () => Promise<unknown>) => {
    setConfirmar(null);
    setAviso(null);
    setEnviando(true);
    try {
      await accion();
      await consultas.invalidateQueries({ queryKey: CLAVE_FLUJO });
      await consultas.invalidateQueries({ queryKey: CLAVE_PDFS_DEL_PARCIAL });
      alCambiar?.();
    } catch (fallo) {
      setAviso(traducirError(fallo));
    } finally {
      setEnviando(false);
    }
  };

  return (
    <Box
      component="section"
      role="region"
      aria-label="Estado del distributivo"
      sx={{ my: 2, p: 2, border: 1, borderColor: 'divider', borderRadius: 1 }}
    >
      <Typography component="h2" variant="h6">
        {`${nombreDeEtapa} · versión ${String(version)}`}
      </Typography>
      <Typography variant="body2" color="text.secondary" sx={{ mb: 1 }}>
        {`Etapa ${etapa}`}
      </Typography>
      {/* F12-H03: el plazo de la etapa actual y las etapas activas, para todo el que lee el flujo. */}
      {plazo && <PlazoDeLaEtapaActual plazo={plazo} nombre={nombreDeEtapa} />}
      {etapas && etapas.length > 0 && <EtapasDelFlujo etapas={etapas} />}
      {rechazoEnFirma && <RechazoEnFirma rechazo={rechazoEnFirma} />}
      {devolucionDeRevision && <DevolucionDeRevision devolucion={devolucionDeRevision} />}
      {/* F12-H04: la constancia es de la versión vigente; la de una anulada ya no vale. */}
      {congelacion?.version === version && <Constancia congelacion={congelacion} />}
      {etapa === 'CONGELADO_EN_FIRMA' && (
        <DocumentoFirmable periodo={periodo} version={congelacion?.version} />
      )}
      {/* F15-H01: la resolución del OCS; el formulario, solo con la acción. */}
      {resolucion && <ConstanciaDeLaResolucion periodo={periodo} resolucion={resolucion} />}
      {/* F18-H01: la publicación, para todo el que lee el flujo. */}
      {publicacion && (
        <ConstanciaDeLaPublicacion publicacion={publicacion} enReforma={Boolean(reforma)} />
      )}
      {/* F18-H02: la reforma en curso, para todo el que lee el flujo. */}
      {reforma && <ConstanciaDeLaReforma reforma={reforma} />}
      {acciones.includes('REGISTRAR_RESOLUCION') && (
        <RegistroDeLaResolucion
          periodo={periodo}
          alRegistrar={async () => {
            await consultas.invalidateQueries({ queryKey: CLAVE_FLUJO });
            alCambiar?.();
          }}
        />
      )}
      <Box component="ul" sx={{ m: 0, pl: 3 }}>
        {parciales.map((parcial) => (
          <Typography component="li" variant="body2" key={parcial.carrera}>
            {estadoDe(parcial, nombreDe(parcial.carrera))}
            {/* F09-H01: en la fila propia, el PDF completo; en las demás, la descarga. */}
            {pdfs.data &&
              (parcial.carrera === carrera ? (
                <PdfDelParcial
                  periodo={periodo}
                  parcial={parcial}
                  envios={pdfs.data.envios.filter((uno) => uno.carrera === parcial.carrera)}
                />
              ) : (
                <PdfDeLaCarrera
                  periodo={periodo}
                  parcial={parcial}
                  envios={pdfs.data.envios.filter((uno) => uno.carrera === parcial.carrera)}
                  nombre={nombreDe(parcial.carrera)}
                />
              ))}
            {parcial.devolucion && (
              <Box
                component="span"
                sx={{
                  display: 'block',
                  mt: 0.5,
                  pl: 1,
                  borderLeft: 3,
                  borderColor: 'warning.main',
                }}
              >
                <Box component="span" sx={{ display: 'block', fontWeight: 'bold' }}>
                  Observación
                </Box>
                <Box component="span" sx={{ display: 'block', whiteSpace: 'pre-line' }}>
                  {parcial.devolucion.observacion}
                </Box>
              </Box>
            )}
          </Typography>
        ))}
      </Box>
      {aviso && (
        <AvisoDeError mensaje={aviso}>
          {aviso.detalles.map((detalle) => (
            <Typography variant="body2" key={detalle.campo + detalle.descripcion}>
              {detalle.descripcion}
            </Typography>
          ))}
        </AvisoDeError>
      )}
      <Stack direction="row" spacing={2} sx={{ mt: 1 }}>
        {puedeEnviar && (
          <Button variant="contained" disabled={enviando} onClick={() => setConfirmar('enviar')}>
            {propio?.pendienteDeConfirmar || propio?.devolucion
              ? 'Reenviar parcial'
              : 'Enviar parcial'}
          </Button>
        )}
        {puedeAvanzar && (
          <Button variant="contained" disabled={enviando} onClick={() => setConfirmar('avanzar')}>
            Avanzar a la siguiente etapa
          </Button>
        )}
        {puedeRevisar && (
          <Button
            variant="contained"
            disabled={enviando || faltan.length > 0}
            aria-describedby={faltan.length > 0 ? idFaltan : undefined}
            onClick={() => setConfirmar('revisar')}
          >
            Enviar a revisión
          </Button>
        )}
        {puedeDevolver && (
          <Button variant="outlined" disabled={enviando} onClick={() => setConfirmar('devolver')}>
            Devolver parciales
          </Button>
        )}
        {puedeAprobar && (
          <Button variant="contained" disabled={enviando} onClick={() => setConfirmar('aprobar')}>
            Aprobar el contenido
          </Button>
        )}
        {puedeDevolverDeRevision && (
          <Button
            variant="outlined"
            disabled={enviando}
            onClick={() => setConfirmar('devolverDeRevision')}
          >
            Devolver a consolidación
          </Button>
        )}
        {puedePublicar && (
          <Button variant="contained" disabled={enviando} onClick={() => setConfirmar('publicar')}>
            Publicar el distributivo
          </Button>
        )}
        {puedeReformar && (
          <Button variant="outlined" disabled={enviando} onClick={() => setConfirmar('reformar')}>
            Iniciar una reforma
          </Button>
        )}
      </Stack>
      {puedeRevisar && faltan.length > 0 && (
        <Box
          component="ul"
          id={idFaltan}
          aria-label="Falta para enviar a revisión"
          sx={{ mt: 1, mb: 0, pl: 3 }}
        >
          {faltan.map((falta) => (
            <Typography component="li" variant="body2" key={falta}>
              {falta}
            </Typography>
          ))}
        </Box>
      )}
      {confirmar === 'enviar' && carrera && (
        <DialogoConfirmar
          titulo={`Enviar el parcial de ${nombreDe(carrera)}`}
          texto="Después de enviarlo, no podrás cambiar las propuestas ni las actividades de tu carrera."
          accion="Enviar"
          alCerrar={() => setConfirmar(null)}
          alConfirmar={() => void ejecutar(() => enviarParcial(periodo, carrera))}
        />
      )}
      {confirmar === 'revisar' && (
        <DialogoConfirmar
          titulo="Enviar a revisión"
          texto="El distributivo pasa a revisión del Vicerrectorado. Ya no se podrá consolidar ni justificar en esta etapa."
          accion="Enviar"
          alCerrar={() => setConfirmar(null)}
          alConfirmar={() => void ejecutar(() => enviarARevision(periodo))}
        />
      )}
      {confirmar === 'devolver' && (
        <DialogoDeDevolucion
          periodo={periodo}
          carreras={parciales
            .filter((uno) => uno.enviado)
            .map((uno) => ({ codigo: uno.carrera, nombre: nombreDe(uno.carrera) }))}
          etapaActual={nombreDeEtapa}
          alCerrar={() => setConfirmar(null)}
          alDevolver={async () => {
            setConfirmar(null);
            await consultas.invalidateQueries({ queryKey: CLAVE_FLUJO });
            alCambiar?.();
          }}
        />
      )}
      {confirmar === 'aprobar' && (
        <DialogoDeAprobacion
          periodo={periodo}
          version={version}
          alCerrar={() => setConfirmar(null)}
          alAprobar={async () => {
            setConfirmar(null);
            await consultas.invalidateQueries({ queryKey: CLAVE_FLUJO });
            alCambiar?.();
          }}
        />
      )}
      {confirmar === 'devolverDeRevision' && (
        <DialogoDeDevolucionDeRevision
          periodo={periodo}
          alCerrar={() => setConfirmar(null)}
          alDevolver={async () => {
            setConfirmar(null);
            await consultas.invalidateQueries({ queryKey: CLAVE_FLUJO });
            alCambiar?.();
          }}
        />
      )}
      {confirmar === 'publicar' && (
        <DialogoDePublicacion
          periodo={periodo}
          version={version}
          alCerrar={() => setConfirmar(null)}
          alPublicar={async () => {
            setConfirmar(null);
            await consultas.invalidateQueries({ queryKey: CLAVE_FLUJO });
            alCambiar?.();
          }}
        />
      )}
      {confirmar === 'reformar' && (
        <DialogoDeReforma
          periodo={periodo}
          version={version}
          alCerrar={() => setConfirmar(null)}
          alIniciar={async () => {
            setConfirmar(null);
            await consultas.invalidateQueries({ queryKey: CLAVE_FLUJO });
            alCambiar?.();
          }}
        />
      )}
      {confirmar === 'avanzar' && (
        <DialogoConfirmar
          titulo={`Avanzar desde ${nombreDeEtapa}`}
          texto="El distributivo pasa a la siguiente etapa activa del flujo."
          accion="Avanzar"
          alCerrar={() => setConfirmar(null)}
          alConfirmar={() => void ejecutar(() => avanzarEtapa(periodo))}
        />
      )}
    </Box>
  );
}
