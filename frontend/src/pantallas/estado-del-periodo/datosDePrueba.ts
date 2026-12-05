// Respuestas del Dashboard para las pruebas de «Estado del periodo» (contratos/dashboard, F02-H03).
// El escenario del issue: el distributivo en firma, F1 firmada, F2 en turno y F3 pendiente.
export const CONSULTADO_EN = '2026-12-05T21:40:00Z';

export const DISTRIBUTIVO = {
  etapa: 'CONGELADO_EN_FIRMA',
  nombreDeEtapa: 'En firma',
  version: 2,
  plazo: { fechaLimite: '2026-12-12', estado: 'A_TIEMPO' },
  parciales: [
    { carrera: 'CON', nombre: 'Contabilidad', estado: 'DEVUELTO' },
    { carrera: 'DSW', nombre: 'Desarrollo de Software', estado: 'ENVIADO' },
    { carrera: 'RED', nombre: 'Redes', estado: 'ENVIADO' },
  ],
};

export const FIRMAS = {
  documento: 'GENERADO',
  version: 2,
  anulado: false,
  pendientes: 2,
  cadena: [
    {
      orden: 1,
      rotulo: 'Elaborado por',
      firmante: 'PEREZ ANA',
      estado: 'FIRMADO',
      firmadoEn: '2026-12-03T15:00:00Z',
    },
    { orden: 2, rotulo: 'Revisado por', estado: 'EN_TURNO' },
    { orden: 3, rotulo: 'Aprobado por', estado: 'PENDIENTE' },
  ],
};

export const INCONSISTENCIAS = { version: 2, duras: 2, blandas: 3, total: 5 };

export const ESTADO = {
  periodo: '2026-2',
  consultadoEn: CONSULTADO_EN,
  creado: true,
  seccionesSinCargar: [],
  distributivo: DISTRIBUTIVO,
  firmas: FIRMAS,
  inconsistencias: INCONSISTENCIAS,
};

export const SIN_DISTRIBUTIVO = {
  periodo: '2026-2',
  consultadoEn: CONSULTADO_EN,
  creado: false,
  seccionesSinCargar: [],
};
