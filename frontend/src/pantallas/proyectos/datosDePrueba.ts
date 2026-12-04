// Proyectos de prueba para la pantalla «Proyectos» (F03-H05). Los datos son ficticios (RNF-SEG-06).
import type { ActividadesPosibles } from '../actividades/consultas';
import type { PlanificacionDeUnidad, Proyecto } from './consultas';

export const INVESTIGACION: Proyecto = {
  codigo: 'INV-2025-01',
  nombre: 'Prototipo de monitoreo IoT',
  tipo: 'INVESTIGACION',
  carreras: ['550613A01-P-0301'],
  nombresDeCarreras: [
    { codigo: '550613A01-P-0301', nombre: 'DESARROLLO DE SOFTWARE', siglas: 'DS' },
  ],
  resolucionOcs: 'RES-OCS-PRUEBA-2025-040',
  fechaResolucion: '2025-03-20',
  estado: 'EN_EJECUCION',
  vigenciaInicio: '2025-04-01',
  vigenciaFin: '2026-12-31',
  director: '0109990010',
  nombreDelDirector: 'PERALTA MALDONADO JUAN ANDRES',
  participantes: [
    {
      docente: '0109990010',
      nombre: 'PERALTA MALDONADO JUAN ANDRES',
      rol: 'DIRECTOR',
      horas: 14,
    },
    {
      docente: '0109990028',
      nombre: 'CABRERA VAZQUEZ ANA GABRIELA',
      rol: 'INVESTIGADOR',
      horas: 10,
    },
  ],
  horasAprobadas: 24,
  asignable: true,
  motivos: [],
};

export const PRACTICAS_FUERA_DE_VIGENCIA: Proyecto = {
  ...INVESTIGACION,
  codigo: 'PPP-2026-DS',
  nombre: 'Prácticas de Desarrollo de Software',
  tipo: 'PRACTICAS_PREPROFESIONALES',
  estado: 'SUSPENDIDO',
  vigenciaInicio: '2026-04-06',
  vigenciaFin: '2026-08-14',
  participantes: [
    {
      docente: '0109990010',
      nombre: 'PERALTA MALDONADO JUAN ANDRES',
      rol: 'TUTOR_PRACTICAS',
      horas: 2.5,
    },
  ],
  horasAprobadas: 2.5,
  asignable: false,
  motivos: ['ESTADO', 'VIGENCIA'],
};

/** Un proyecto de vinculación aprobado cuya vigencia no se cruza con el periodo (F08-H01). */
export const VINCULACION_FUERA_DE_VIGENCIA: Proyecto = {
  ...INVESTIGACION,
  codigo: 'VIN-2026-02',
  nombre: 'Mejoramiento de viviendas rurales',
  tipo: 'VINCULACION',
  estado: 'APROBADO',
  vigenciaInicio: '2026-04-01',
  vigenciaFin: '2026-08-31',
  asignable: false,
  motivos: ['VIGENCIA'],
};

// --- F08-H02, D-125: la planificación de la unidad ---

/** El proyecto de investigación con su unidad, como lo ve el Gestor. */
export const INVESTIGACION_DE_LA_UNIDAD: Proyecto = { ...INVESTIGACION, unidad: 'G-INV' };

/** Las prácticas de una carrera con su unidad, asignables, con un solo participante. */
export const PRACTICAS_DE_LA_UNIDAD: Proyecto = {
  ...PRACTICAS_FUERA_DE_VIGENCIA,
  estado: 'EN_EJECUCION',
  asignable: true,
  motivos: [],
  unidad: 'G-VIN',
};

/** La planificación de G-INV, abierta: CABRERA tiene 4 h confirmadas y 2 h de TDS. */
export const PLANIFICACION_ABIERTA: PlanificacionDeUnidad = {
  creado: true,
  etapaAbierta: true,
  confirmaciones: [
    {
      docente: '0109990028',
      nombreDocente: 'CABRERA VAZQUEZ ANA GABRIELA',
      actividad: '141-a',
      nombreActividad: 'Investigar en un proyecto',
      componente: 'INVESTIGACION',
      proyecto: 'INV-2025-01',
      nombreProyecto: 'Prototipo de monitoreo IoT',
      horas: 4,
    },
  ],
  deLasCarreras: [{ docente: '0109990028', proyecto: 'INV-2025-01', carrera: 'TDS', horas: 2 }],
};

/** Lo que el catálogo ofrece al director: dos actividades de investigación y una de vinculación. */
export const POSIBLES_DEL_DIRECTOR: ActividadesPosibles = {
  docente: '0109990010',
  actividades: [
    {
      actividad: '141-a',
      nombre: 'Investigar en un proyecto',
      componente: 'INVESTIGACION',
      disponible: true,
      exigeProyecto: true,
      proyectos: [{ codigo: 'INV-2025-01', nombre: 'Prototipo de monitoreo IoT' }],
    },
    {
      actividad: '141-b',
      nombre: 'Dirigir un proyecto de investigación',
      componente: 'INVESTIGACION',
      disponible: true,
      exigeProyecto: true,
      proyectos: [{ codigo: 'INV-2025-01', nombre: 'Prototipo de monitoreo IoT' }],
    },
    {
      actividad: '142-a',
      nombre: 'Vincular con la sociedad',
      componente: 'VINCULACION',
      disponible: true,
      exigeProyecto: true,
      proyectos: [{ codigo: 'VIN-2026-02', nombre: 'Mejoramiento de viviendas rurales' }],
    },
  ],
};

/** Para las prácticas, el catálogo ofrece una sola actividad. */
export const POSIBLES_DEL_TUTOR: ActividadesPosibles = {
  docente: '0109990010',
  actividades: [
    {
      actividad: '142-c',
      nombre: 'Tutorar prácticas preprofesionales',
      componente: 'VINCULACION',
      disponible: true,
      exigeProyecto: true,
      proyectos: [{ codigo: 'PPP-2026-DS', nombre: 'Prácticas de Desarrollo de Software' }],
    },
  ],
};
