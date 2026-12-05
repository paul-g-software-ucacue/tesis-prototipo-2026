import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { instalarApiSimulada, json } from '../pruebas/apiSimulada';
import { montarSpa } from '../pruebas/montarSpa';
import { cerrarSesion, iniciarSesion, obtenerToken } from '../sesion/almacen';

describe('Marco', () => {
  beforeEach(() => {
    instalarApiSimulada().responder(
      'GET',
      '/api/usuarios/sesion',
      json(200, { usuario: 'autor.prueba', roles: ['DOCENTE'] }),
    );
    iniciarSesion('cabecera.cuerpo.firma', new Date(Date.now() + 60_000));
  });

  afterEach(() => {
    cerrarSesion();
  });

  it('tiene el encabezado con el usuario, el menú con Inicio y la región principal', async () => {
    montarSpa('/');

    expect(screen.getByRole('banner')).toHaveTextContent('MDD · Distributivo docente');
    expect(
      await screen.findByText('autor.prueba', { selector: '[data-usuario]' }),
    ).toBeInTheDocument();
    expect(screen.getByRole('navigation', { name: 'Menú principal' })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Inicio' })).toHaveAttribute('aria-current', 'page');
    expect(screen.getByRole('main')).toBeInTheDocument();
  });

  it('Cerrar sesión borra el token y vuelve al inicio de sesión', async () => {
    const { enrutador } = montarSpa('/');

    await userEvent.setup().click(screen.getByRole('button', { name: 'Cerrar sesión' }));

    await waitFor(() => expect(obtenerToken()).toBeNull());
    expect(enrutador.state.location.pathname).toBe('/iniciar-sesion');
    expect(enrutador.state.location.search).toBe('');
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });

  describe('la opción «Bitácora» (F17-H02, FR-009)', () => {
    // Los permisos de lectura de cada rol de la matriz D-16 (V2__matriz_d16.sql).
    const CON_BITACORA = {
      ADMINISTRADOR: ['USUARIOS_ROLES:LECTURA', 'PARAMETROS:LECTURA', 'BITACORA:LECTURA'],
      VICERRECTOR: ['DISTRIBUTIVO:LECTURA', 'REPORTES:LECTURA', 'BITACORA:LECTURA'],
    };
    const SIN_BITACORA = {
      OPERADOR_DATOS: ['CARGAS:LECTURA', 'DOCENTES:LECTURA'],
      COORDINADOR_CARRERA: ['OFERTA:LECTURA', 'DISTRIBUTIVO:LECTURA', 'DOCENTES:LECTURA'],
      GESTOR_UNIDAD: ['PROYECTOS:LECTURA'],
      RESPONSABLE_CONSOLIDACION: ['DISTRIBUTIVO:LECTURA', 'CONSOLIDACION:LECTURA'],
      RECTOR: ['DISTRIBUTIVO:LECTURA', 'REPORTES:LECTURA'],
      MIEMBRO_OCS: ['DISTRIBUTIVO:LECTURA', 'REPORTES:LECTURA'],
      SECRETARIA_GENERAL: ['DISTRIBUTIVO:LECTURA', 'RESOLUCION_OCS:LECTURA'],
      DOCENTE: ['MI_DISTRIBUTIVO:LECTURA'],
    };

    function sesionCon(permisos: string[]) {
      instalarApiSimulada().responder(
        'GET',
        '/api/usuarios/sesion',
        json(200, { usuario: 'demo', roles: [], permisos }),
      );
    }

    it.each(Object.entries(CON_BITACORA))('aparece para %s', async (_, permisos) => {
      sesionCon(permisos);
      montarSpa('/');

      expect(await screen.findByRole('link', { name: 'Bitácora' })).toHaveAttribute(
        'href',
        '/bitacora',
      );
    });

    it.each(Object.entries(SIN_BITACORA))('no aparece para %s', async (_, permisos) => {
      sesionCon(permisos);
      montarSpa('/');

      await screen.findByText('demo', { selector: '[data-usuario]' });
      expect(screen.queryByRole('link', { name: 'Bitácora' })).not.toBeInTheDocument();
    });
  });

  describe('la opción «Mi distributivo» (F21-H01, D-122)', () => {
    // Solo MI_DISTRIBUTIVO:LECTURA, del rol Docente (D-16).
    const SIN_MI_DISTRIBUTIVO = {
      RECTOR: ['DISTRIBUTIVO:LECTURA', 'REPORTES:LECTURA'],
      SECRETARIA_GENERAL: ['REPORTES:LECTURA', 'PUBLICACION:APROBACION'],
      ADMINISTRADOR: ['USUARIOS_ROLES:LECTURA', 'REPORTES:LECTURA', 'BITACORA:LECTURA'],
    };

    function sesionCon(permisos: string[]) {
      instalarApiSimulada().responder(
        'GET',
        '/api/usuarios/sesion',
        json(200, { usuario: 'demo', roles: [], permisos }),
      );
    }

    it('aparece para DOCENTE', async () => {
      sesionCon(['MI_DISTRIBUTIVO:LECTURA', 'MI_DISTRIBUTIVO:ESCRITURA']);
      montarSpa('/');

      expect(await screen.findByRole('link', { name: 'Mi distributivo' })).toHaveAttribute(
        'href',
        '/mi-distributivo',
      );
      expect(screen.queryByRole('link', { name: 'Reportes' })).not.toBeInTheDocument();
    });

    it('con los dos permisos, aparecen «Mi distributivo» y «Reportes»', async () => {
      sesionCon(['MI_DISTRIBUTIVO:LECTURA', 'REPORTES:LECTURA']);
      montarSpa('/');

      expect(await screen.findByRole('link', { name: 'Mi distributivo' })).toBeInTheDocument();
      expect(screen.getByRole('link', { name: 'Reportes' })).toBeInTheDocument();
    });

    it.each(Object.entries(SIN_MI_DISTRIBUTIVO))('no aparece para %s', async (_, permisos) => {
      sesionCon(permisos);
      montarSpa('/');

      await screen.findByText('demo', { selector: '[data-usuario]' });
      expect(screen.queryByRole('link', { name: 'Mi distributivo' })).not.toBeInTheDocument();
    });
  });

  describe('la opción «Acuses» (F21-H02, D-123)', () => {
    // Solo ACUSES:LECTURA: el Vicerrector, Talento Humano y el Administrador (aclaración del
    // 2026-12-01).
    const SIN_ACUSES = {
      RECTOR: ['DISTRIBUTIVO:LECTURA', 'REPORTES:LECTURA'],
      DOCENTE: ['MI_DISTRIBUTIVO:LECTURA', 'MI_DISTRIBUTIVO:ESCRITURA'],
      COORDINADOR_CARRERA: ['OFERTA:LECTURA', 'DISTRIBUTIVO:LECTURA', 'DOCENTES:LECTURA'],
    };

    function sesionCon(permisos: string[]) {
      instalarApiSimulada().responder(
        'GET',
        '/api/usuarios/sesion',
        json(200, { usuario: 'demo', roles: [], permisos }),
      );
    }

    it('aparece con ACUSES:LECTURA, después de «Reportes»', async () => {
      sesionCon(['REPORTES:LECTURA', 'ACUSES:LECTURA', 'BITACORA:LECTURA']);
      montarSpa('/');

      expect(await screen.findByRole('link', { name: 'Acuses' })).toHaveAttribute(
        'href',
        '/acuses',
      );
      const textos = screen.getAllByRole('link').map((enlace) => enlace.textContent);
      expect(textos.indexOf('Acuses')).toBe(textos.indexOf('Reportes') + 1);
    });

    it('aparece para Talento Humano, que no tiene «Reportes»', async () => {
      sesionCon(['CARGAS:LECTURA', 'DOCENTES:LECTURA', 'ACUSES:LECTURA']);
      montarSpa('/');

      expect(await screen.findByRole('link', { name: 'Acuses' })).toBeInTheDocument();
      expect(screen.queryByRole('link', { name: 'Reportes' })).not.toBeInTheDocument();
    });

    it.each(Object.entries(SIN_ACUSES))('no aparece para %s', async (_, permisos) => {
      sesionCon(permisos);
      montarSpa('/');

      await screen.findByText('demo', { selector: '[data-usuario]' });
      expect(screen.queryByRole('link', { name: 'Acuses' })).not.toBeInTheDocument();
    });
  });

  describe('la opción «Exportación a SIGA» (F19-H01, D-119)', () => {
    // Solo PUBLICACION:APROBACION (aclaración del 2026-11-22): la Secretaría general académica.
    const SIN_APROBACION = {
      ADMINISTRADOR: ['USUARIOS_ROLES:LECTURA', 'REPORTES:LECTURA', 'BITACORA:LECTURA'],
      VICERRECTOR: ['DISTRIBUTIVO:LECTURA', 'REPORTES:LECTURA', 'BITACORA:LECTURA'],
      RECTOR: ['DISTRIBUTIVO:LECTURA', 'REPORTES:LECTURA'],
      COORDINADOR_CARRERA: ['OFERTA:LECTURA', 'DISTRIBUTIVO:LECTURA', 'DOCENTES:LECTURA'],
    };

    function sesionCon(permisos: string[]) {
      instalarApiSimulada().responder(
        'GET',
        '/api/usuarios/sesion',
        json(200, { usuario: 'demo', roles: [], permisos }),
      );
    }

    it('aparece para SECRETARIA_GENERAL', async () => {
      sesionCon(['DISTRIBUTIVO:LECTURA', 'REPORTES:LECTURA', 'PUBLICACION:APROBACION']);
      montarSpa('/');

      expect(await screen.findByRole('link', { name: 'Exportación a SIGA' })).toHaveAttribute(
        'href',
        '/exportacion-siga',
      );
    });

    it.each(Object.entries(SIN_APROBACION))('no aparece para %s', async (_, permisos) => {
      sesionCon(permisos);
      montarSpa('/');

      await screen.findByText('demo', { selector: '[data-usuario]' });
      expect(screen.queryByRole('link', { name: 'Exportación a SIGA' })).not.toBeInTheDocument();
    });
  });

  describe('la opción «Reportes» (F20-H01, FR-014)', () => {
    // Los cinco roles con REPORTES:LECTURA en la matriz D-16 (V2__matriz_d16.sql) y los que no.
    const CON_REPORTES = {
      ADMINISTRADOR: ['USUARIOS_ROLES:LECTURA', 'REPORTES:LECTURA', 'BITACORA:LECTURA'],
      VICERRECTOR: ['DISTRIBUTIVO:LECTURA', 'REPORTES:LECTURA', 'BITACORA:LECTURA'],
      RECTOR: ['DISTRIBUTIVO:LECTURA', 'REPORTES:LECTURA'],
      MIEMBRO_OCS: ['DISTRIBUTIVO:LECTURA', 'REPORTES:LECTURA'],
      SECRETARIA_GENERAL: ['DISTRIBUTIVO:LECTURA', 'REPORTES:LECTURA', 'RESOLUCION_OCS:LECTURA'],
    };
    const SIN_REPORTES = {
      OPERADOR_DATOS: ['CARGAS:LECTURA', 'DOCENTES:LECTURA'],
      COORDINADOR_CARRERA: ['OFERTA:LECTURA', 'DISTRIBUTIVO:LECTURA', 'DOCENTES:LECTURA'],
      GESTOR_UNIDAD: ['PROYECTOS:LECTURA'],
      RESPONSABLE_CONSOLIDACION: ['DISTRIBUTIVO:LECTURA', 'CONSOLIDACION:LECTURA'],
      DOCENTE: ['MI_DISTRIBUTIVO:LECTURA'],
    };

    function sesionCon(permisos: string[]) {
      instalarApiSimulada().responder(
        'GET',
        '/api/usuarios/sesion',
        json(200, { usuario: 'demo', roles: [], permisos }),
      );
    }

    it.each(Object.entries(CON_REPORTES))('aparece para %s', async (_, permisos) => {
      sesionCon(permisos);
      montarSpa('/');

      expect(await screen.findByRole('link', { name: 'Reportes' })).toHaveAttribute(
        'href',
        '/reportes',
      );
    });

    it.each(Object.entries(SIN_REPORTES))('no aparece para %s', async (_, permisos) => {
      sesionCon(permisos);
      montarSpa('/');

      await screen.findByText('demo', { selector: '[data-usuario]' });
      expect(screen.queryByRole('link', { name: 'Reportes' })).not.toBeInTheDocument();
    });
  });

  describe('la opción «Proyectos» (F08-H01, D-124)', () => {
    function sesionCon(permisos: string[]) {
      const simulada = instalarApiSimulada();
      simulada.responder(
        'GET',
        '/api/usuarios/sesion',
        json(200, { usuario: 'gestion.demo', roles: ['GESTOR_UNIDAD'], permisos }),
      );
      return simulada;
    }

    it('aparece para el Gestor, que solo tiene «Proyectos: lectura»', async () => {
      sesionCon(['PROYECTOS:LECTURA', 'PROYECTOS:ESCRITURA', 'PROYECTOS:APROBACION']);
      montarSpa('/');

      expect(await screen.findByRole('link', { name: 'Proyectos' })).toHaveAttribute(
        'href',
        '/proyectos',
      );
      expect(screen.queryByRole('link', { name: 'Docentes' })).not.toBeInTheDocument();
      expect(screen.queryByRole('link', { name: 'Cargos' })).not.toBeInTheDocument();
    });

    it('la ruta /proyectos abre la pantalla y no el acceso no autorizado', async () => {
      const simulada = sesionCon(['PROYECTOS:LECTURA']);
      simulada.responder(
        'GET',
        '/api/docentes/referencias',
        json(200, { carreras: [], asignaturas: [], camposAmplios: [], unidades: [], periodos: [] }),
      );
      simulada.responder('GET', '/api/docentes/proyectos', json(200, []));
      montarSpa('/proyectos');

      expect(
        await screen.findByRole('heading', { name: 'Proyectos', level: 1 }),
      ).toBeInTheDocument();
      expect(screen.queryByText('Acceso no autorizado')).not.toBeInTheDocument();
    });
  });

  describe('la opción «Estado del periodo» (F02-H03, D-130)', () => {
    function sesionCon(permisos: string[]) {
      const simulada = instalarApiSimulada();
      simulada.responder(
        'GET',
        '/api/usuarios/sesion',
        json(200, { usuario: 'demo', roles: [], permisos }),
      );
      return simulada;
    }

    it('aparece con «Distributivo: lectura» sobre todo, después de «Periodos»', async () => {
      sesionCon(['DISTRIBUTIVO:LECTURA']);
      montarSpa('/');

      const enlace = await screen.findByRole('link', { name: 'Estado del periodo' });
      expect(enlace).toHaveAttribute('href', '/estado-del-periodo');
      const enlaces = screen.getAllByRole('link').map((uno) => uno.textContent);
      expect(enlaces.indexOf('Estado del periodo')).toBe(enlaces.indexOf('Periodos') + 1);
    });

    it('no aparece para el coordinador, que solo lee lo propio', async () => {
      sesionCon(['DISTRIBUTIVO:LECTURA:PROPIO', 'OFERTA:LECTURA:PROPIO']);
      montarSpa('/');

      expect(await screen.findByRole('link', { name: 'Periodos' })).toBeInTheDocument();
      expect(screen.queryByRole('link', { name: 'Estado del periodo' })).not.toBeInTheDocument();
    });

    it('la ruta directa le dice al coordinador que no tiene permiso', async () => {
      sesionCon(['DISTRIBUTIVO:LECTURA:PROPIO']);
      montarSpa('/estado-del-periodo');

      expect(await screen.findByText('Acceso no autorizado')).toBeInTheDocument();
      expect(
        screen.queryByRole('heading', { name: 'Estado del periodo', level: 1 }),
      ).not.toBeInTheDocument();
    });
  });
});
