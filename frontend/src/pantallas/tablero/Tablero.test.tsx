// La pestaña «Tablero» (historia 1 de D-131, D-132): los filtros en la dirección, los días en
// cada etapa con su tabla y el recorrido como árbol, con cada sección que no se pudo cargar dicha
// aparte.
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, beforeAll, beforeEach, describe, expect, it } from 'vitest';
import { instalarApiSimulada, json, type ApiSimulada } from '../../pruebas/apiSimulada';
import { montarSpa } from '../../pruebas/montarSpa';
import { cerrarSesion, iniciarSesion } from '../../sesion/almacen';
import { PERIODOS } from '../periodos/datosDePrueba';
import {
  AVANCE,
  CARGA,
  CARGA_SIN_ASIGNAR,
  EVENTOS,
  FIRMAS,
  RECORRIDO,
  SIN_DISTRIBUTIVO,
  TRAMOS,
} from './datosDePrueba';

const VICERRECTOR = ['DISTRIBUTIVO:LECTURA', 'DISTRIBUTIVO:ESCRITURA'];
const RUTA = '/api/dashboard/periodos/2026-2/recorrido';
const AVANCE_RUTA = '/api/dashboard/periodos/2026-2/avance';
const CARGA_RUTA = '/api/dashboard/periodos/2026-2/carga';
// La pestaña de la carga docente (D-134).
const CARGA_VISTA = '/tablero?vista=carga';
// La pestaña de las etapas, el recorrido y las firmas (D-133).
const ETAPAS = '/tablero?vista=etapas';

// jsdom no mide: el gráfico necesita un ResizeObserver que no haga nada.
beforeAll(() => {
  globalThis.ResizeObserver ??= class {
    observe() {}
    unobserve() {}
    disconnect() {}
  };
});

