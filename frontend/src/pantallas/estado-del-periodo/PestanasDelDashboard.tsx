// Las pestañas del Dashboard (D-131, D-132): «Estado del periodo» y «Tablero» son dos rutas con el
// mismo permiso; cada pestaña es un enlace que conserva el periodo elegido. El menú no cambia. En el
// inicio, que para estos roles es el tablero (D-133), la activa es «Tablero».
import Tab from '@mui/material/Tab';
import Tabs from '@mui/material/Tabs';
import { Link as RouterLink, useLocation } from 'react-router';

const PESTANAS = [
  { ruta: '/estado-del-periodo', texto: 'Estado del periodo' },
  { ruta: '/tablero', texto: 'Tablero' },
] as const;

/** @param periodo el periodo que muestra la pantalla, para abrir la otra en el mismo */
export function PestanasDelDashboard({ periodo }: { periodo: string | undefined }) {
  const { pathname } = useLocation();
  const consulta = periodo ? `?periodo=${encodeURIComponent(periodo)}` : '';
  const activa =
    pathname === '/'
      ? '/tablero'
      : (PESTANAS.find((una) => pathname.startsWith(una.ruta))?.ruta ?? false);
  return (
    <Tabs value={activa} aria-label="Vistas del Dashboard" sx={{ mb: 2 }}>
      {PESTANAS.map((una) => (
        <Tab
          key={una.ruta}
          value={una.ruta}
          label={una.texto}
          component={RouterLink}
          to={`${una.ruta}${consulta}`}
        />
      ))}
    </Tabs>
  );
}
