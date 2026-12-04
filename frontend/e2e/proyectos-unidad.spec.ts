// F08-H01 en un navegador, con la API simulada: el Gestor de investigación o de vinculación abre
// «Proyectos», ve solo los de su unidad (los filtra el servidor, D-124), despliega los participantes
// con el teclado, filtra los no asignables y no ve acciones de escritura. Sin unidad, ve el aviso
// del catálogo. La accesibilidad, con axe-core (WCAG 2.1 AA), con el detalle desplegado.
// Desde F08-H02 (D-125), en la planificación de la unidad: confirma las horas de un participante con
// el teclado y oye el resultado; axe sobre el diálogo, ya en opacidad 1.
import AxeBuilder from '@axe-core/playwright';
import { expect, test, type Page } from '@playwright/test';
import { ingresar, simularApi } from './simulacion';

const GESTOR = {
  estado: 200,
  cuerpo: {
    usuario: 'gestion.demo',
    nombre: 'Gestión de investigación y vinculación (demo)',
    roles: ['GESTOR_UNIDAD'],
    permisos: [
      'PROYECTOS:APROBACION:PROPIO',
      'PROYECTOS:ESCRITURA:PROPIO',
      'PROYECTOS:LECTURA:PROPIO',
    ],
  },
};

const REFERENCIAS = {
  carreras: [{ codigo: '550715F02-P-0301', nombre: 'MECANICA AUTOMOTRIZ', siglas: 'MA' }],
  asignaturas: [],
  camposAmplios: [],
  unidades: [],
  periodos: [
    { codigo: '2026-I', nombre: 'Periodo 2026-I', inicio: '2026-04-06', fin: '2026-08-07' },
    { codigo: '2026-II', nombre: 'Periodo 2026-II', inicio: '2026-10-05', fin: '2027-02-05' },
  ],
};

const VINCULACION = {
  codigo: 'VIN-2026-01',
  nombre: 'Mantenimiento preventivo de vehículos para asociaciones de transporte rural',
  tipo: 'VINCULACION',
  carreras: ['550715F02-P-0301'],
  nombresDeCarreras: [{ codigo: '550715F02-P-0301', nombre: 'MECANICA AUTOMOTRIZ', siglas: 'MA' }],
  resolucionOcs: 'RES-OCS-PRUEBA-2026-012',
  fechaResolucion: '2026-02-26',
  estado: 'APROBADO',
  vigenciaInicio: '2026-04-01',
  vigenciaFin: '2027-03-31',
  director: '0109990234',
  nombreDelDirector: 'DOCENTE FICTICIO UNO',
  participantes: [
    { docente: '0109990234', nombre: 'DOCENTE FICTICIO UNO', rol: 'DIRECTOR', horas: 10 },
    { docente: '0109990218', nombre: 'DOCENTE FICTICIO DOS', rol: 'DOCENTE_APOYO', horas: 8 },
  ],
  horasAprobadas: 18,
};

const PRACTICAS = {
  ...VINCULACION,
  codigo: 'PPP-2026-MA',
  nombre: 'Prácticas preprofesionales Mecánica Automotriz 2026-I',
  tipo: 'PRACTICAS_PREPROFESIONALES',
  vigenciaInicio: '2026-04-06',
  vigenciaFin: '2026-08-14',
  participantes: [
    { docente: '0109990341', nombre: 'DOCENTE FICTICIO TRES', rol: 'TUTOR_PRACTICAS', horas: 2 },
  ],
  horasAprobadas: 2,
};

/** Lo que responde el servidor a G-VIN en 2026-II: las prácticas de 2026-I no son asignables. */
function proyectosDeVinculacion(periodo: string | null) {
  if (periodo !== '2026-II') {
    return [VINCULACION, PRACTICAS];
  }
  return [
    { ...VINCULACION, asignable: true, motivos: [] },
    { ...PRACTICAS, asignable: false, motivos: ['VIGENCIA'] },
  ];
}

async function abrir(pagina: Page, conUnidad = true) {
  await simularApi(pagina, { sesion: GESTOR });
  await pagina.route('**/api/docentes/referencias', (ruta) => ruta.fulfill({ json: REFERENCIAS }));
  await pagina.route('**/api/docentes/docentes*', (ruta) =>
    ruta.fulfill({ status: 403, json: { titulo: 'Acceso no autorizado', descripcion: '' } }),
  );
  await pagina.route('**/api/docentes/proyectos*', (ruta) => {
    if (!conUnidad) {
      return ruta.fulfill({
        status: 403,
        json: {
          titulo: 'Falta tu unidad',
          descripcion:
            'Todavía no tienes una unidad indicada. Pide al Administrador del sistema que la indique en «Roles de usuarios».',
          codigo: 'COMUN_UNIDAD_SIN_INDICAR',
        },
      });
    }
    const periodo = new URL(ruta.request().url()).searchParams.get('periodo');
    return ruta.fulfill({ json: proyectosDeVinculacion(periodo) });
  });
  await pagina.goto('/iniciar-sesion');
  await ingresar(pagina, 'gestion.demo');
  await pagina.getByRole('link', { name: 'Proyectos' }).click();
}

