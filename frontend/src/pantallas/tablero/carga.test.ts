import { describe, expect, it } from 'vitest';
import {
  diferencia,
  docentesVisibles,
  fueraDeLaPolitica,
  horas,
  horasPorCarrera,
  horasPorDedicacion,
  indicadoresDeCarga,
  sinCargaAsignada,
} from './carga';
import type { CargaDocente } from './consultas';
import { CARGA, CARGA_SIN_ASIGNAR, CARRERAS } from './datosDePrueba';

const CARGA_DOCENTE = CARGA.carga as CargaDocente;
const DSW = CARRERAS.filter((una) => una.codigo === 'DSW');
const RED = CARRERAS.filter((una) => una.codigo === 'RED');

describe('la carga docente (D-134)', () => {
  it('dice las horas con hasta dos decimales y coma decimal', () => {
    expect(horas(22.5)).toBe('22,5 h');
    expect(horas(1 / 3)).toBe('0,33 h');
    expect(horas(40)).toBe('40 h');
  });

  it('sin filtros, las barras por carrera suman el total, con «Sin carrera» al final', () => {
    const docentes = docentesVisibles(CARGA_DOCENTE, CARRERAS, true);
    const filas = horasPorCarrera(docentes, CARRERAS, true);

    expect(filas).toEqual([
      { codigo: 'DSW', nombre: 'Desarrollo de Software', clase: 25.5, noLectivas: 20 },
      { codigo: 'RED', nombre: 'Redes', clase: 20, noLectivas: 20 },
      { codigo: 'CON', nombre: 'Contabilidad', clase: 10, noLectivas: 3.5 },
      { nombre: 'Sin carrera', clase: 0, noLectivas: 2 },
    ]);
    const total = filas.reduce((suma, una) => suma + una.clase + una.noLectivas, 0);
    expect(total).toBe(indicadoresDeCarga(docentes).asignadas);
  });

  it('con una carrera, los docentes con clase en ella o con ella de base, y solo sus horas', () => {
    const docentes = docentesVisibles(CARGA_DOCENTE, DSW, false);

    expect(docentes.map((uno) => uno.nombre)).toEqual([
      'ALVAREZ PEDRO',
      'BRAVO LUCIA',
      'VEGA LUIS',
    ]);
    expect(horasPorCarrera(docentes, DSW, false)).toEqual([
      { codigo: 'DSW', nombre: 'Desarrollo de Software', clase: 25.5, noLectivas: 20 },
    ]);
    expect(horasPorDedicacion(docentes, DSW, false)).toEqual([
      { dedicacion: 'TC', nombre: 'Tiempo completo', docentes: 1, clase: 22, noLectivas: 20 },
      { dedicacion: 'MT', nombre: 'Medio tiempo', docentes: 1, clase: 2.5, noLectivas: 0 },
      { dedicacion: 'TP', nombre: 'Tiempo parcial', docentes: 0, clase: 0, noLectivas: 0 },
      { nombre: 'Sin dedicación vigente', docentes: 1, clase: 1, noLectivas: 0 },
    ]);
  });

  it('cuenta a un activo sin asignaciones por su carrera base', () => {
    const docentes = docentesVisibles(CARGA_DOCENTE, RED, false);

    expect(docentes.map((uno) => uno.nombre)).toEqual(['CEDILLO ANA', 'DUTAN JOSE']);
    expect(indicadoresDeCarga(docentes)).toEqual({
      docentes: 2,
      asignadas: 40,
      limites: 50,
      conFaltan: 1,
      faltan: 10,
      conSobran: 0,
      sobran: 0,
    });
  });

  it('pone primero a los que les sobran y después a los que les faltan, de más a menos', () => {
    const fuera = fueraDeLaPolitica(CARGA_DOCENTE.docentes);

    expect(fuera.map((uno) => `${uno.nombre}: ${diferencia(uno)}`)).toEqual([
      'ALVAREZ PEDRO: Sobran 2 h',
      'DUTAN JOSE: Faltan 10 h',
      'BRAVO LUCIA: Faltan 4 h',
    ]);
  });

  it('sin filtros, los indicadores de todos', () => {
    expect(indicadoresDeCarga(CARGA_DOCENTE.docentes)).toEqual({
      docentes: 5,
      asignadas: 101,
      limites: 110,
      conFaltan: 2,
      faltan: 14,
      conSobran: 1,
      sobran: 2,
    });
  });

  it('sabe cuándo todavía no hay carga asignada', () => {
    expect(sinCargaAsignada(CARGA_DOCENTE)).toBe(false);
    expect(sinCargaAsignada(CARGA_SIN_ASIGNAR.carga as CargaDocente)).toBe(true);
  });
});
