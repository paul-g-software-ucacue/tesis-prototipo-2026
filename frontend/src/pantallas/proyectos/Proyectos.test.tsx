// La pantalla «Proyectos» (F03-H05, FR-013, RF-18): en el periodo elegido, cada proyecto dice si es
// asignable o por qué no; con escritura, registrar y corregir con las carreras y los participantes
// como listas y la validación en pantalla (principio XIV); sin escritura, solo lectura.
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { instalarApiSimulada, json, type ApiSimulada } from '../../pruebas/apiSimulada';
import { elegirEscribiendo } from '../../pruebas/elegirEscribiendo';
import { montarSpa } from '../../pruebas/montarSpa';
import { cerrarSesion, iniciarSesion } from '../../sesion/almacen';
import { REFERENCIAS, RESUMENES } from '../docentes/datosDePrueba';
import {
  INVESTIGACION,
  INVESTIGACION_DE_LA_UNIDAD,
  PLANIFICACION_ABIERTA,
  POSIBLES_DEL_DIRECTOR,
  PRACTICAS_FUERA_DE_VIGENCIA,
  VINCULACION_FUERA_DE_VIGENCIA,
} from './datosDePrueba';

const TALENTO_HUMANO = ['DOCENTES:LECTURA', 'DOCENTES:ESCRITURA'];
const CONSOLIDACION = ['OFERTA:LECTURA', 'DISTRIBUTIVO:LECTURA'];
/** El Gestor de investigación o de vinculación: solo «Proyectos», sobre lo propio (D-65). */
const GESTOR = [
  'PROYECTOS:LECTURA:PROPIO',
  'PROYECTOS:ESCRITURA:PROPIO',
  'PROYECTOS:APROBACION:PROPIO',
];
const PROYECTOS = '/api/docentes/proyectos';

function sesionCon(simulada: ApiSimulada, usuario: string, permisos: string[]) {
  simulada.responder(
    'GET',
    '/api/usuarios/sesion',
    json(200, { usuario, nombre: `${usuario} (demo)`, roles: [], permisos }),
  );
}

async function escribir(
  usuario: ReturnType<typeof userEvent.setup>,
  campo: HTMLElement,
  texto: string,
) {
  await usuario.click(campo);
  await usuario.paste(texto);
}

