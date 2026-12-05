// Las funcionalidades del MDD y los tipos de permiso en español (D-65), para mostrarlos al usuario.
// El token y la API usan los códigos; la pantalla «Roles» toma los nombres de la API, y «Tus
// funciones» de aquí, en el mismo orden que contratos/roles.
import type { components } from '../api/generado/roles';

export type TipoDePermiso = components['schemas']['TipoDePermiso'];

/** Los tipos de permiso en su orden, con su nombre en minúsculas (RF-02). */
export const TIPOS_DE_PERMISO: readonly { tipo: TipoDePermiso; nombre: string }[] = [
  { tipo: 'LECTURA', nombre: 'lectura' },
  { tipo: 'ESCRITURA', nombre: 'escritura' },
  { tipo: 'APROBACION', nombre: 'aprobación' },
  { tipo: 'FIRMA', nombre: 'firma' },
];

/** Las 17 funcionalidades de V2__matriz_d16.sql y V10__acuses_lectura.sql (D-123), en su orden. */
export const FUNCIONALIDADES: readonly { codigo: string; nombre: string }[] = [
  { codigo: 'USUARIOS_ROLES', nombre: 'Usuarios y roles' },
  { codigo: 'PARAMETROS', nombre: 'Parámetros y normativa' },
  { codigo: 'CATALOGOS', nombre: 'Catálogos y datos maestros' },
  { codigo: 'FLUJO_FIRMAS', nombre: 'Flujo y árbol de firmas' },
  { codigo: 'BITACORA', nombre: 'Bitácora' },
  { codigo: 'CARGAS', nombre: 'Cargas de datos' },
  { codigo: 'DOCENTES', nombre: 'Docentes' },
  { codigo: 'OFERTA', nombre: 'Oferta y propuesta de docentes' },
  { codigo: 'PROYECTOS', nombre: 'Proyectos y horas de participantes' },
  { codigo: 'CONSOLIDACION', nombre: 'Consolidación e informe sustentado' },
  { codigo: 'DISTRIBUTIVO', nombre: 'Distributivo del periodo' },
  { codigo: 'REPORTES', nombre: 'Reportes' },
  { codigo: 'VOTACION_OCS', nombre: 'Votación del OCS' },
  { codigo: 'RESOLUCION_OCS', nombre: 'Resolución del OCS' },
  { codigo: 'PUBLICACION', nombre: 'Publicación del distributivo' },
  { codigo: 'MI_DISTRIBUTIVO', nombre: 'Mi distributivo' },
  { codigo: 'ACUSES', nombre: 'Acuses' },
];

/** El nombre en minúsculas de un tipo de permiso. */
export function nombreDelTipo(tipo: TipoDePermiso): string {
  return TIPOS_DE_PERMISO.find((candidato) => candidato.tipo === tipo)?.nombre ?? tipo;
}

/**
 * Quién lee la estructura orgánica y las carreras y mallas: quien lee el distributivo o los
 * catálogos (D-70, F03-H02). Lo comparten las rutas y las entradas del menú.
 */
export const LECTURA_DE_LA_ESTRUCTURA: readonly { funcionalidad: string; tipo: TipoDePermiso }[] = [
  { funcionalidad: 'DISTRIBUTIVO', tipo: 'LECTURA' },
  { funcionalidad: 'CATALOGOS', tipo: 'LECTURA' },
];

/**
 * Quién lee la oferta del periodo: quien lee la oferta, el distributivo o los catálogos (D-70,
 * F03-H03). La mantienen los mismos que las carreras.
 */
export const LECTURA_DE_LA_OFERTA: readonly { funcionalidad: string; tipo: TipoDePermiso }[] = [
  { funcionalidad: 'OFERTA', tipo: 'LECTURA' },
  { funcionalidad: 'DISTRIBUTIVO', tipo: 'LECTURA' },
  { funcionalidad: 'CATALOGOS', tipo: 'LECTURA' },
];

/**
 * Quién mantiene las carreras, sus mallas y sus asignaturas: el Administrador o el Vicerrector
 * (D-70, F03-H02).
 */
export const ESCRITURA_DE_LAS_CARRERAS: readonly { funcionalidad: string; tipo: TipoDePermiso }[] =
  [
    { funcionalidad: 'CATALOGOS', tipo: 'ESCRITURA' },
    { funcionalidad: 'DISTRIBUTIVO', tipo: 'ESCRITURA' },
  ];

/**
 * Quién propone docentes: quien escribe «Oferta y propuesta de docentes» (F06-H03). Es el
 * Coordinador de carrera, sobre su carrera; el servidor aplica ese alcance (D-64).
 */
export const ESCRITURA_DE_LA_PROPUESTA: readonly {
  funcionalidad: string;
  tipo: TipoDePermiso;
}[] = [{ funcionalidad: 'OFERTA', tipo: 'ESCRITURA' }];

/** Quién abre el panel de inconsistencias (D-87). Lo comparten la ruta y la entrada del menú. */
/** Quién ve y quién carga la configuración del flujo (F12-H01). */
export const LECTURA_DEL_FLUJO: readonly { funcionalidad: string; tipo: TipoDePermiso }[] = [
  { funcionalidad: 'FLUJO_FIRMAS', tipo: 'LECTURA' },
];
export const ESCRITURA_DEL_FLUJO: readonly { funcionalidad: string; tipo: TipoDePermiso }[] = [
  { funcionalidad: 'FLUJO_FIRMAS', tipo: 'ESCRITURA' },
];

/**
 * Quién abre «Resolución del OCS» (F15-H01, D-107): quien lee o registra la resolución. Lo comparten
 * la ruta y la entrada del menú.
 */
