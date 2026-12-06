// La pantalla «Estado del periodo» (F02-H03, D-17, D-130): en qué etapa está el distributivo, cómo
// va el parcial de cada carrera, qué firmas faltan y cuántas inconsistencias siguen abiertas. Solo
// lectura (FR-010): el servidor arma la vista con los datos de sus dueños, y una sección que no se
// pudo leer se dice sin esconder las demás (FR-008). El estado se dice con texto, no solo con
// color (FR-011).
import Alert from '@mui/material/Alert';
import Box from '@mui/material/Box';
import Button from '@mui/material/Button';
import Link from '@mui/material/Link';
import List from '@mui/material/List';
import ListItem from '@mui/material/ListItem';
import ListItemText from '@mui/material/ListItemText';
import Stack from '@mui/material/Stack';
import TextField from '@mui/material/TextField';
import Typography from '@mui/material/Typography';
import { useId, useState, type ReactNode } from 'react';
import { Link as RouterLink } from 'react-router';
import { AvisoDeError } from '../../errores/AvisoDeError';
import { traducirError } from '../../errores/traducir';
import { useTitulo } from '../../navegacion/useTitulo';
import { LECTURA_DEL_PANEL } from '../../sesion/funcionalidades';
import { tieneAlguno } from '../../sesion/permisos';
import { nombreDelRol } from '../../sesion/roles';
import { useSesionActual } from '../../sesion/useSesionActual';
import { SELECCION } from '../comun/formulario';
import { usePeriodos, type PeriodoAcademico } from '../periodos/consultas';
import { NOMBRE_DEL_ESTADO } from '../periodos/estados';

import {
  useEstadoDelPeriodo,
  type DistributivoDelPeriodo,
  type FirmasDelPeriodo,
  type InconsistenciasAbiertas,
  type ParcialDeCarrera,
  type Seccion,
} from './consultas';
import { PestanasDelDashboard } from './PestanasDelDashboard';
import { usePeriodoDelDashboard } from './periodoDelDashboard';

const ZONA = 'America/Guayaquil';
const HORA = new Intl.DateTimeFormat('es-EC', {
  hour: '2-digit',
  minute: '2-digit',
  hourCycle: 'h23',
  timeZone: ZONA,
});
const DIA_DEL_MOMENTO = new Intl.DateTimeFormat('es-EC', {
  day: '2-digit',
  month: '2-digit',
  year: 'numeric',
  timeZone: ZONA,
});
// La fecha límite es un día sin hora: en UTC, para que la zona del navegador no la corra.
const DIA = new Intl.DateTimeFormat('es-EC', {
  day: '2-digit',
  month: '2-digit',
  year: 'numeric',
  timeZone: 'UTC',
});

const SIN_CARGAR = {
  titulo: 'No se pudo cargar esta sección',
  descripcion: 'No se pudo cargar esta sección. Intenta actualizar.',
};

const PLAZO: Record<NonNullable<DistributivoDelPeriodo['plazo']>['estado'], string> = {
  A_TIEMPO: 'A tiempo',
  VENCE_HOY: 'Vence hoy',
  VENCIDO: 'Vencido',
};

const PARCIALES: readonly {
  estado: ParcialDeCarrera['estado'];
  singular: string;
  plural: string;
  titulo: string;
}[] = [
  { estado: 'ENVIADO', singular: 'enviado', plural: 'enviados', titulo: 'Enviados' },
  { estado: 'DEVUELTO', singular: 'devuelto', plural: 'devueltos', titulo: 'Devueltos' },
  {
    estado: 'EN_ELABORACION',
    singular: 'en elaboración',
    plural: 'en elaboración',
    titulo: 'En elaboración',
  },
];

function momento(instante: string) {
  return DIA_DEL_MOMENTO.format(new Date(instante));
}

function dia(fecha: string) {
  return DIA.format(new Date(`${fecha}T00:00:00Z`));
}

/** «1 dura», «3 duras». */
function cuantas(numero: number, singular: string, plural: string) {
  return `${String(numero)} ${numero === 1 ? singular : plural}`;
}

/** Un `h2` de sección, con el tamaño de las demás pantallas. */
function TituloDeSeccion({ children }: { children: ReactNode }) {
  return (
    <Typography component="h2" variant="h5" sx={{ mt: 3, mb: 1 }}>
      {children}
    </Typography>
  );
}