describe('Proyectos', () => {
  let simulada: ApiSimulada;

  beforeEach(() => {
    simulada = instalarApiSimulada();
    simulada.responder('GET', PROYECTOS, json(200, [INVESTIGACION, PRACTICAS_FUERA_DE_VIGENCIA]));
    simulada.responder('GET', '/api/docentes/docentes', json(200, RESUMENES));
    simulada.responder('GET', '/api/docentes/referencias', json(200, REFERENCIAS));
    iniciarSesion('cabecera.cuerpo.firma', new Date(Date.now() + 60_000));
  });

  afterEach(() => {
    cerrarSesion();
  });

  it('elige el periodo más reciente y dice si cada proyecto es asignable o por qué no', async () => {
    sesionCon(simulada, 'consolidacion.demo', CONSOLIDACION);
    const usuario = userEvent.setup();
    montarSpa('/proyectos');

    const tabla = await screen.findByRole('table', { name: 'Proyectos' });
    expect(screen.getByLabelText('Periodo')).toHaveValue('2026-II');
    expect(within(tabla).getByText('Asignable')).toBeInTheDocument();
    expect(
      within(tabla).getByText('No asignable: por su estado y fuera de vigencia en este periodo'),
    ).toBeInTheDocument();
    expect(within(tabla).getByText('Prácticas preprofesionales')).toBeInTheDocument();
    expect(within(tabla).getByText('2,5')).toBeInTheDocument();
    await waitFor(() =>
      expect(
        simulada.peticiones.some((peticion) => new URL(peticion.url).search === '?periodo=2026-II'),
      ).toBe(true),
    );

    await usuario.selectOptions(screen.getByLabelText('Periodo'), '2026-I');
    await waitFor(() =>
      expect(
        simulada.peticiones.some((peticion) => new URL(peticion.url).search === '?periodo=2026-I'),
      ).toBe(true),
    );
  });

  it('sin escritura no ofrece acciones y dice por qué', async () => {
    sesionCon(simulada, 'consolidacion.demo', CONSOLIDACION);
    montarSpa('/proyectos');

    expect(
      await screen.findByText('Solo lectura: tu rol no registra ni corrige proyectos.'),
    ).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Registrar proyecto' })).not.toBeInTheDocument();
  });

  it('al registrar marca lo que falta y la suma de horas que pasa las aprobadas, sin enviar', async () => {
    sesionCon(simulada, 'datos.demo', TALENTO_HUMANO);
    simulada.responder('POST', PROYECTOS, json(201, INVESTIGACION));
    const usuario = userEvent.setup();
    montarSpa('/proyectos');

    await usuario.click(await screen.findByRole('button', { name: 'Registrar proyecto' }));
    const dialogo = await screen.findByRole('dialog', { name: 'Registrar proyecto' });
    await escribir(usuario, within(dialogo).getByLabelText('Código'), 'inv 2025_01');
    expect(within(dialogo).getByLabelText('Código')).toHaveValue('INV202501');
    await usuario.clear(within(dialogo).getByLabelText('Código'));
    await escribir(usuario, within(dialogo).getByLabelText('Código'), 'inv-2025-01');
    await escribir(usuario, within(dialogo).getByLabelText('Nombre'), 'Prototipo de monitoreo IoT');
    await usuario.selectOptions(within(dialogo).getByLabelText('Tipo'), 'INVESTIGACION');
    await escribir(
      usuario,
      within(dialogo).getByLabelText('Resolución del OCS'),
      'RES-OCS-PRUEBA-2025-040',
    );
    await escribir(usuario, within(dialogo).getByLabelText('Fecha de la resolución'), '2025-03-20');
    await escribir(usuario, within(dialogo).getByLabelText('Inicio de la vigencia'), '2025-04-01');
    await escribir(usuario, within(dialogo).getByLabelText('Fin de la vigencia'), '2026-12-31');
    await elegirEscribiendo(
      usuario,
      within(dialogo).getByRole('combobox', { name: 'Director' }),
      '0109990010',
    );
    await escribir(usuario, within(dialogo).getByLabelText('Horas semanales aprobadas'), '24');
    const carreras = within(dialogo).getByRole('group', { name: 'Carreras' });
    await usuario.selectOptions(within(carreras).getByLabelText('Carrera'), '550613A01-P-0301');
    const participantes = within(dialogo).getByRole('group', { name: 'Participantes' });
    await elegirEscribiendo(
      usuario,
      within(participantes).getByRole('combobox', { name: 'Docente' }),
      '0109990010',
    );
    await usuario.selectOptions(within(participantes).getByLabelText('Rol'), 'DIRECTOR');
    await escribir(usuario, within(participantes).getByLabelText('Horas'), '24,5');

    await usuario.click(within(dialogo).getByRole('button', { name: 'Registrar' }));
    expect(
      within(dialogo).getByText(
        'Las horas de los participantes suman 24,5 y pasan las 24 aprobadas.',
      ),
    ).toBeInTheDocument();
    expect(within(dialogo).getByRole('alert')).toHaveTextContent(
      'Revisa 1 campo marcados en rojo.',
    );
    expect(simulada.peticiones.some((peticion) => peticion.method === 'POST')).toBe(false);

    await usuario.clear(within(participantes).getByLabelText('Horas'));
    await escribir(usuario, within(participantes).getByLabelText('Horas'), '2,555');
    expect(
      within(participantes).getByText('Las horas admiten hasta dos decimales, como 2,5 o 2,75.'),
    ).toBeInTheDocument();
    await usuario.clear(within(participantes).getByLabelText('Horas'));
    await escribir(usuario, within(participantes).getByLabelText('Horas'), '14');
    await usuario.click(within(dialogo).getByRole('button', { name: 'Registrar' }));

    await waitFor(() =>
      expect(screen.queryByRole('dialog', { name: 'Registrar proyecto' })).not.toBeInTheDocument(),
    );
    const enviado = simulada.peticiones.find((peticion) => peticion.method === 'POST');
    expect(await enviado?.json()).toMatchObject({
      codigo: 'INV-2025-01',
      carreras: ['550613A01-P-0301'],
      participantes: [{ docente: '0109990010', rol: 'DIRECTOR', horas: 14 }],
      horasAprobadas: 24,
    });
  });

  it('un 400 del servidor marca su fila y un 409 muestra su título', async () => {
    sesionCon(simulada, 'datos.demo', TALENTO_HUMANO);
    simulada.responder(
      'PUT',
      `${PROYECTOS}/INV-2025-01`,
      json(400, {
        titulo: 'Solicitud inválida',
        descripcion: 'Revisa los campos marcados y vuelve a intentarlo.',
        codigo: 'COMUN_SOLICITUD_INVALIDA',
        detalles: [
          {
            campo: 'participantes[1].docente',
            descripcion: 'El participante tiene que ser un docente registrado',
          },
        ],
      }),
    );
    const usuario = userEvent.setup();
    montarSpa('/proyectos');

    await usuario.click(
      await screen.findByRole('button', { name: 'Corregir el proyecto INV-2025-01' }),
    );
    const dialogo = await screen.findByRole('dialog', { name: 'Corregir INV-2025-01' });
    expect(within(dialogo).getByLabelText('Código')).toBeDisabled();
    await usuario.click(within(dialogo).getByRole('button', { name: 'Guardar' }));

    const participantes = within(dialogo).getByRole('group', { name: 'Participantes' });
    expect(
      await within(participantes).findByText(
        'El participante tiene que ser un docente registrado.',
      ),
    ).toBeInTheDocument();
    expect(within(participantes).getAllByLabelText('Docente')[1]).toHaveAttribute(
      'aria-invalid',
      'true',
    );

    simulada.responder(
      'PUT',
      `${PROYECTOS}/INV-2025-01`,
      json(409, {
        titulo: 'Proyecto repetido',
        descripcion: 'Ya existe un proyecto con ese código. Búscalo y corrígelo.',
        codigo: 'DOCENTES_PROYECTO_REPETIDO',
      }),
    );
    await usuario.click(within(dialogo).getByRole('button', { name: 'Guardar' }));
    expect(await within(dialogo).findByText('Proyecto repetido')).toBeInTheDocument();
  });

  describe('para el Gestor de investigación o de vinculación (F08-H01)', () => {
    beforeEach(() => {
      sesionCon(simulada, 'gestion.demo', GESTOR);
      simulada.responder(
        'GET',
        PROYECTOS,
        json(200, [INVESTIGACION, PRACTICAS_FUERA_DE_VIGENCIA, VINCULACION_FUERA_DE_VIGENCIA]),
      );
    });

    it('ve sus proyectos en solo lectura, sin pedir la lista de docentes', async () => {
      montarSpa('/proyectos');

      const tabla = await screen.findByRole('table', { name: 'Proyectos' });
      expect(within(tabla).getByText('INV-2025-01')).toBeInTheDocument();
      expect(screen.queryByRole('button', { name: 'Registrar proyecto' })).not.toBeInTheDocument();
      expect(within(tabla).queryByRole('button', { name: /^Corregir/ })).not.toBeInTheDocument();
      expect(
        simulada.peticiones.some(
          (peticion) => new URL(peticion.url).pathname === '/api/docentes/docentes',
        ),
      ).toBe(false);
    });

    it('despliega el detalle del proyecto con la resolución, las carreras y los participantes', async () => {
      const usuario = userEvent.setup();
      montarSpa('/proyectos');

      const tabla = await screen.findByRole('table', { name: 'Proyectos' });
      const boton = within(tabla).getByRole('button', {
        name: 'Ver participantes de INV-2025-01',
      });
      expect(boton).toHaveAttribute('aria-expanded', 'false');
      await usuario.click(boton);

      expect(boton).toHaveAttribute('aria-expanded', 'true');
      const detalle = await screen.findByRole('table', {
        name: 'Participantes de INV-2025-01',
      });
      expect(within(detalle).getByText('0109990028')).toBeInTheDocument();
      expect(within(detalle).getByText('CABRERA VAZQUEZ ANA GABRIELA')).toBeInTheDocument();
      expect(within(detalle).getByText('Investigador')).toBeInTheDocument();
      expect(screen.getByText(/RES-OCS-PRUEBA-2025-040 del 2025-03-20/)).toBeInTheDocument();
      expect(screen.getByText(/DESARROLLO DE SOFTWARE/)).toBeInTheDocument();
      expect(screen.getByText('Suman 24 h de las 24 h aprobadas.')).toBeInTheDocument();
    });

    it('sin unidad indicada muestra el aviso del catálogo y ninguna tabla', async () => {
      simulada.responder(
        'GET',
        PROYECTOS,
        json(403, {
          titulo: 'Falta tu unidad',
          descripcion:
            'Todavía no tienes una unidad indicada. Pide al Administrador del sistema que la indique en «Roles de usuarios».',
          codigo: 'COMUN_UNIDAD_SIN_INDICAR',
        }),
      );
      montarSpa('/proyectos');

      const aviso = await screen.findByRole('alert');
      expect(aviso).toHaveTextContent('Falta tu unidad');
      expect(aviso).toHaveTextContent('Roles de usuarios');
      expect(screen.queryByRole('table', { name: 'Proyectos' })).not.toBeInTheDocument();
    });

    it('con una unidad no válida muestra el aviso del catálogo y ninguna tabla', async () => {
      simulada.responder(
        'GET',
        PROYECTOS,
        json(409, {
          titulo: 'Tu unidad no es válida',
          descripcion:
            'Tu unidad no está activa o no es de investigación ni de vinculación. Pide al Administrador del sistema que indique otra en «Roles de usuarios».',
          codigo: 'DOCENTES_UNIDAD_NO_VALIDA',
        }),
      );
      montarSpa('/proyectos');

      expect(await screen.findByRole('alert')).toHaveTextContent('Tu unidad no es válida');
      expect(screen.queryByRole('table', { name: 'Proyectos' })).not.toBeInTheDocument();
    });

    it('si fallan las referencias, lo dice y no lista proyectos a medias', async () => {
      simulada.responder(
        'GET',
        '/api/docentes/referencias',
        json(503, {
          titulo: 'Servicio no disponible',
          descripcion: 'El servicio no responde. Intenta de nuevo en unos minutos.',
          codigo: 'COMUN_SERVICIO_NO_DISPONIBLE',
        }),
      );
      montarSpa('/proyectos');

      expect(await screen.findByRole('alert')).toHaveTextContent('Servicio no disponible');
      expect(screen.queryByRole('table', { name: 'Proyectos' })).not.toBeInTheDocument();
    });

    it('sin periodos registrados lo dice y no lista proyectos', async () => {
      simulada.responder(
        'GET',
        '/api/docentes/referencias',
        json(200, { ...REFERENCIAS, periodos: [] }),
      );
      montarSpa('/proyectos');

      expect(await screen.findByText('Todavía no hay periodos registrados.')).toBeInTheDocument();
      expect(screen.queryByRole('table', { name: 'Proyectos' })).not.toBeInTheDocument();
    });

    it('dice «fuera de vigencia» y filtra los asignables y los no asignables', async () => {
      const usuario = userEvent.setup();
      montarSpa('/proyectos');

      const tabla = await screen.findByRole('table', { name: 'Proyectos' });
      expect(
        within(tabla).getByText('No asignable: fuera de vigencia en este periodo'),
      ).toBeInTheDocument();
      expect(within(tabla).getAllByRole('row')).toHaveLength(4);

      await usuario.selectOptions(screen.getByLabelText('Mostrar'), 'NO_ASIGNABLES');
      expect(within(tabla).queryByText('INV-2025-01')).not.toBeInTheDocument();
      expect(within(tabla).getByText('VIN-2026-02')).toBeInTheDocument();
      expect(within(tabla).getByText('PPP-2026-DS')).toBeInTheDocument();

      await usuario.selectOptions(screen.getByLabelText('Mostrar'), 'ASIGNABLES');
      expect(within(tabla).getByText('INV-2025-01')).toBeInTheDocument();
      expect(within(tabla).queryByText('VIN-2026-02')).not.toBeInTheDocument();
      expect(screen.getByText('1 proyecto de 3')).toBeInTheDocument();
    });

    it('sin periodo elegido, el filtro está desactivado', async () => {
      const usuario = userEvent.setup();
      montarSpa('/proyectos');

      await screen.findByRole('table', { name: 'Proyectos' });
      await usuario.selectOptions(screen.getByLabelText('Periodo'), '');
      expect(screen.getByLabelText('Mostrar')).toBeDisabled();
    });
  });

  describe('la planificación de la unidad (F08-H02, D-125)', () => {
    const PLANIFICACION = '/api/generacion/periodos/2026-II/unidades/G-INV/planificacion';
    const DIRECTOR =
      '/api/generacion/periodos/2026-II/unidades/G-INV/docentes/0109990010/actividades/141-b';
    const INVESTIGADORA =
      '/api/generacion/periodos/2026-II/unidades/G-INV/docentes/0109990028/actividades/141-a';

    beforeEach(() => {
      sesionCon(simulada, 'gestion.demo', GESTOR);
      simulada.responder('GET', PROYECTOS, json(200, [INVESTIGACION_DE_LA_UNIDAD]));
      simulada.responder('GET', PLANIFICACION, json(200, PLANIFICACION_ABIERTA));
      simulada.responder(
        'GET',
        '/api/generacion/periodos/2026-II/docentes/0109990010/actividades-posibles',
        json(200, POSIBLES_DEL_DIRECTOR),
      );
    });

    async function abrirElDetalle(usuario: ReturnType<typeof userEvent.setup>) {
      montarSpa('/proyectos');
      const tabla = await screen.findByRole('table', { name: 'Proyectos' });
      await usuario.click(
        within(tabla).getByRole('button', { name: 'Ver participantes de INV-2025-01' }),
      );
      const detalle = await screen.findByRole('table', { name: 'Participantes de INV-2025-01' });
      await within(detalle).findByText('Quedan');
      return detalle;
    }

    it('por participante muestra las aprobadas, las confirmadas, las de las carreras y lo que queda', async () => {
      const usuario = userEvent.setup();
      const detalle = await abrirElDetalle(usuario);

      const fila = within(detalle).getByText('CABRERA VAZQUEZ ANA GABRIELA').closest('tr');
      expect(fila).not.toBeNull();
      const celdas = within(fila as HTMLElement);
      expect(celdas.getByText('4 h · Investigar en un proyecto')).toBeInTheDocument();
      expect(celdas.getByText('TDS: 2 h')).toBeInTheDocument();
      expect(celdas.getByText('4 h')).toBeInTheDocument();
      const director = within(
        within(detalle).getByText('PERALTA MALDONADO JUAN ANDRES').closest('tr') as HTMLElement,
      );
      expect(director.getByText('14 h')).toBeInTheDocument();
    });

    it('confirma con la actividad del tipo, valida las horas en pantalla y anuncia el resultado', async () => {
      simulada.responder('PUT', DIRECTOR, () => json(200, { actividad: {} }));
      const usuario = userEvent.setup();
      await abrirElDetalle(usuario);

      await usuario.click(
        screen.getByRole('button', { name: 'Confirmar horas de PERALTA MALDONADO JUAN ANDRES' }),
      );
      const dialogo = await screen.findByRole('dialog', { name: 'Confirmar horas' });
      const actividad = within(dialogo).getByLabelText('Actividad');
      await within(dialogo).findByRole('option', {
        name: '141 b) Dirigir un proyecto de investigación',
      });
      // Solo las del tipo del proyecto: la de vinculación no se ofrece.
      expect(within(actividad).queryByText(/142 a\)/)).not.toBeInTheDocument();
      await usuario.selectOptions(actividad, '141-b');

      const horas = within(dialogo).getByLabelText('Horas semanales');
      await escribir(usuario, horas, '0');
      await usuario.click(within(dialogo).getByRole('button', { name: 'Confirmar' }));
      expect(
        within(dialogo).getByText(
          'Escribe unas horas mayores que 0 y hasta 40, con hasta dos decimales.',
        ),
      ).toBeInTheDocument();
      await usuario.clear(horas);
      await escribir(usuario, horas, '14,5');
      await usuario.click(within(dialogo).getByRole('button', { name: 'Confirmar' }));
      expect(
        within(dialogo).getByText('Pasa las 14 h que quedan de las aprobadas.'),
      ).toBeInTheDocument();
      expect(simulada.peticiones.some((una) => una.method === 'PUT')).toBe(false);

      await usuario.clear(horas);
      await escribir(usuario, horas, '14');
      await usuario.click(within(dialogo).getByRole('button', { name: 'Confirmar' }));

      expect(
        await screen.findByText('Horas guardadas para PERALTA MALDONADO JUAN ANDRES.'),
      ).toHaveAttribute('role', 'status');
      const confirmada = simulada.peticiones.find((una) => una.method === 'PUT');
      expect(await confirmada?.json()).toEqual({ horas: 14, proyecto: 'INV-2025-01' });
      expect(screen.queryByRole('dialog', { name: 'Confirmar horas' })).not.toBeInTheDocument();
    });

    it('el 409 del tope o de las reglas se muestra en el diálogo, sin cerrarlo', async () => {
      simulada.responder(
        'PUT',
        DIRECTOR,
        json(409, {
          titulo: 'Más horas que las aprobadas',
          descripcion:
            'Esas horas pasan las aprobadas para el participante en el proyecto. Revisa las aprobadas y las ya asignadas.',
          codigo: 'GENERACION_HORAS_DEL_PROYECTO_EXCEDIDAS',
          detalles: [
            { campo: 'aprobadas', descripcion: '14 h.' },
            { campo: 'asignadas', descripcion: '4 h.' },
          ],
        }),
      );
      const usuario = userEvent.setup();
      await abrirElDetalle(usuario);
      await usuario.click(
        screen.getByRole('button', { name: 'Confirmar horas de PERALTA MALDONADO JUAN ANDRES' }),
      );
      const dialogo = await screen.findByRole('dialog', { name: 'Confirmar horas' });
      await within(dialogo).findByRole('option', {
        name: '141 b) Dirigir un proyecto de investigación',
      });
      await usuario.selectOptions(within(dialogo).getByLabelText('Actividad'), '141-b');
      await escribir(usuario, within(dialogo).getByLabelText('Horas semanales'), '12');
      await usuario.click(within(dialogo).getByRole('button', { name: 'Confirmar' }));

      expect(await within(dialogo).findByText('Más horas que las aprobadas')).toBeInTheDocument();
      expect(within(dialogo).getByText('14 h.')).toBeInTheDocument();
    });

    it('corrige con la actividad fija y quita con el resultado anunciado', async () => {
      simulada.responder('PUT', INVESTIGADORA, json(200, { actividad: {} }));
      simulada.responder('DELETE', INVESTIGADORA, new Response(null, { status: 204 }));
      const usuario = userEvent.setup();
      await abrirElDetalle(usuario);

      await usuario.click(
        screen.getByRole('button', {
          name: 'Corregir las horas de CABRERA VAZQUEZ ANA GABRIELA en 141-a',
        }),
      );
      const dialogo = await screen.findByRole('dialog', { name: 'Corregir horas' });
      expect(
        within(dialogo).getByText('Actividad: 141 a) Investigar en un proyecto.'),
      ).toBeInTheDocument();
      expect(within(dialogo).getByLabelText('Horas semanales')).toHaveValue('4');
      // Quedan 4 h más las 4 h que se corrigen.
      expect(within(dialogo).getByText(/Quedan 8 h de las aprobadas/)).toBeInTheDocument();
      await usuario.click(within(dialogo).getByRole('button', { name: 'Cancelar' }));

      await usuario.click(
        screen.getByRole('button', {
          name: 'Quitar las horas de CABRERA VAZQUEZ ANA GABRIELA en 141-a',
        }),
      );
      expect(
        await screen.findByText('Horas quitadas a CABRERA VAZQUEZ ANA GABRIELA.'),
      ).toBeInTheDocument();
      const quitada = simulada.peticiones.find((una) => una.method === 'DELETE');
      expect(new URL(quitada?.url ?? 'http://x').search).toBe('?proyecto=INV-2025-01');
    });

    it('fuera de la etapa no ofrece acciones y dice por qué', async () => {
      simulada.responder(
        'GET',
        PLANIFICACION,
        json(200, { ...PLANIFICACION_ABIERTA, etapaAbierta: false }),
      );
      const usuario = userEvent.setup();
      const detalle = await abrirElDetalle(usuario);

      expect(
        screen.getByText(
          /Las horas se confirman solo en la planificación de investigación y vinculación/,
        ),
      ).toBeInTheDocument();
      expect(within(detalle).queryByRole('button')).not.toBeInTheDocument();
      expect(within(detalle).queryByText('Acciones')).not.toBeInTheDocument();
    });
  });
});