describe('Tablero', () => {
  let simulada: ApiSimulada;

  beforeEach(() => {
    simulada = instalarApiSimulada();
    simulada.responder('GET', '/api/academico/periodos', json(200, PERIODOS));
    simulada.responder('GET', RUTA, json(200, RECORRIDO));
    simulada.responder('GET', AVANCE_RUTA, json(200, AVANCE));
    simulada.responder('GET', CARGA_RUTA, json(200, CARGA));
    iniciarSesion('cabecera.cuerpo.firma', new Date(Date.now() + 60_000));
  });

  afterEach(() => {
    cerrarSesion('cierre');
  });

  function responder(recorrido: unknown, ruta = RUTA) {
    simulada.responder('GET', ruta, json(200, recorrido));
  }

  async function abrir(ruta = '/tablero', permisos = VICERRECTOR) {
    simulada.responder(
      'GET',
      '/api/usuarios/sesion',
      json(200, { usuario: 'demo', nombre: 'demo (demo)', roles: [], permisos }),
    );
    const montada = montarSpa(ruta);
    await screen.findByRole('heading', { name: 'Tablero', level: 1 });
    return montada;
  }

  function arbol() {
    return screen.findByRole('tree', { name: 'Recorrido del distributivo' });
  }

  async function verEtapas() {
    await userEvent.click(screen.getByRole('tab', { name: 'Etapas y aprobaciones' }));
  }

  async function abrirRama(texto: string | RegExp) {
    await userEvent.click(within(await arbol()).getByText(texto));
  }

  function tarjeta(nombre: string) {
    return screen.getByRole('region', { name: nombre });
  }

  function consultasDelRecorrido() {
    return simulada.peticiones.filter((una) => una.url.includes('/recorrido')).length;
  }

  describe('la pantalla y los filtros', () => {
    it('muestra las pestañas con «Tablero» activa y el periodo en Planificación', async () => {
      await abrir();

      expect(screen.getByRole('tab', { name: 'Tablero' })).toHaveAttribute('aria-selected', 'true');
      await waitFor(() => {
        expect(screen.getByRole('tab', { name: 'Estado del periodo' })).toHaveAttribute(
          'href',
          '/estado-del-periodo?periodo=2026-2',
        );
      });
      expect(screen.getByLabelText('Periodo')).toHaveValue('2026-2');
      expect(await screen.findByLabelText('Unidad')).toHaveValue('');
      expect(screen.getByLabelText('Carrera')).toHaveValue('');
    });

    it('la unidad limita las carreras, queda en la dirección y no vuelve a consultar', async () => {
      const { enrutador } = await abrir();
      await screen.findByRole('region', { name: 'Parciales enviados' });
      const antes = consultasDelRecorrido();

      await userEvent.selectOptions(screen.getByLabelText('Unidad'), 'S02');

      expect(enrutador.state.location.search).toBe('?periodo=2026-2&unidad=S02');
      await verEtapas();
      const carreras = within(screen.getByLabelText('Carrera')).getAllByRole('option');
      expect(carreras.map((una) => una.textContent)).toEqual(['Todas', 'Redes']);
      expect(screen.getByText('Unidad: Extensión Azogues')).toBeVisible();
      await abrirRama(/^Borrador de las carreras/);
      const recorrido = await arbol();
      expect(within(recorrido).getByText('Redes')).toBeVisible();
      expect(within(recorrido).queryByText('Desarrollo de Software')).not.toBeInTheDocument();
      expect(consultasDelRecorrido()).toBe(antes);
    });

    it('abre con la unidad y la carrera de la dirección, y el chip las quita', async () => {
      const { enrutador } = await abrir('/tablero?periodo=2026-2&unidad=S01&carrera=DSW');

      expect(await screen.findByText('Carrera: Desarrollo de Software')).toBeVisible();
      expect(screen.getByLabelText('Carrera')).toHaveValue('DSW');

      await userEvent.click(
        within(
          screen
            .getByText('Carrera: Desarrollo de Software')
            .closest('.MuiChip-root') as HTMLElement,
        ).getByTestId('CancelIcon'),
      );

      expect(enrutador.state.location.search).toBe('?periodo=2026-2&unidad=S01');
      expect(screen.queryByText('Carrera: Desarrollo de Software')).not.toBeInTheDocument();
    });

    it('ignora una unidad o una carrera que no existen en el periodo y las quita', async () => {
      const { enrutador } = await abrir('/tablero?periodo=2026-2&unidad=NO&carrera=TAMPOCO');

      expect(await screen.findByLabelText('Unidad')).toHaveValue('');
      expect(screen.getByLabelText('Carrera')).toHaveValue('');
      expect(screen.queryByLabelText('Filtros aplicados')).not.toBeInTheDocument();
      await waitFor(() => {
        expect(enrutador.state.location.search).toBe('?periodo=2026-2');
      });
    });

    it('las métricas van en dos pestañas: el avance por omisión y las etapas en la dirección', async () => {
      const { enrutador } = await abrir();

      const avance = await screen.findByRole('tab', { name: 'Avance por carrera' });
      expect(avance).toHaveAttribute('aria-selected', 'true');
      expect(screen.getByRole('tabpanel', { name: 'Avance por carrera' })).toBeVisible();
      expect(
        await screen.findByRole('heading', { level: 2, name: 'Avance por carrera' }),
      ).toBeInTheDocument();
      expect(screen.queryByRole('tree')).not.toBeInTheDocument();

      await verEtapas();

      expect(enrutador.state.location.search).toBe('?periodo=2026-2&vista=etapas');
      expect(screen.getByRole('tabpanel', { name: 'Etapas y aprobaciones' })).toBeVisible();
      expect(await arbol()).toBeVisible();
      expect(screen.queryByRole('region', { name: 'Parciales enviados' })).not.toBeInTheDocument();

      await userEvent.click(avance);
      expect(enrutador.state.location.search).toBe('?periodo=2026-2');
      expect(await screen.findByRole('region', { name: 'Parciales enviados' })).toBeVisible();
    });

    it('abre en la pestaña de la dirección y la conserva al filtrar', async () => {
      const { enrutador } = await abrir(ETAPAS);
      await arbol();

      await userEvent.selectOptions(screen.getByLabelText('Unidad'), 'S02');

      expect(enrutador.state.location.search).toBe('?vista=etapas&periodo=2026-2&unidad=S02');
      expect(screen.getByRole('tab', { name: 'Etapas y aprobaciones' })).toHaveAttribute(
        'aria-selected',
        'true',
      );
    });

    it('sin periodo en la dirección, abre el más reciente con distributivo (D-133)', async () => {
      simulada.responder(
        'GET',
        '/api/dashboard/periodos/2026-2/estado',
        json(200, { ...SIN_DISTRIBUTIVO }),
      );
      simulada.responder(
        'GET',
        '/api/dashboard/periodos/2026-1/estado',
        json(200, { ...SIN_DISTRIBUTIVO, periodo: '2026-1', creado: true }),
      );
      responder({ ...RECORRIDO, periodo: '2026-1' }, '/api/dashboard/periodos/2026-1/recorrido');
      simulada.responder(
        'GET',
        '/api/dashboard/periodos/2026-1/avance',
        json(200, { ...AVANCE, periodo: '2026-1' }),
      );
      await abrir();

      expect(await screen.findByRole('region', { name: 'Parciales enviados' })).toBeVisible();
      expect(screen.getByLabelText('Periodo')).toHaveValue('2026-1');
      // No pidió el tablero del periodo vacío.
      expect(simulada.peticiones.some((una) => una.url.endsWith('/2026-2/recorrido'))).toBe(false);
    });

    it('cambiar el periodo vuelve a consultar', async () => {
      responder(SIN_DISTRIBUTIVO, '/api/dashboard/periodos/2026-1/recorrido');
      await abrir();
      await screen.findByRole('tab', { name: 'Avance por carrera' });

      await userEvent.selectOptions(screen.getByLabelText('Periodo'), '2026-1');

      expect(await screen.findByText('Este periodo todavía no tiene distributivo.')).toBeVisible();
      expect(
        simulada.peticiones.some((una) => una.url.endsWith('/periodos/2026-1/recorrido')),
      ).toBe(true);
    });

    it('dice a qué hora se consultó y «Actualizar» lo anuncia', async () => {
      await abrir();
      expect(await screen.findByText('Consultado a las 16:40')).toBeVisible();
      const antes = consultasDelRecorrido();

      await userEvent.click(screen.getByRole('button', { name: 'Actualizar' }));

      expect(await screen.findByText('Tablero actualizado')).toHaveAttribute('aria-live', 'polite');
      expect(consultasDelRecorrido()).toBe(antes + 1);
    });

    it('sin distributivo lo dice, sin bloques', async () => {
      responder(SIN_DISTRIBUTIVO);
      await abrir();

      expect(await screen.findByText('Este periodo todavía no tiene distributivo.')).toBeVisible();
      expect(
        screen.queryByRole('heading', { name: 'Etapas y aprobaciones' }),
      ).not.toBeInTheDocument();
      expect(screen.queryByLabelText('Unidad')).not.toBeInTheDocument();
    });

    it('un error de la consulta entera se muestra con el aviso de siempre', async () => {
      simulada.responder(
        'GET',
        RUTA,
        json(500, { titulo: 'Error interno', descripcion: 'Intenta más tarde.', codigo: 'X' }),
      );
      await abrir();

      expect(await screen.findByRole('alert')).toHaveTextContent('Error interno');
    });
  });

  describe('el avance por carrera (D-133)', () => {
    function filas(region: HTMLElement) {
      return [...region.querySelectorAll('tbody tr')].map((fila) =>
        [...fila.querySelectorAll('th, td')].map((celda) => celda.textContent),
      );
    }

    async function comoTabla(nombre: string) {
      const region = tarjeta(nombre);
      await userEvent.click(within(region).getByRole('button', { name: 'Ver como tabla' }));
      return region;
    }

    it('los indicadores de todas las carreras: parciales, inconsistencias, puntualidad y devoluciones', async () => {
      await abrir();
      await screen.findByRole('region', { name: 'Parciales enviados' });

      expect(screen.getByText('Todas las carreras · 3')).toBeVisible();
      const parciales = tarjeta('Parciales enviados');
      expect(within(parciales).getByText('2 de 3')).toBeVisible();
      expect(within(parciales).getByText('67 % de las carreras')).toBeVisible();
      expect(
        within(parciales).getByRole('progressbar', { name: 'Parciales enviados' }),
      ).toHaveAttribute('aria-valuenow', '67');
      const inconsistencias = tarjeta('Inconsistencias abiertas');
      expect(within(inconsistencias).getByText('5')).toBeVisible();
      expect(within(inconsistencias).getByText('2 duras')).toBeVisible();
      expect(within(inconsistencias).getByText('3 blandas')).toBeVisible();
      expect(within(inconsistencias).getByText('1 justificada')).toBeVisible();
      const puntuales = tarjeta('Envíos a tiempo');
      expect(within(puntuales).getByText('100 %')).toBeVisible();
      expect(within(puntuales).getByText('2 de 2 carreras hasta el 11/12')).toBeVisible();
      const devoluciones = tarjeta('Devoluciones');
      expect(within(devoluciones).getByText('0')).toBeVisible();
      expect(within(devoluciones).getByText('Ninguna carrera fue devuelta.')).toBeVisible();
    });

    it('al elegir una carrera, los indicadores y los gráficos cambian a los suyos', async () => {
      await abrir('/tablero?periodo=2026-2&carrera=RED');
      await screen.findByRole('region', { name: 'Parciales enviados' });

      expect(screen.getByText('Solo Redes')).toBeVisible();
      const parciales = tarjeta('Parciales enviados');
      expect(within(parciales).getByText('1 de 1')).toBeVisible();
      expect(within(parciales).getByText('Enviado')).toBeVisible();
      const inconsistencias = tarjeta('Inconsistencias abiertas');
      expect(within(inconsistencias).getByText('1')).toBeVisible();
      expect(within(inconsistencias).getByText('0 duras')).toBeVisible();
      // Las del periodo, sin carrera, no son de Redes.
      const tabla = await comoTabla('Inconsistencias por carrera');
      expect(filas(tabla)).toEqual([['Redes', '0', '1', '1']]);
    });

    it('la dona de parciales se lee como tabla y cada estado muestra sus carreras', async () => {
      await abrir();
      const region = await screen.findByRole('region', { name: 'Parciales por estado' });

      await userEvent.click(within(region).getByRole('button', { name: /^Enviados/ }));
      expect(within(region).getByText('Desarrollo de Software, Redes')).toBeVisible();

      await comoTabla('Parciales por estado');
      expect(within(region).getByRole('table')).toHaveAccessibleName('Parciales por estado');
      expect(filas(region)).toEqual([
        ['Enviados', '2', '67 %', 'Desarrollo de Software, Redes'],
        ['Devueltos', '0', '0 %', '—'],
        ['En elaboración', '1', '33 %', 'Contabilidad'],
      ]);
    });

    it('los envíos en el tiempo, la puntualidad y las inconsistencias, como tablas', async () => {
      await abrir();
      await screen.findByRole('region', { name: 'Envíos en el tiempo' });

      const envios = await comoTabla('Envíos en el tiempo');
      expect(filas(envios)).toEqual([
        ['01/12', '0', '0'],
        ['02/12', '1', '1'],
        ['03/12', '1', '2'],
      ]);
      const puntualidad = await comoTabla('Puntualidad de los envíos');
      expect(filas(puntualidad)).toEqual([
        ['3 días o más antes', '2', 'Desarrollo de Software, Redes'],
        ['1 a 2 días antes', '0', '—'],
        ['El día límite', '0', '—'],
        ['1 a 2 días tarde', '0', '—'],
        ['3 días o más tarde', '0', '—'],
        ['Sin enviar', '1', 'Contabilidad'],
      ]);
      const inconsistencias = await comoTabla('Inconsistencias por carrera');
      expect(within(inconsistencias).getByText('25 % de las blandas justificadas')).toBeVisible();
      expect(filas(inconsistencias)).toEqual([
        ['Desarrollo de Software', '1', '2', '0'],
        ['Redes', '0', '1', '1'],
        ['Sin carrera', '1', '0', '0'],
      ]);
    });

    it('una devolución cuenta para su carrera, con su observación', async () => {
      responder({
        ...RECORRIDO,
        eventos: [
          ...EVENTOS,
          {
            tipo: 'DEVOLUCION',
            desde: 'EN_CONSOLIDACION',
            hacia: 'BORRADOR_CARRERA',
            carrera: 'CON',
            version: 1,
            quien: 'consolidacion.demo',
            nombre: 'Consolidación (demo)',
            rol: 'RESPONSABLE_CONSOLIDACION',
            momento: '2026-12-04T15:00:00Z',
            observacion: 'Falta el docente de Costos.',
          },
        ],
      });
      await abrir();
      await screen.findByRole('region', { name: 'Devoluciones por carrera' });

      expect(within(tarjeta('Devoluciones')).getByText('En 1 carrera')).toBeVisible();
      const region = tarjeta('Devoluciones por carrera');
      expect(
        within(region).getByText(
          'Contabilidad · 04/12 10:00 · Consolidación (demo): «Falta el docente de Costos.»',
        ),
      ).toBeVisible();
      await comoTabla('Devoluciones por carrera');
      expect(filas(region)).toEqual([['Contabilidad', '1', 'Falta el docente de Costos.']]);
    });

    it('con los parciales y las inconsistencias sin cargar, lo dice en sus tarjetas', async () => {
      simulada.responder(
        'GET',
        AVANCE_RUTA,
        json(200, {
          ...AVANCE,
          parciales: [],
          inconsistencias: undefined,
          seccionesSinCargar: ['PARCIALES', 'INCONSISTENCIAS'],
        }),
      );
      await abrir();
      await screen.findByRole('region', { name: 'Parciales enviados' });

      expect(within(tarjeta('Parciales enviados')).getByText('Sin cargar')).toBeVisible();
      expect(within(tarjeta('Inconsistencias abiertas')).getByText('Sin cargar')).toBeVisible();
      for (const nombre of ['Parciales por estado', 'Inconsistencias por carrera']) {
        expect(within(tarjeta(nombre)).getByRole('alert')).toHaveTextContent(
          'No se pudo cargar esta sección. Intenta actualizar.',
        );
      }
      // El recorrido sigue.
      await verEtapas();
      expect(await arbol()).toBeVisible();
    });

    it('un error del avance se muestra en su bloque y el recorrido sigue', async () => {
      simulada.responder(
        'GET',
        AVANCE_RUTA,
        json(500, { titulo: 'Error interno', descripcion: 'Intenta más tarde.', codigo: 'X' }),
      );
      await abrir();

      expect(await screen.findByRole('alert')).toHaveTextContent('Error interno');
      await verEtapas();
      expect(await arbol()).toBeVisible();
    });

    it('«Actualizar» vuelve a pedir el avance', async () => {
      await abrir();
      await screen.findByRole('region', { name: 'Parciales enviados' });
      const antes = simulada.peticiones.filter((una) => una.url.includes('/avance')).length;

      await userEvent.click(screen.getByRole('button', { name: 'Actualizar' }));

      await screen.findByText('Tablero actualizado');
      expect(simulada.peticiones.filter((una) => una.url.includes('/avance')).length).toBe(
        antes + 1,
      );
    });
  });

  describe('la carga docente (D-134)', () => {
    function filas(region: HTMLElement) {
      return [...region.querySelectorAll('tbody tr')].map((fila) =>
        [...fila.querySelectorAll('th, td')].map((celda) => celda.textContent),
      );
    }

    async function comoTabla(nombre: string) {
      const region = tarjeta(nombre);
      await userEvent.click(within(region).getByRole('button', { name: 'Ver como tabla' }));
      return region;
    }

    function consultasDeLaCarga() {
      return simulada.peticiones.filter((una) => una.url.includes('/carga')).length;
    }

    it('es la segunda pestaña y queda en la dirección', async () => {
      const { enrutador } = await abrir();
      await screen.findByRole('region', { name: 'Parciales enviados' });

      const pestanas = screen.getAllByRole('tab').map((una) => una.textContent);
      expect(pestanas.slice(-3)).toEqual([
        'Avance por carrera',
        'Carga docente',
        'Etapas y aprobaciones',
      ]);
      await userEvent.click(screen.getByRole('tab', { name: 'Carga docente' }));

      expect(enrutador.state.location.search).toBe('?periodo=2026-2&vista=carga');
      expect(screen.getByRole('tab', { name: 'Carga docente' })).toHaveAttribute(
        'aria-selected',
        'true',
      );
      expect(await screen.findByRole('region', { name: 'Docentes' })).toBeVisible();
      expect(screen.getByText('Todas las carreras · 3')).toBeVisible();
    });

    it('los indicadores: docentes, horas frente a los límites, y a quién le faltan o sobran', async () => {
      await abrir(CARGA_VISTA);
      await screen.findByRole('region', { name: 'Docentes' });

      expect(within(tarjeta('Docentes')).getByText('5')).toBeVisible();
      const asignadas = tarjeta('Horas asignadas');
      expect(within(asignadas).getByText('101 h')).toBeVisible();
      expect(within(asignadas).getByText('92 % de 110 h de sus límites')).toBeVisible();
      expect(
        within(tarjeta('Les faltan horas')).getByText('2 docentes · faltan 14 h'),
      ).toBeVisible();
      expect(within(tarjeta('Les sobran horas')).getByText('1 docente · sobran 2 h')).toBeVisible();
    });

    it('las horas por carrera, de más a menos y con «Sin carrera» al final, como tabla', async () => {
      await abrir(CARGA_VISTA);
      await screen.findByRole('region', { name: 'Docentes' });

      const region = await comoTabla('Horas por carrera');

      expect(within(region).getByText('101 h · 55 % de clase')).toBeVisible();
      expect(filas(region)).toEqual([
        ['Desarrollo de Software', '25,5 h', '20 h', '45,5 h'],
        ['Redes', '20 h', '20 h', '40 h'],
        ['Contabilidad', '10 h', '3,5 h', '13,5 h'],
        ['Sin carrera', '0 h', '2 h', '2 h'],
      ]);
    });

    it('las horas por dedicación, con quien ya no está activo aparte, como tabla', async () => {
      await abrir(CARGA_VISTA);
      await screen.findByRole('region', { name: 'Docentes' });

      const region = await comoTabla('Horas por dedicación');

      expect(filas(region)).toEqual([
        ['Tiempo completo', '2', '42 h', '40 h', '82 h'],
        ['Medio tiempo', '1', '12,5 h', '3,5 h', '16 h'],
        ['Tiempo parcial', '1', '0 h', '0 h', '0 h'],
        ['Sin dedicación vigente', '1', '1 h', '2 h', '3 h'],
      ]);
    });

    it('la lista «Fuera de la política»: primero a quien le sobran, con la diferencia en texto', async () => {
      await abrir(CARGA_VISTA);
      await screen.findByRole('region', { name: 'Docentes' });

      expect(filas(tarjeta('Fuera de la política'))).toEqual([
        ['ALVAREZ PEDRO', 'Tiempo completo', '42 h', '40 h', 'Sobran 2 h'],
        ['DUTAN JOSE', 'Tiempo parcial', '0 h', '10 h', 'Faltan 10 h'],
        ['BRAVO LUCIA', 'Medio tiempo', '16 h', '20 h', 'Faltan 4 h'],
      ]);
    });

    it('al elegir una carrera, todo cambia a los suyos sin volver a consultar', async () => {
      await abrir(CARGA_VISTA);
      await screen.findByRole('region', { name: 'Docentes' });
      const antes = consultasDeLaCarga();

      await userEvent.selectOptions(screen.getByLabelText('Carrera'), 'RED');

      expect(screen.getByText('Solo Redes')).toBeVisible();
      expect(within(tarjeta('Docentes')).getByText('2')).toBeVisible();
      expect(within(tarjeta('Horas asignadas')).getByText('40 h')).toBeVisible();
      expect(filas(tarjeta('Fuera de la política'))).toEqual([
        ['DUTAN JOSE', 'Tiempo parcial', '0 h', '10 h', 'Faltan 10 h'],
      ]);
      const region = await comoTabla('Horas por carrera');
      expect(filas(region)).toEqual([['Redes', '20 h', '20 h', '40 h']]);
      expect(consultasDeLaCarga()).toBe(antes);
    });

    it('sin carga asignada lo dice, sin gráficos', async () => {
      simulada.responder('GET', CARGA_RUTA, json(200, CARGA_SIN_ASIGNAR));
      await abrir(CARGA_VISTA);

      expect(
        await screen.findByText('Todavía no hay carga asignada en este periodo.'),
      ).toBeVisible();
      expect(screen.queryByRole('region', { name: 'Horas por carrera' })).not.toBeInTheDocument();
    });

    it('con la carga sin cargar lo dice, y «Actualizar» la vuelve a pedir', async () => {
      simulada.responder(
        'GET',
        CARGA_RUTA,
        json(200, { ...CARGA, carga: undefined, seccionesSinCargar: ['CARGA'] }),
      );
      await abrir(CARGA_VISTA);

      expect(await screen.findByRole('alert')).toHaveTextContent(
        'No se pudo cargar esta sección. Intenta actualizar.',
      );
      const antes = consultasDeLaCarga();
      await userEvent.click(screen.getByRole('button', { name: 'Actualizar' }));
      await screen.findByText('Tablero actualizado');
      expect(consultasDeLaCarga()).toBe(antes + 1);
    });
  });

  describe('las tarjetas', () => {
    it('los indicadores: la etapa actual, el avance, las firmas y el tiempo, con texto', async () => {
      await abrir(ETAPAS);
      await arbol();

      const etapa = tarjeta('Etapa actual');
      expect(within(etapa).getByText('En firma')).toBeVisible();
      expect(within(etapa).getByText('Versión 1')).toBeVisible();
      expect(within(etapa).getByText('Vence el 10/12')).toBeVisible();
      const avance = tarjeta('Avance del recorrido');
      expect(within(avance).getByText('43 %')).toBeVisible();
      expect(within(avance).getByText('Etapa 4 de 7')).toBeVisible();
      expect(
        within(avance).getByRole('progressbar', { name: 'Avance del recorrido' }),
      ).toHaveAttribute('aria-valuenow', '43');
      const firmas = tarjeta('Firmas');
      expect(within(firmas).getByText('1 de 3')).toBeVisible();
      expect(within(firmas).getByText('En turno: F2 · Revisado por')).toBeVisible();
      const tiempo = tarjeta('Tiempo del proceso');
      expect(within(tiempo).getByText('4 días')).toBeVisible();
      expect(within(tiempo).getByText('1 etapa fuera de plazo')).toBeVisible();
    });

    it('la barra de progreso de las etapas: hechas, la actual y las que faltan, con sus días', async () => {
      await abrir(ETAPAS);
      await arbol();

      const etapas = within(tarjeta('Etapas')).getByRole('list', { name: 'Etapas del periodo' });
      const barras = within(etapas).getAllByRole('progressbar');
      expect(barras.map((barra) => barra.getAttribute('aria-label'))).toEqual([
        'Borrador de las carreras: Hecha, 2 de 10 días',
        'Consolidación: Hecha, 1 de 1 día',
        'Revisión del Vicerrectorado: Hecha, 1 de 1 día',
        'En firma: En curso, 0 de 5 días',
        'Consejo Superior: Pendiente, Plazo de 3 días',
        'Aprobado: Pendiente, Plazo de 2 días',
        'Publicado: Pendiente, Sin plazo',
      ]);
      expect(barras.map((barra) => barra.getAttribute('aria-valuenow'))).toEqual([
        '20',
        '100',
        '100',
        '0',
        '0',
        '0',
        '0',
      ]);
      expect(within(etapas).getByText('Vencida por 2 días')).toBeVisible();
      expect(within(etapas).getAllByText('Pendiente')).toHaveLength(3);
    });

    it('el árbol de firmas: cada paso con su firmante, su estado y la fecha', async () => {
      await abrir(ETAPAS);
      await arbol();

      const firmas = tarjeta('Árbol de firmas');
      expect(within(firmas).getByText('Versión 1')).toBeVisible();
      expect(within(firmas).getByText('En firma')).toBeVisible();
      const pasos = within(firmas).getAllByRole('listitem');
      expect(pasos.map((paso) => paso.textContent)).toEqual([
        'F1 · Elaborado porPEREZ ANAFirmadoel 05/12',
        // La marca del círculo (F2, F3) está oculta a los lectores de pantalla, no al texto.
        'F2F2 · Revisado porLOPEZ LUISEn turno',
        'F3F3 · Aprobado porFirmante por designarPendiente',
      ]);
    });

    it('una versión con las firmas anuladas lo dice en el árbol de firmas', async () => {
      responder({ ...RECORRIDO, firmas: [{ ...FIRMAS[0], anulada: true }] });
      await abrir(ETAPAS);
      await arbol();

      expect(within(tarjeta('Árbol de firmas')).getByText('Firmas anuladas')).toBeVisible();
    });

    it('sin documento en firma lo dice', async () => {
      responder({
        ...RECORRIDO,
        tramos: RECORRIDO.tramos
          .slice(0, 2)
          .map((tramo, indice) => (indice === 1 ? { ...tramo, salida: undefined } : tramo)),
        firmas: [],
      });
      await abrir(ETAPAS);
      await arbol();

      expect(
        within(tarjeta('Árbol de firmas')).getByText('Todavía no hay documento en firma.'),
      ).toBeVisible();
      expect(within(tarjeta('Firmas')).getByText('Sin firmas')).toBeVisible();
    });
  });

  describe('los días en cada etapa', () => {
    it('«Ver como tabla» muestra los mismos valores con título y encabezados', async () => {
      await abrir(ETAPAS);
      await arbol();

      await userEvent.click(
        within(tarjeta('Días en cada etapa')).getByRole('button', { name: 'Ver como tabla' }),
      );

      const tabla = screen.getByRole('table', { name: 'Días en cada etapa' });
      expect(
        within(tabla)
          .getAllByRole('columnheader')
          .map((una) => una.textContent),
      ).toEqual(['Etapa', 'Versión', 'Llegada', 'Salida', 'Días', 'Plazo', 'Situación']);
      const filas = within(tabla).getAllByRole('row').slice(1);
      expect(
        filas.map((fila) => [...fila.querySelectorAll('th, td')].map((celda) => celda.textContent)),
      ).toEqual([
        [
          'Borrador de las carreras',
          '1',
          '01/12',
          '03/12',
          '2',
          '10 días, hasta el 11/12',
          'A tiempo',
        ],
        ['Consolidación', '1', '03/12', '04/12', '1', '1 día, hasta el 04/12', 'A tiempo'],
        [
          'Revisión del Vicerrectorado',
          '1',
          '04/12',
          '05/12',
          '1',
          '1 día, hasta el 03/12',
          'Vencida por 2 días',
        ],
        ['En firma', '1', '05/12', 'En curso', '0', '5 días, hasta el 10/12', 'Vence el 10/12'],
      ]);
      expect(screen.getByRole('button', { name: 'Ver como gráfico' })).toHaveAttribute(
        'aria-pressed',
        'true',
      );
    });
  });

  describe('el recorrido', () => {
    it('muestra un tramo por raíz, en orden, con su plazo dicho con texto', async () => {
      await abrir(ETAPAS);
      const raices = (await arbol()).querySelectorAll(':scope > [role="treeitem"]');

      expect([...raices].map((una) => una.firstElementChild?.textContent)).toEqual([
        'Borrador de las carreras · versión 1 · del 01/12 al 03/12 · 2 días · A tiempo',
        'Consolidación · versión 1 · del 03/12 al 04/12 · 1 día · A tiempo',
        'Revisión del Vicerrectorado · versión 1 · del 04/12 al 05/12 · 1 día · Vencida por 2 días',
        'En firma · versión 1 · desde el 05/12 · en curso · Vence el 10/12',
      ]);
    });

    it('en el borrador, una rama por carrera con quién envió, su rol y cuándo', async () => {
      await abrir(ETAPAS);
      await abrirRama(/^Borrador de las carreras/);
      await abrirRama('Desarrollo de Software');

      expect(
        screen.getByText('Enviado por Coordinación (demo) (Coordinador de carrera) el 02/12 10:00'),
      ).toBeVisible();
      await abrirRama('Contabilidad');
      expect(screen.getByText('Sin envíos en este tramo')).toBeVisible();
      await abrirRama('Redes');
      expect(
        screen.getByText('Enviado por otra.coordinacion (Coordinador de carrera) el 03/12 10:00'),
      ).toBeVisible();
    });

    it('una devolución va a la rama de su carrera en el borrador que abre, con su observación', async () => {
      const devolucion = {
        tipo: 'DEVOLUCION',
        desde: 'EN_CONSOLIDACION',
        hacia: 'BORRADOR_CARRERA',
        carrera: 'CON',
        version: 2,
        quien: 'consolidacion.demo',
        nombre: 'Consolidación (demo)',
        rol: 'RESPONSABLE_CONSOLIDACION',
        momento: '2026-12-04T15:00:00Z',
        observacion: 'Falta el docente de Costos.',
      };
      responder({
        ...RECORRIDO,
        tramos: [
          { ...TRAMOS[0] },
          { ...TRAMOS[1] },
          {
            etapa: 'BORRADOR_CARRERA',
            nombreDeEtapa: 'Borrador de las carreras',
            version: 2,
            llegada: '2026-12-04T15:00:00Z',
          },
        ],
        eventos: [...EVENTOS.slice(0, 2), devolucion],
        firmas: [],
      });
      await abrir(ETAPAS);
      await abrirRama(/^Borrador de las carreras · versión 2/);
      await abrirRama('Contabilidad');

      expect(
        screen.getByText(
          'Devuelto por Consolidación (demo) (Responsable de consolidación) el 04/12 10:00: «Falta el docente de Costos.»',
        ),
      ).toBeVisible();
    });

    it('en las demás etapas, sus eventos con quién y su rol', async () => {
      await abrir(ETAPAS);
      await abrirRama(/^Revisión del Vicerrectorado/);

      expect(
        screen.getByText(
          'Avanzado por Vicerrectorado (demo) (Vicerrector académico) el 05/12 11:00',
        ),
      ).toBeVisible();
    });

    it('una devolución desde la revisión muestra su observación', async () => {
      responder({
        ...RECORRIDO,
        eventos: [
          ...RECORRIDO.eventos.slice(0, 3),
          {
            tipo: 'DEVOLUCION_DE_REVISION',
            desde: 'EN_REVISION_VRA',
            hacia: 'EN_CONSOLIDACION',
            version: 1,
            quien: 'vicerrectorado.demo',
            nombre: 'Vicerrectorado (demo)',
            rol: 'VICERRECTOR',
            momento: '2026-12-05T16:00:00Z',
            observacion: 'Falta una asignatura de Software.',
          },
        ],
      });
      await abrir(ETAPAS);
      await abrirRama(/^Revisión del Vicerrectorado/);

      expect(
        screen.getByText(
          'Devuelto desde la revisión por Vicerrectorado (demo) (Vicerrector académico) el 05/12 11:00: «Falta una asignatura de Software.»',
        ),
      ).toBeVisible();
    });

    it('en firma, una rama por paso con el firmante y la fecha o su estado', async () => {
      await abrir(ETAPAS);
      await abrirRama(/^En firma/);

      expect(screen.getByText('F1 · Elaborado por · PEREZ ANA · Firmado el 05/12')).toBeVisible();
      expect(screen.getByText('F2 · Revisado por · LOPEZ LUIS · En turno')).toBeVisible();
      expect(screen.getByText('F3 · Aprobado por · Pendiente')).toBeVisible();
    });

    it('una versión con las firmas anuladas lo dice', async () => {
      responder({ ...RECORRIDO, firmas: [{ ...FIRMAS[0], anulada: true }] });
      await abrir(ETAPAS);
      await abrirRama(/^En firma/);

      expect(screen.getByText('Versión 1 · firmas anuladas')).toBeVisible();
    });

    it('el sistema se muestra como «Sistema», sin rol', async () => {
      responder({
        ...RECORRIDO,
        eventos: [
          ...RECORRIDO.eventos.slice(0, 2),
          {
            tipo: 'PASO_DE_ETAPA',
            desde: 'EN_CONSOLIDACION',
            hacia: 'EN_REVISION_VRA',
            version: 1,
            quien: 'sistema',
            nombre: 'Sistema',
            momento: '2026-12-04T15:00:00Z',
          },
        ],
      });
      await abrir(ETAPAS);
      await abrirRama(/^Consolidación/);

      expect(screen.getByText('Avanzado por Sistema el 04/12 10:00')).toBeVisible();
    });

    it('con el recorrido sin cargar lo dice en el bloque', async () => {
      responder({
        ...RECORRIDO,
        seccionesSinCargar: ['RECORRIDO'],
        tramos: [],
        eventos: [],
        firmas: [],
      });
      await abrir();

      // En las tarjetas del avance que salen del recorrido...
      const avisos = await screen.findAllByRole('alert');
      expect(avisos).toHaveLength(3);
      for (const aviso of avisos) {
        expect(aviso).toHaveTextContent('No se pudo cargar esta sección. Intenta actualizar.');
      }
      expect(within(tarjeta('Envíos a tiempo')).getByText('Sin cargar')).toBeVisible();
      // ...y en el bloque de las etapas.
      await verEtapas();
      expect(screen.getByRole('alert')).toHaveTextContent(
        'No se pudo cargar esta sección. Intenta actualizar.',
      );
      expect(screen.queryByRole('tree')).not.toBeInTheDocument();
    });

    it('con las firmas sin cargar lo dice dentro de la rama de firma', async () => {
      responder({ ...RECORRIDO, seccionesSinCargar: ['FIRMAS'], firmas: [] });
      await abrir(ETAPAS);
      await abrirRama(/^En firma/);

      expect(
        within(await arbol()).getByText('No se pudo cargar esta sección. Intenta actualizar.'),
      ).toBeVisible();
      const firmas = tarjeta('Árbol de firmas');
      expect(
        within(firmas).getByText('No se pudo cargar esta sección. Intenta actualizar.'),
      ).toBeVisible();
    });

    it('se recorre con el teclado', async () => {
      await abrir(ETAPAS);
      const raiz = within(await arbol()).getAllByRole('treeitem')[0] as HTMLElement;
      raiz.focus();

      await userEvent.keyboard('{ArrowRight}');
      expect(raiz).toHaveAttribute('aria-expanded', 'true');
      await userEvent.keyboard('{ArrowDown}');
      expect(document.activeElement).toHaveTextContent('Contabilidad');
    });
  });
});
