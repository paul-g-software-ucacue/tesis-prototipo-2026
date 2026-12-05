import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { useState } from 'react';
import { describe, expect, it } from 'vitest';
import { CampoDeMotivo } from './CampoDeMotivo';
import { anuncioDelAjuste, errorDelMotivo } from './ajustes';

function ConEstado({ error = null }: { error?: string | null }) {
  const [valor, setValor] = useState('');
  return <CampoDeMotivo valor={valor} error={error} aviso={null} alCambiar={setValor} />;
}

describe('El motivo del ajuste (F11-H01)', () => {
  it('tiene su etiqueta y su ayuda enlazada', () => {
    render(<ConEstado />);

    const campo = screen.getByRole('textbox', { name: /Motivo del ajuste/ });
    expect(campo).toHaveAccessibleDescription(
      'De 10 a 500 caracteres. Queda en el consolidado y en la bitácora.',
    );
    expect(campo).not.toHaveAttribute('aria-invalid', 'true');
  });

  it('marca el error y lo dice en la ayuda', async () => {
    render(<ConEstado error="Escribe el motivo del ajuste, de 10 a 500 caracteres." />);
    await userEvent.type(screen.getByRole('textbox', { name: /Motivo del ajuste/ }), 'corto');

    const campo = screen.getByRole('textbox', { name: /Motivo del ajuste/ });
    expect(campo).toHaveAttribute('aria-invalid', 'true');
    expect(campo).toHaveAccessibleDescription(/^Escribe el motivo del ajuste/);
  });

  it('valida como el servidor: sin los espacios de los extremos, de 10 a 500', () => {
    expect(errorDelMotivo('   corto    ')).not.toBeNull();
    expect(errorDelMotivo('          ')).not.toBeNull();
    expect(errorDelMotivo(' 0123456789 ')).toBeNull();
    expect(errorDelMotivo('a'.repeat(500))).toBeNull();
    expect(errorDelMotivo('a'.repeat(501))).not.toBeNull();
  });

  it('anuncia en qué versión quedó', () => {
    expect(
      anuncioDelAjuste({
        id: '0f8b5a8e-3c43-4f39-9a3d-6c1f8b7a2e10',
        version: 2,
        versionCreada: true,
      }),
    ).toBe('Ajuste guardado en la versión 2.');
  });
});
