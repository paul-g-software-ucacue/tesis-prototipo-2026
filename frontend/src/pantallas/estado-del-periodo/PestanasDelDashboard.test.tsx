// Las pestañas del Dashboard (D-131, D-132): la activa según la ruta y el periodo que se conserva
// al pasar de una a otra.
import { render, screen } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { describe, expect, it } from 'vitest';
import { PestanasDelDashboard } from './PestanasDelDashboard';

function montar(ruta: string, periodo: string | undefined) {
  const enrutador = createMemoryRouter(
    [{ path: '*', element: <PestanasDelDashboard periodo={periodo} /> }],
    { initialEntries: [ruta] },
  );
  render(<RouterProvider router={enrutador} />);
}

describe('Pestañas del Dashboard', () => {
  it.each([
    ['/estado-del-periodo', 'Estado del periodo'],
    ['/tablero', 'Tablero'],
  ])('en %s la activa es «%s»', (ruta, activa) => {
    montar(ruta, '2026-2');

    expect(screen.getByRole('tab', { name: activa })).toHaveAttribute('aria-selected', 'true');
    expect(screen.getAllByRole('tab', { selected: false })).toHaveLength(1);
  });

  it('cada pestaña lleva el periodo elegido', () => {
    montar('/tablero', '2026-1');

    expect(screen.getByRole('tab', { name: 'Estado del periodo' })).toHaveAttribute(
      'href',
      '/estado-del-periodo?periodo=2026-1',
    );
    expect(screen.getByRole('tab', { name: 'Tablero' })).toHaveAttribute(
      'href',
      '/tablero?periodo=2026-1',
    );
  });

  it('sin periodo, los enlaces van sin parámetro', () => {
    montar('/estado-del-periodo', undefined);

    expect(screen.getByRole('tab', { name: 'Tablero' })).toHaveAttribute('href', '/tablero');
  });
});
