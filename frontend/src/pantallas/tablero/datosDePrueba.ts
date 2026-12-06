// Respuestas del Dashboard para las pruebas del tablero (contratos/dashboard, D-132). El escenario
// del issue: el distributivo en firma con la versión 1, F1 firmada, F2 en turno y F3 pendiente.
export const CONSULTADO_EN = '2026-12-05T21:40:00Z';

export const CARRERAS = [
  { codigo: 'DSW', nombre: 'Desarrollo de Software', sede: 'S01', nombreDeSede: 'Matriz Cuenca' },
  { codigo: 'CON', nombre: 'Contabilidad', sede: 'S01', nombreDeSede: 'Matriz Cuenca' },
  { codigo: 'RED', nombre: 'Redes', sede: 'S02', nombreDeSede: 'Extensión Azogues' },
];

// Las etapas activas del periodo, en orden: sin la de las unidades ni la remisión zonal.
export const ETAPAS = [
  { etapa: 'BORRADOR_CARRERA', nombre: 'Borrador de las carreras', plazoDias: 10 },
  { etapa: 'EN_CONSOLIDACION', nombre: 'Consolidación', plazoDias: 1 },
  { etapa: 'EN_REVISION_VRA', nombre: 'Revisión del Vicerrectorado', plazoDias: 1 },
  { etapa: 'CONGELADO_EN_FIRMA', nombre: 'En firma', plazoDias: 5 },
  { etapa: 'EN_OCS', nombre: 'Consejo Superior', plazoDias: 3 },
  { etapa: 'APROBADO', nombre: 'Aprobado', plazoDias: 2 },
  { etapa: 'PUBLICADO', nombre: 'Publicado' },
];

export const TRAMOS = [
  {
    etapa: 'BORRADOR_CARRERA',
    nombreDeEtapa: 'Borrador de las carreras',
    version: 1,
    llegada: '2026-12-01T14:00:00Z',
    salida: '2026-12-03T15:00:00Z',
    plazo: { dias: 10, fechaLimite: '2026-12-11', estado: 'A_TIEMPO', diasVencidos: 0 },
  },
  {
    etapa: 'EN_CONSOLIDACION',
    nombreDeEtapa: 'Consolidación',
    version: 1,
    llegada: '2026-12-03T15:00:00Z',
    salida: '2026-12-04T15:00:00Z',
    plazo: { dias: 1, fechaLimite: '2026-12-04', estado: 'VENCE_HOY', diasVencidos: 0 },
  },
  {
    etapa: 'EN_REVISION_VRA',
    nombreDeEtapa: 'Revisión del Vicerrectorado',
    version: 1,
    llegada: '2026-12-04T15:00:00Z',
    salida: '2026-12-05T16:00:00Z',
    plazo: { dias: 1, fechaLimite: '2026-12-03', estado: 'VENCIDO', diasVencidos: 2 },
  },
  {
    etapa: 'CONGELADO_EN_FIRMA',
    nombreDeEtapa: 'En firma',
    version: 1,
    llegada: '2026-12-05T16:00:00Z',
    plazo: { dias: 5, fechaLimite: '2026-12-10', estado: 'A_TIEMPO', diasVencidos: 0 },
  },
];

export const EVENTOS = [
  {
    tipo: 'ENVIO_PARCIAL',
    desde: 'BORRADOR_CARRERA',
    hacia: 'BORRADOR_CARRERA',
    carrera: 'DSW',
    version: 1,
    quien: 'coordinacion.demo',
    nombre: 'Coordinación (demo)',
    rol: 'COORDINADOR_CARRERA',
    momento: '2026-12-02T15:00:00Z',
  },
  {
    tipo: 'ENVIO_PARCIAL',
    desde: 'BORRADOR_CARRERA',
    hacia: 'EN_CONSOLIDACION',
    carrera: 'RED',
    version: 1,
    quien: 'otra.coordinacion',
    nombre: 'otra.coordinacion',
    rol: 'COORDINADOR_CARRERA',
    momento: '2026-12-03T15:00:00Z',
  },
  {
    tipo: 'PASO_DE_ETAPA',
    desde: 'EN_CONSOLIDACION',
    hacia: 'EN_REVISION_VRA',
    version: 1,
    quien: 'consolidacion.demo',
    nombre: 'Consolidación (demo)',
    rol: 'RESPONSABLE_CONSOLIDACION',
    momento: '2026-12-04T15:00:00Z',
  },
  {
    tipo: 'PASO_DE_ETAPA',
    desde: 'EN_REVISION_VRA',
    hacia: 'CONGELADO_EN_FIRMA',
    version: 1,
    quien: 'vicerrectorado.demo',
    nombre: 'Vicerrectorado (demo)',
    rol: 'VICERRECTOR',
    momento: '2026-12-05T16:00:00Z',
  },
];