function Distributivo({
  distributivo,
  periodo,
}: {
  distributivo: DistributivoDelPeriodo;
  periodo: PeriodoAcademico | undefined;
}) {
  const resumen = PARCIALES.map(({ estado, singular, plural }) =>
    cuantas(
      distributivo.parciales.filter((parcial) => parcial.estado === estado).length,
      singular,
      plural,
    ),
  ).join(' · ');
  return (
    <Stack spacing={1}>
      <Typography>{`Etapa: ${distributivo.nombreDeEtapa} · versión ${String(distributivo.version)}`}</Typography>
      {distributivo.plazo && (
        <Typography>{`Vence el ${dia(distributivo.plazo.fechaLimite)} · ${PLAZO[distributivo.plazo.estado]}`}</Typography>
      )}
      {periodo && (
        <Typography>{`Estado del periodo académico: ${NOMBRE_DEL_ESTADO[periodo.estado]}`}</Typography>
      )}
      {distributivo.publicacion && (
        <Typography>{`Publicado el ${momento(distributivo.publicacion.en)} · versión ${String(distributivo.publicacion.version)}`}</Typography>
      )}
      {distributivo.reforma && (
        <Alert severity="info">
          {`En reforma desde el ${momento(distributivo.reforma.iniciadaEn)}: la versión ${String(distributivo.reforma.versionPublicada)} sigue publicada mientras se prepara la versión ${String(distributivo.reforma.version)}.`}
        </Alert>
      )}
      <Typography>{`Parciales de las carreras: ${resumen}`}</Typography>
      {PARCIALES.map(({ estado, titulo }) => (
        <ParcialesPor
          key={estado}
          titulo={titulo}
          parciales={distributivo.parciales.filter((parcial) => parcial.estado === estado)}
        />
      ))}
    </Stack>
  );
}

function ParcialesPor({ titulo, parciales }: { titulo: string; parciales: ParcialDeCarrera[] }) {
  const idDelTitulo = useId();
  if (parciales.length === 0) {
    return null;
  }
  return (
    <Box>
      <Typography id={idDelTitulo} component="h3" variant="subtitle1">
        {titulo}
      </Typography>
      <List aria-labelledby={idDelTitulo} dense disablePadding>
        {parciales.map((parcial) => (
          <ListItem key={parcial.carrera} disableGutters>
            <ListItemText primary={parcial.nombre} />
          </ListItem>
        ))}
      </List>
    </Box>
  );
}

type Paso = FirmasDelPeriodo['cadena'][number];

function estadoDelPaso(paso: Paso) {
  switch (paso.estado) {
    case 'FIRMADO':
      return paso.firmadoEn ? `Firmado el ${momento(paso.firmadoEn)}` : 'Firmado';
    case 'EN_TURNO':
      return 'En turno';
    case 'RECHAZADO':
      return 'Rechazado';
    default:
      return 'Pendiente';
  }
}

function Firmas({
  firmas,
  rechazo,
}: {
  firmas: FirmasDelPeriodo;
  rechazo: DistributivoDelPeriodo['rechazoEnFirma'];
}) {
  const idDeLaCadena = useId();
  return (
    <Stack spacing={1}>
      {rechazo && (
        <Alert severity="warning">
          {`Rechazado en el paso ${String(rechazo.orden)} (${nombreDelRol(rechazo.rol)}) por ${rechazo.por} el ${momento(rechazo.en)}. El distributivo volvió a la revisión.`}
        </Alert>
      )}
      {firmas.documento === 'SIN_GENERAR' && (
        <Typography>Todavía no hay documento para firmar</Typography>
      )}
      {firmas.documento === 'EN_CURSO' && <Typography>Se está generando</Typography>}
      {firmas.documento === 'FALLIDA' && <Typography>El documento no se pudo generar</Typography>}
      {firmas.documento === 'GENERADO' && firmas.anulado && !rechazo && (
        <Typography>Las firmas de este documento se anularon.</Typography>
      )}
      {firmas.documento === 'GENERADO' && !firmas.anulado && firmas.cadena.length === 0 && (
        <Typography>La cadena todavía no tiene firmantes</Typography>
      )}
      {firmas.cadena.length > 0 && (
        <>
          <Typography id={idDeLaCadena}>
            {firmas.pendientes === 0
              ? 'No falta ninguna firma'
              : firmas.pendientes === 1
                ? 'Falta 1 firma'
                : `Faltan ${String(firmas.pendientes)} firmas`}
          </Typography>
          <List aria-labelledby={idDeLaCadena} dense disablePadding>
            {firmas.cadena.map((paso) => (
              <ListItem key={paso.orden} disableGutters>
                <ListItemText
                  primary={[
                    `F${String(paso.orden)}`,
                    paso.rotulo,
                    paso.firmante,
                    estadoDelPaso(paso),
                  ]
                    .filter(Boolean)
                    .join(' · ')}
                />
              </ListItem>
            ))}
          </List>
        </>
      )}
    </Stack>
  );
}

