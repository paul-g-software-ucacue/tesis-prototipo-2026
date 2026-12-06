// El tablero en un navegador, con la API simulada (historia 1 de D-131, D-132): el Vicerrector
// pasa de pestaña, filtra por unidad, recorre el árbol con el teclado y abre la tabla, con axe-core
// sin fallas con el árbol abierto y con la tabla (WCAG 2.1 AA, SC-006); el Coordinador no ve las
// pestañas.
import AxeBuilder from '@axe-core/playwright';
import { expect, test, type Page } from '@playwright/test';
import { ingresar, simularApi } from './simulacion';

const VICERRECTOR = {
  estado: 200,
  cuerpo: {
    usuario: 'vicerrectorado.demo',
    nombre: 'Vicerrector académico (demo)',
    roles: ['VICERRECTOR'],
    permisos: ['DISTRIBUTIVO:LECTURA', 'DISTRIBUTIVO:ESCRITURA'],
  },
};

const COORDINADOR = {
  estado: 200,
  cuerpo: {
    usuario: 'coordinacion.demo',
    nombre: 'Coordinador de carrera (demo)',
    roles: ['COORDINADOR_CARRERA'],
    permisos: ['DISTRIBUTIVO:LECTURA:PROPIO', 'OFERTA:LECTURA:PROPIO'],
  },
};

const PERIODOS = [
  {
    codigo: '2026-II',
    nombre: 'Periodo académico 2026-II',
    inicio: '2026-09-01',
    fin: '2027-02-28',
    estado: 'PLANIFICACION',
  },
];

const ESTADO = {
  periodo: '2026-II',
  consultadoEn: '2026-12-05T21:40:00Z',
  creado: true,
  seccionesSinCargar: ['DISTRIBUTIVO', 'FIRMAS', 'INCONSISTENCIAS'],
};

const RECORRIDO = {
  periodo: '2026-II',
  consultadoEn: '2026-12-05T21:40:00Z',
  creado: true,
  seccionesSinCargar: [],
  carreras: [
    { codigo: 'CON', nombre: 'Contabilidad', sede: 'S01', nombreDeSede: 'Matriz Cuenca' },
    { codigo: 'DSW', nombre: 'Desarrollo de Software', sede: 'S01', nombreDeSede: 'Matriz Cuenca' },
    { codigo: 'RED', nombre: 'Redes', sede: 'S02', nombreDeSede: 'Extensión Azogues' },
  ],
  etapas: [
    { etapa: 'BORRADOR_CARRERA', nombre: 'Borrador de las carreras', plazoDias: 10 },
    { etapa: 'EN_CONSOLIDACION', nombre: 'Consolidación', plazoDias: 1 },
    { etapa: 'CONGELADO_EN_FIRMA', nombre: 'En firma', plazoDias: 5 },
    { etapa: 'PUBLICADO', nombre: 'Publicado' },
  ],
  tramos: [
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
      etapa: 'CONGELADO_EN_FIRMA',
      nombreDeEtapa: 'En firma',
      version: 1,
      llegada: '2026-12-04T15:00:00Z',
      plazo: { dias: 5, fechaLimite: '2026-12-09', estado: 'A_TIEMPO', diasVencidos: 0 },
    },
  ],
  eventos: [
    {
      tipo: 'ENVIO_PARCIAL',
      desde: 'BORRADOR_CARRERA',
      hacia: 'BORRADOR_CARRERA',
      carrera: 'RED',
      version: 1,
      quien: 'otra.coordinacion',
      nombre: 'Coordinación de Redes (demo)',
      rol: 'COORDINADOR_CARRERA',
      momento: '2026-12-02T15:00:00Z',
    },
  ],
  firmas: [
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
        { orden: 2, rotulo: 'Revisado por', estado: 'EN_TURNO' },
      ],
    },
  ],
};

// El avance por carrera (D-133): una carrera enviada y otra en elaboración, con inconsistencias.
const AVANCE = {
  periodo: '2026-II',
  consultadoEn: '2026-12-05T21:40:00Z',
  creado: true,
  seccionesSinCargar: [],
  parciales: RECORRIDO.carreras.map((carrera, indice) => ({
    carrera: carrera.codigo,
    nombre: carrera.codigo,
    estado: indice === 0 ? 'EN_ELABORACION' : 'ENVIADO',
  })),
  inconsistencias: {
    version: 1,
    carreras: [
      ...RECORRIDO.carreras.map((carrera) => ({
        carrera: carrera.codigo,
        duras: 1,
        blandas: 2,
        justificadas: 1,
      })),
      { duras: 1, blandas: 0, justificadas: 0 },
    ],
  },
};

