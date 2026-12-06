// Los tonos del tablero, con la paleta de macOS (D-133): texto y fondo con el contraste de WCAG 2.1
// AA para las etiquetas, y el trazo de las barras, los anillos y las marcas, con 3:1 o más sobre el
// blanco salvo el gris de lo pendiente, que va siempre junto a un texto (FR-009).
export type Tono = 'bien' | 'aviso' | 'mal' | 'curso' | 'neutro';

export const TONOS: Record<Tono, { texto: string; fondo: string; trazo: string }> = {
  bien: { texto: '#1C6B3A', fondo: '#E6F5EC', trazo: '#1E9E5A' },
  aviso: { texto: '#8A4B00', fondo: '#FFF2DE', trazo: '#C77700' },
  mal: { texto: '#B3261E', fondo: '#FDE9E7', trazo: '#E0453A' },
  curso: { texto: '#0B5394', fondo: '#E8F1FD', trazo: '#0A84FF' },
  neutro: { texto: '#48484A', fondo: '#F2F2F7', trazo: '#AEAEB2' },
};

/** Los colores de las series de los gráficos. */
export const SERIES = {
  azul: '#0A84FF',
  verde: '#1E9E5A',
  ambar: '#C77700',
  coral: '#E0453A',
  lila: '#8E5CF0',
  gris: '#8E8E93',
} as const;

/** La letra del sistema, como en macOS, con las de Windows y Linux detrás. */
export const LETRA =
  '-apple-system, BlinkMacSystemFont, "SF Pro Text", "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif';

/** El gris de los títulos de las tarjetas y del texto secundario (5:1 sobre el blanco). */
export const GRIS = '#6E6E73';

/** La sombra suave de las tarjetas. */
export const SOMBRA = '0 1px 2px rgba(0, 0, 0, 0.04), 0 4px 16px rgba(0, 0, 0, 0.06)';
