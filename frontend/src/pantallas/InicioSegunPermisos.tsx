// La pantalla de inicio según quién entra (D-133, a pedido del autor el 2026-12-05): quien lee el
// distributivo de toda la institución (el permiso del tablero, D-130) abre el tablero; los demás,
// el saludo con sus roles y sus funciones (FR-005). Mientras llega la sesión, o si falla, el inicio
// de siempre, que dice la falla; la sesión suele estar ya en la caché, porque el marco la pide.
import { ESTADO_DEL_PERIODO } from '../sesion/funcionalidades';
import { tieneAlguno } from '../sesion/permisos';
import { useSesionActual } from '../sesion/useSesionActual';
import { Inicio } from './Inicio';
import { TableroDiferido } from './tablero/TableroDiferido';

export function InicioSegunPermisos() {
  const sesion = useSesionActual();
  if (sesion.data && tieneAlguno(sesion.data.permisos, ESTADO_DEL_PERIODO)) {
    return <TableroDiferido />;
  }
  return <Inicio />;
}