async function entrar(pagina: Page, sesion: typeof VICERRECTOR) {
  await simularApi(pagina, { sesion });
  await pagina.route('**/api/academico/periodos', (ruta) => ruta.fulfill({ json: PERIODOS }));
  await pagina.route('**/api/dashboard/periodos/*/estado', (ruta) =>
    ruta.fulfill({ json: ESTADO }),
  );
  await pagina.route('**/api/dashboard/periodos/*/recorrido', (ruta) =>
    ruta.fulfill({ json: RECORRIDO }),
  );
  await pagina.route('**/api/dashboard/periodos/*/avance', (ruta) =>
    ruta.fulfill({ json: AVANCE }),
  );
  await pagina.goto('/iniciar-sesion');
  await ingresar(pagina, sesion.cuerpo.usuario);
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

test('el Vicerrector pasa al tablero, filtra, recorre el árbol con el teclado y abre la tabla', async ({
  page,
}) => {
  await entrar(page, VICERRECTOR);
  await page.getByRole('link', { name: 'Estado del periodo' }).click();
  await page.getByRole('tab', { name: 'Tablero' }).click();

  await expect(page.getByRole('heading', { level: 1, name: 'Tablero' })).toBeVisible();
  await expect(page).toHaveURL(/\/tablero\?periodo=2026-II$/);

  // La pestaña del avance por carrera, por omisión, con su dona y su tabla.
  await expect(page.getByRole('tab', { name: 'Avance por carrera' })).toHaveAttribute(
    'aria-selected',
    'true',
  );
  await expect(page.getByRole('region', { name: 'Parciales por estado' })).toBeVisible();
  await sinFallas(page);
  const parcialesAntes = await page
    .getByRole('region', { name: 'Parciales enviados' })
    .getByRole('paragraph')
    .first()
    .textContent();

  await page.getByLabel('Unidad').selectOption('S02');
  await expect(page).toHaveURL(/unidad=S02/);
  await expect(page.getByText('Unidad: Extensión Azogues')).toBeVisible();
  // La unidad cambia los indicadores del avance.
  await expect(
    page.getByRole('region', { name: 'Parciales enviados' }).getByRole('paragraph').first(),
  ).not.toHaveText(parcialesAntes ?? '');
  const inconsistencias = page.getByRole('region', { name: 'Inconsistencias por carrera' });
  await inconsistencias.getByRole('button', { name: 'Ver como tabla' }).click();
  await expect(inconsistencias.getByRole('table')).not.toContainText('Sin carrera');
  await sinFallas(page);

  // La pestaña de las etapas, con la unidad que ya estaba elegida.
  await page.getByRole('tab', { name: 'Etapas y aprobaciones' }).click();
  await expect(page).toHaveURL(/vista=etapas/);
  await expect(page).toHaveURL(/unidad=S02/);
  const arbol = page.getByRole('tree', { name: 'Recorrido del distributivo' });
  await expect(arbol.getByRole('treeitem')).toHaveCount(3);
  await expect(page.getByRole('region', { name: 'Avance del recorrido' })).toContainText(
    'Etapa 3 de 4',
  );
  await expect(
    page.getByRole('list', { name: 'Firmas de la versión 1' }).getByRole('listitem'),
  ).toHaveCount(2);
  await sinFallas(page);

  // El árbol con el teclado: la primera raíz, abrirla con la flecha y bajar a su carrera.
  await arbol.getByRole('treeitem').first().focus();
  await page.keyboard.press('ArrowRight');
  await page.keyboard.press('ArrowDown');
  await expect(page.locator(':focus')).toContainText('Redes');
  await page.keyboard.press('Enter');
  await page.keyboard.press('ArrowRight');
  await expect(
    page.getByText(
      'Enviado por Coordinación de Redes (demo) (Coordinador de carrera) el 02/12 10:00',
    ),
  ).toBeVisible();
  await page.keyboard.press('End');
  await page.keyboard.press('ArrowRight');
  await expect(page.getByText('F2 · Revisado por · En turno')).toBeVisible();
  await sinFallas(page);

  await page
    .getByRole('region', { name: 'Días en cada etapa' })
    .getByRole('button', { name: 'Ver como tabla' })
    .click();
  await expect(page.getByRole('table', { name: 'Días en cada etapa' })).toBeVisible();
  await sinFallas(page);
});

test('el inicio del Vicerrector es el tablero, con «Inicio» marcado en el menú', async ({
  page,
}) => {
  await entrar(page, VICERRECTOR);

  await expect(page.getByRole('heading', { level: 1, name: 'Tablero' })).toBeVisible();
  await expect(page.getByRole('link', { name: 'Inicio' })).toHaveAttribute('aria-current', 'page');
  await expect(page.getByRole('tab', { name: 'Tablero' })).toHaveAttribute('aria-selected', 'true');
  await expect(page.getByRole('region', { name: 'Parciales por estado' })).toBeVisible();
  await sinFallas(page);
});

test('el Coordinador no ve las pestañas y por /tablero ve el aviso de permiso', async ({
  page,
}) => {
  await entrar(page, COORDINADOR);

  await expect(page.getByRole('link', { name: 'Periodos' })).toBeVisible();
  await expect(page.getByRole('tab', { name: 'Tablero' })).toBeHidden();

  // Sin recargar: la sesión está en memoria (D-51).
  await page.evaluate(() => {
    window.history.pushState({}, '', '/tablero');
    window.dispatchEvent(new PopStateEvent('popstate'));
  });
  await expect(page.getByText('Acceso no autorizado')).toBeVisible();
  await expect(page.getByRole('tab', { name: 'Tablero' })).toBeHidden();
  await sinFallas(page);
});