function Inconsistencias({
  abiertas,
  periodo,
  conEnlace,
}: {
  abiertas: InconsistenciasAbiertas;
  periodo: string;
  conEnlace: boolean;
}) {
  return (
    <Stack spacing={1}>
      <Typography>
        {abiertas.total === 0
          ? 'No hay inconsistencias abiertas'
          : `${cuantas(abiertas.total, 'abierta', 'abiertas')}: ${cuantas(abiertas.duras, 'dura', 'duras')} y ${cuantas(abiertas.blandas, 'blanda', 'blandas')} sin justificar`}
      </Typography>
      {conEnlace && (
        <Link component={RouterLink} to={`/inconsistencias?periodo=${encodeURIComponent(periodo)}`}>
          Ver el panel de inconsistencias
        </Link>
      )}
    </Stack>
  );
}

export function EstadoDelPeriodo() {
  useTitulo('Estado del periodo');
  const sesion = useSesionActual();
  const periodos = usePeriodos();
  const [periodo, elegir] = usePeriodoDelDashboard(periodos.data);
  const estado = useEstadoDelPeriodo(periodo);
  const [anuncio, setAnuncio] = useState('');
  const datos = estado.data;
  const delPeriodo = periodos.data?.find((uno) => uno.codigo === periodo);
  const sinCargar = (seccion: Seccion) => datos?.seccionesSinCargar.includes(seccion) ?? false;

  const actualizar = async () => {
    setAnuncio('');
    const resultado = await estado.refetch();
    if (resultado.isSuccess) {
      setAnuncio('Estado actualizado');
    }
  };

  return (
    <>
      <PestanasDelDashboard periodo={periodo} />
      <Typography component="h1" variant="h4" gutterBottom>
        Estado del periodo
      </Typography>
      {periodos.error && <AvisoDeError mensaje={traducirError(periodos.error)} />}
      {periodos.data?.length === 0 && (
        <Alert severity="info" role="status" sx={{ my: 2 }}>
          Todavía no hay periodos académicos.
        </Alert>
      )}
      {periodos.data && periodos.data.length > 0 && (
        <TextField
          select
          label="Periodo"
          value={periodo ?? ''}
          onChange={(evento) => {
            setAnuncio('');
            elegir(evento.target.value);
          }}
          slotProps={SELECCION}
          sx={{ my: 1, minWidth: 280, display: 'block' }}
        >
          {periodos.data.map((uno) => (
            <option key={uno.codigo} value={uno.codigo}>
              {`${uno.codigo} · ${NOMBRE_DEL_ESTADO[uno.estado]}`}
            </option>
          ))}
        </TextField>
      )}
      {periodo && (
        <Stack direction="row" spacing={2} sx={{ alignItems: 'center', my: 1 }}>
          {datos && (
            <Typography>{`Consultado a las ${HORA.format(new Date(datos.consultadoEn))}`}</Typography>
          )}
          <Button variant="outlined" disabled={estado.isFetching} onClick={() => void actualizar()}>
            Actualizar
          </Button>
        </Stack>
      )}
      <Typography
        role="status"
        aria-live="polite"
        sx={anuncio ? { my: 1 } : { display: 'contents' }}
      >
        {anuncio}
      </Typography>
      {estado.error && <AvisoDeError mensaje={traducirError(estado.error)} />}
      {datos && !datos.creado && (
        <Stack spacing={1} sx={{ my: 2 }}>
          {delPeriodo && (
            <Typography>{`Estado del periodo académico: ${NOMBRE_DEL_ESTADO[delPeriodo.estado]}`}</Typography>
          )}
          <Alert severity="info" role="status">
            Este periodo todavía no tiene distributivo.
          </Alert>
        </Stack>
      )}
      {datos?.creado && periodo && (
        <>
          <TituloDeSeccion>Distributivo</TituloDeSeccion>
          {sinCargar('FLUJO') ? (
            <AvisoDeError mensaje={SIN_CARGAR} gravedad="warning" />
          ) : (
            datos.distributivo && (
              <Distributivo distributivo={datos.distributivo} periodo={delPeriodo} />
            )
          )}
          <TituloDeSeccion>Firmas</TituloDeSeccion>
          {sinCargar('FIRMAS') ? (
            <AvisoDeError mensaje={SIN_CARGAR} gravedad="warning" />
          ) : (
            datos.firmas && (
              <Firmas firmas={datos.firmas} rechazo={datos.distributivo?.rechazoEnFirma} />
            )
          )}
          {(sinCargar('INCONSISTENCIAS') || datos.inconsistencias) && (
            <TituloDeSeccion>Inconsistencias abiertas</TituloDeSeccion>
          )}
          {sinCargar('INCONSISTENCIAS') ? (
            <AvisoDeError mensaje={SIN_CARGAR} gravedad="warning" />
          ) : (
            datos.inconsistencias && (
              <Inconsistencias
                abiertas={datos.inconsistencias}
                periodo={periodo}
                conEnlace={tieneAlguno(sesion.data?.permisos, LECTURA_DEL_PANEL)}
              />
            )
          )}
        </>
      )}
    </>
  );
}