export const FIRMAS = [
  {
    version: 1,
    anulada: false,
    rechazada: false,
    pasos: [
      {
        orden: 1,
        rotulo: 'Elaborado por',
        firmante: 'PEREZ ANA',
        estado: 'FIRMADO',
        firmadoEn: '2026-12-05T16:10:00Z',
      },
      { orden: 2, rotulo: 'Revisado por', firmante: 'LOPEZ LUIS', estado: 'EN_TURNO' },
      { orden: 3, rotulo: 'Aprobado por', estado: 'PENDIENTE' },
    ],
  },
];

export const RECORRIDO = {
  periodo: '2026-2',
  consultadoEn: CONSULTADO_EN,
  creado: true,
  seccionesSinCargar: [],
  carreras: CARRERAS,
  etapas: ETAPAS,
  tramos: TRAMOS,
  eventos: EVENTOS,
  firmas: FIRMAS,
};

export const SIN_DISTRIBUTIVO = {
  periodo: '2026-2',
  consultadoEn: CONSULTADO_EN,
  creado: false,
  seccionesSinCargar: [],
};

// El avance por carrera (D-133): DSW y RED enviaron, CON sigue en elaboración; las inconsistencias
// de cada carrera y una del periodo, sin carrera.
export const AVANCE = {
  periodo: '2026-2',
  consultadoEn: CONSULTADO_EN,
  creado: true,
  seccionesSinCargar: [],
  parciales: [
    { carrera: 'CON', nombre: 'CON', estado: 'EN_ELABORACION' },
    { carrera: 'DSW', nombre: 'DSW', estado: 'ENVIADO' },
    { carrera: 'RED', nombre: 'RED', estado: 'ENVIADO' },
  ],
  inconsistencias: {
    version: 1,
    carreras: [
      { carrera: 'DSW', duras: 1, blandas: 2, justificadas: 0 },
      { carrera: 'RED', duras: 0, blandas: 1, justificadas: 1 },
      { duras: 1, blandas: 0, justificadas: 0 },
    ],
  },
};

export const AVANCE_SIN_DISTRIBUTIVO = {
  periodo: '2026-2',
  consultadoEn: CONSULTADO_EN,
  creado: false,
  seccionesSinCargar: [],
};

// La carga docente (D-134): a ALVAREZ le sobran 2 h; a BRAVO le faltan 4 h y a DUTAN, que no tiene
// asignaciones, todo su límite; CEDILLO está en su límite; VEGA ya no está activo. Sin filtros:
// DSW 45,5 h, RED 40 h, CON 13,5 h y 2 h sin carrera; 101 h en total.
export const CARGA = {
  periodo: '2026-2',
  consultadoEn: CONSULTADO_EN,
  creado: true,
  seccionesSinCargar: [],
  carga: {
    version: 1,
    docentes: [
      {
        nombre: 'ALVAREZ PEDRO',
        dedicacion: 'TC',
        horasContratadas: 40,
        limite: 40,
        asignadas: 42,
        faltan: 0,
        sobran: 2,
        carreraBase: 'DSW',
        clase: [{ carrera: 'DSW', horas: 22 }],
        noLectivas: 20,
      },
      {
        nombre: 'BRAVO LUCIA',
        dedicacion: 'MT',
        horasContratadas: 20,
        limite: 20,
        asignadas: 16,
        faltan: 4,
        sobran: 0,
        carreraBase: 'CON',
        clase: [
          { carrera: 'CON', horas: 10 },
          { carrera: 'DSW', horas: 2.5 },
        ],
        noLectivas: 3.5,
      },
      {
        nombre: 'CEDILLO ANA',
        dedicacion: 'TC',
        horasContratadas: 40,
        limite: 40,
        asignadas: 40,
        faltan: 0,
        sobran: 0,
        carreraBase: 'RED',
        clase: [{ carrera: 'RED', horas: 20 }],
        noLectivas: 20,
      },
      {
        nombre: 'DUTAN JOSE',
        dedicacion: 'TP',
        horasContratadas: 10,
        limite: 10,
        asignadas: 0,
        faltan: 10,
        sobran: 0,
        carreraBase: 'RED',
        clase: [],
        noLectivas: 0,
      },
      {
        nombre: 'VEGA LUIS',
        asignadas: 3,
        clase: [{ carrera: 'DSW', horas: 1 }],
        noLectivas: 2,
      },
    ],
  },
};

// Un distributivo sin propuestas ni actividades: todos en 0 h.
export const CARGA_SIN_ASIGNAR = {
  ...CARGA,
  carga: {
    version: 1,
    docentes: [
      {
        nombre: 'DUTAN JOSE',
        dedicacion: 'TP',
        horasContratadas: 10,
        limite: 10,
        asignadas: 0,
        faltan: 10,
        sobran: 0,
        carreraBase: 'RED',
        clase: [],
        noLectivas: 0,
      },
    ],
  },
};