async function sinFallas(pagina: Page) {
  const resultado = await new AxeBuilder({ page: pagina })
    .withTags(['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa'])
    .analyze();
  const fallas = resultado.violations.map(
    (falla) =>
      `${falla.id} (${falla.impact}): ${falla.nodes.map((nodo) => nodo.target.join(' ')).join(', ')}`,
  );
  expect(fallas, fallas.join('\n')).toEqual([]);
}

test('el Gestor ve los proyectos de su unidad, despliega los participantes y filtra', async ({
  page,
}) => {
  await abrir(page);
  const tabla = page.getByRole('table', { name: 'Proyectos' });

  await expect(page.getByLabel('Periodo')).toHaveValue('2026-II');
  await expect(tabla).toContainText('VIN-2026-01');
  await expect(tabla).toContainText('No asignable: fuera de vigencia en este periodo');
  await expect(page.getByRole('button', { name: 'Registrar proyecto' })).toHaveCount(0);
  await expect(tabla.getByRole('button', { name: /^Corregir/ })).toHaveCount(0);

  // Con el teclado: desplegar los participantes de VIN-2026-01.
  const boton = tabla.getByRole('button', { name: 'Ver participantes de VIN-2026-01' });
  await boton.focus();
  await page.keyboard.press('Enter');
  await expect(boton).toHaveAttribute('aria-expanded', 'true');
  const detalle = page.getByRole('table', { name: 'Participantes de VIN-2026-01' });
  await expect(detalle).toContainText('DOCENTE FICTICIO DOS');
  await expect(page.getByText('Suman 18 h de las 18 h aprobadas.')).toBeVisible();

  await page.getByLabel('Mostrar').selectOption('NO_ASIGNABLES');
  await expect(tabla).toContainText('PPP-2026-MA');
  await expect(tabla).not.toContainText('VIN-2026-01');
});

test('el Gestor sin unidad ve el aviso del catálogo y ninguna tabla', async ({ page }) => {
  await abrir(page, false);

  await expect(page.getByRole('alert').filter({ hasText: 'Falta tu unidad' })).toContainText(
    'Roles de usuarios',
  );
  await expect(page.getByRole('table', { name: 'Proyectos' })).toHaveCount(0);
});

test.describe('accesibilidad de «Proyectos» para el Gestor', () => {
  test.skip(({ browserName }) => browserName !== 'chromium', 'axe-core corre solo en Chromium');

  test('la lista con el detalle desplegado y el aviso sin unidad', async ({ page }) => {
    await abrir(page);
    const tabla = page.getByRole('table', { name: 'Proyectos' });
    await tabla.getByRole('button', { name: 'Ver participantes de VIN-2026-01' }).click();
    await expect(page.getByRole('table', { name: 'Participantes de VIN-2026-01' })).toBeVisible();
    await sinFallas(page);
  });

  test('el aviso sin unidad', async ({ page }) => {
    await abrir(page, false);
    await expect(page.getByRole('alert').filter({ hasText: 'Falta tu unidad' })).toBeVisible();
    await sinFallas(page);
  });
});

// --- F08-H02, D-125: confirmar las horas en la planificación de la unidad ---

const PLANIFICACION = {
  creado: true,
  etapaAbierta: true,
  confirmaciones: [] as Record<string, unknown>[],
  deLasCarreras: [{ docente: '0109990218', proyecto: 'VIN-2026-01', carrera: 'MA', horas: 2 }],
};

const POSIBLES = {
  docente: '0109990218',
  actividades: [
    {
      actividad: '142-a',
      nombre: 'Vincular con la sociedad',
      componente: 'VINCULACION',
      disponible: true,
      exigeProyecto: true,
      proyectos: [{ codigo: 'VIN-2026-01', nombre: VINCULACION.nombre }],
    },
    {
      actividad: '142-b',
      nombre: 'Coordinar un proyecto de vinculación',
      componente: 'VINCULACION',
      disponible: true,
      exigeProyecto: true,
      proyectos: [{ codigo: 'VIN-2026-01', nombre: VINCULACION.nombre }],
    },
  ],
};