export const RESOLUCION_DEL_OCS: readonly { funcionalidad: string; tipo: TipoDePermiso }[] = [
  { funcionalidad: 'RESOLUCION_OCS', tipo: 'LECTURA' },
  { funcionalidad: 'RESOLUCION_OCS', tipo: 'ESCRITURA' },
];

/**
 * Quién abre «Exportación a SIGA» (F19-H01, D-119): solo la Secretaría general académica, que
 * publica, genera el CSV y carga el layout de exportación. Lo comparten la ruta y el menú.
 */
export const EXPORTACION_A_SIGA: readonly { funcionalidad: string; tipo: TipoDePermiso }[] = [
  { funcionalidad: 'PUBLICACION', tipo: 'APROBACION' },
];

/** Quién firma algún paso del árbol (F14-H01): su entrada «Pendientes de firma» y su ruta. */
export const FIRMA_DEL_DISTRIBUTIVO: readonly { funcionalidad: string; tipo: TipoDePermiso }[] = [
  { funcionalidad: 'DISTRIBUTIVO', tipo: 'FIRMA' },
];

export const LECTURA_DEL_PANEL: readonly { funcionalidad: string; tipo: TipoDePermiso }[] = [
  { funcionalidad: 'CONSOLIDACION', tipo: 'LECTURA' },
  { funcionalidad: 'DISTRIBUTIVO', tipo: 'ESCRITURA' },
];

/** Quién justifica en el panel: Consolidación, no quien solo lo lee (D-87). */
export const ESCRITURA_DEL_PANEL: readonly { funcionalidad: string; tipo: TipoDePermiso }[] = [
  { funcionalidad: 'CONSOLIDACION', tipo: 'ESCRITURA' },
];

/**
 * Quién lee los docentes con su ficha académica: quien lee los docentes, el distributivo o los
 * catálogos (D-70, F03-H04). Lo comparten la ruta y la entrada del menú. También leen así los
 * cargos (F03-H05). Los proyectos suman «Proyectos y horas de participantes: lectura»: ver
 * {@link LECTURA_DE_LOS_PROYECTOS}.
 */
export const LECTURA_DE_LOS_DOCENTES: readonly { funcionalidad: string; tipo: TipoDePermiso }[] = [
  { funcionalidad: 'DOCENTES', tipo: 'LECTURA' },
  { funcionalidad: 'DISTRIBUTIVO', tipo: 'LECTURA' },
  { funcionalidad: 'CATALOGOS', tipo: 'LECTURA' },
];

/**
 * Quién lee los proyectos: quien lee los docentes, más «Proyectos y horas de participantes:
 * lectura», la del Gestor de investigación o de vinculación, que el servidor limita a los de su
 * unidad (F08-H01, D-124). Lo comparten la ruta y la entrada del menú.
 */
export const LECTURA_DE_LOS_PROYECTOS: readonly { funcionalidad: string; tipo: TipoDePermiso }[] = [
  ...LECTURA_DE_LOS_DOCENTES,
  { funcionalidad: 'PROYECTOS', tipo: 'LECTURA' },
];

/**
 * Quién confirma las horas de los participantes en la planificación de su unidad: el Gestor de
 * investigación o de vinculación (F08-H02, D-125).
 */
export const CONFIRMACION_DE_HORAS: readonly { funcionalidad: string; tipo: TipoDePermiso }[] = [
  { funcionalidad: 'PROYECTOS', tipo: 'ESCRITURA' },
];

/**
 * Quién mantiene los docentes, sus cargos y los proyectos: Talento Humano, el Administrador o el
 * Vicerrector (D-70, F03-H04, F03-H05).
 */
export const ESCRITURA_DE_LOS_DOCENTES: readonly { funcionalidad: string; tipo: TipoDePermiso }[] =
  [
    { funcionalidad: 'DOCENTES', tipo: 'ESCRITURA' },
    { funcionalidad: 'CATALOGOS', tipo: 'ESCRITURA' },
    { funcionalidad: 'DISTRIBUTIVO', tipo: 'ESCRITURA' },
  ];

/**
 * Quién descarga las plantillas de carga: quien lee las cargas o el distributivo (D-70, F01-H01).
 * Lo comparten la ruta y la entrada del menú.
 */
export const DESCARGA_DE_PLANTILLAS: readonly { funcionalidad: string; tipo: TipoDePermiso }[] = [
  { funcionalidad: 'CARGAS', tipo: 'LECTURA' },
  { funcionalidad: 'DISTRIBUTIVO', tipo: 'LECTURA' },
];

/**
 * Quién ve el tablero de preparación del periodo: quien lee el distributivo o las cargas (D-70,
 * F02-H02). Lo comparten la ruta y la entrada del menú.
 */
export const PREPARACION_DEL_PERIODO: readonly { funcionalidad: string; tipo: TipoDePermiso }[] = [
  { funcionalidad: 'DISTRIBUTIVO', tipo: 'LECTURA' },
  { funcionalidad: 'CARGAS', tipo: 'LECTURA' },
];

/**
 * Quién abre el estado del periodo (F02-H03, D-17, D-130): quien lee el distributivo sobre toda la
 * institución. El coordinador, que lo lee solo sobre su carrera, no. Lo comparten la ruta y la
 * entrada del menú.
 */
export const ESTADO_DEL_PERIODO: readonly {
  funcionalidad: string;
  tipo: TipoDePermiso;
  sobreTodo: boolean;
}[] = [{ funcionalidad: 'DISTRIBUTIVO', tipo: 'LECTURA', sobreTodo: true }];