async function abrirLaPlanificacion(pagina: Page) {
  const confirmadas: Record<string, unknown>[] = [];
  await simularApi(pagina, { sesion: GESTOR });
  await pagina.route('**/api/docentes/referencias', (ruta) => ruta.fulfill({ json: REFERENCIAS }));
  await pagina.route('**/api/docentes/proyectos*', (ruta) =>
    ruta.fulfill({ json: [{ ...VINCULACION, asignable: true, motivos: [], unidad: 'G-VIN' }] }),
  );
  await pagina.route('**/api/generacion/periodos/2026-II/unidades/G-VIN/planificacion', (ruta) =>
    ruta.fulfill({ json: { ...PLANIFICACION, confirmaciones: confirmadas } }),
  );
  await pagina.route(
    '**/api/generacion/periodos/2026-II/docentes/0109990218/actividades-posibles',
    (ruta) => ruta.fulfill({ json: POSIBLES }),
  );
  await pagina.route(
    '**/api/generacion/periodos/2026-II/unidades/G-VIN/docentes/0109990218/actividades/*',
    async (ruta) => {
      const cuerpo = ruta.request().postDataJSON() as { horas: number; proyecto: string };
      const actividad = ruta.request().url().split('/').at(-1) ?? '';
      confirmadas.push({
        docente: '0109990218',
        nombreDocente: 'DOCENTE FICTICIO DOS',
        actividad,
        nombreActividad: 'Coordinar un proyecto de vinculación',
        componente: 'VINCULACION',
        proyecto: cuerpo.proyecto,
        nombreProyecto: VINCULACION.nombre,
        horas: cuerpo.horas,
      });
      await ruta.fulfill({
        json: {
          actividad: {
            actividad,
            nombre: 'Coordinar un proyecto de vinculación',
            componente: 'VINCULACION',
            horas: cuerpo.horas,
          },
        },
      });
    },
  );
  await pagina.goto('/iniciar-sesion');
  await ingresar(pagina, 'gestion.demo');
  await pagina.getByRole('link', { name: 'Proyectos' }).click();
  const tabla = pagina.getByRole('table', { name: 'Proyectos' });
  const boton = tabla.getByRole('button', { name: 'Ver participantes de VIN-2026-01' });
  await boton.focus();
  await pagina.keyboard.press('Enter');
  const detalle = pagina.getByRole('table', { name: 'Participantes de VIN-2026-01' });
  await expect(detalle).toContainText('MA: 2 h');
  return detalle;
}

test('el Gestor confirma las horas de un participante con el teclado y oye el resultado', async ({
  page,
}) => {
  const detalle = await abrirLaPlanificacion(page);
  // 8 aprobadas y 2 de la carrera MA: quedan 6.
  await expect(detalle).toContainText('6 h');

  await detalle.getByRole('button', { name: 'Confirmar horas de DOCENTE FICTICIO DOS' }).focus();
  await page.keyboard.press('Enter');
  const dialogo = page.getByRole('dialog', { name: 'Confirmar horas' });
  await expect(dialogo).toBeVisible();
  await expect(dialogo.getByText(/Quedan 6 h de las aprobadas/)).toBeVisible();
  await dialogo.getByLabel('Actividad').selectOption('142-b');
  await dialogo.getByLabel('Horas semanales').focus();
  await page.keyboard.type('6');
  await page.keyboard.press('Tab');
  await page.keyboard.press('Tab');
  await expect(dialogo.getByRole('button', { name: 'Confirmar' })).toBeFocused();
  await page.keyboard.press('Enter');

  await expect(dialogo).toBeHidden();
  await expect(page.getByRole('status').filter({ hasText: 'Horas guardadas' })).toHaveText(
    'Horas guardadas para DOCENTE FICTICIO DOS.',
  );
  await expect(detalle).toContainText('6 h · Coordinar un proyecto de vinculación');
  await expect(detalle).toContainText('0 h');
});

test.describe('accesibilidad de la confirmación de horas', () => {
  test.skip(({ browserName }) => browserName !== 'chromium', 'axe-core corre solo en Chromium');

  test('el detalle con las acciones y el diálogo abierto, con las horas marcadas en rojo', async ({
    page,
  }) => {
    const detalle = await abrirLaPlanificacion(page);
    await sinFallas(page);

    await detalle.getByRole('button', { name: 'Confirmar horas de DOCENTE FICTICIO DOS' }).click();
    const dialogo = page.getByRole('dialog', { name: 'Confirmar horas' });
    // Sin esperar a que termine la transición, axe mide el contraste a media opacidad.
    await expect(page.locator('.MuiDialog-container')).toHaveCSS('opacity', '1');
    await sinFallas(page);

    await dialogo.getByLabel('Horas semanales').fill('9');
    await dialogo.getByRole('button', { name: 'Confirmar' }).click();
    await expect(dialogo.getByText('Pasa las 6 h que quedan de las aprobadas.')).toBeVisible();
    await sinFallas(page);
  });
});
