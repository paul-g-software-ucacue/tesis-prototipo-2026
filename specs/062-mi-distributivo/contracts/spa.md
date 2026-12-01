# Contrato: la pantalla «Mi distributivo»

F21-H01 (#270). Es una pantalla nueva en `frontend/src/pantallas/mi-distributivo/` (research §7). Los tipos salen del cliente regenerado del contrato de Reporting.

## La ruta y el menú

- **La ruta:** `/mi-distributivo`, con el título «Mi distributivo» (`useTitulo`).
- **El menú:** una entrada en `Marco.tsx`, al principio de la lista de lo que puede ver el usuario, con `{ funcionalidad: 'MI_DISTRIBUTIVO', tipo: 'LECTURA' }`. La ve el rol Docente; no la ven el Rector, la Secretaría ni el Administrador.
- **Sin el permiso:** entrar por la dirección muestra la página común de «sin acceso».
- **La sesión vencida:** `RutaProtegida` lleva a iniciar sesión y vuelve a `/mi-distributivo`.

## Los estados

| Estado | Qué se ve |
|---|---|
| Cargando | «Cargando…», con `aria-live="polite"` |
| Sin publicaciones | «Todavía no hay un distributivo publicado.», en un `Alert` `info` con `role="status"` |
| Con publicaciones | «Periodo» (la lista de `listarMisPublicaciones`, propuesta en la más reciente), el estado de la versión y el contenido |
| Sin carga en el periodo (404) | «No tienes carga en el distributivo publicado de {periodo}.», en un `Alert` `info` |
| Cuenta sin docente (409) | El `titulo` y la `descripcion` del catálogo, en un `Alert` `warning` con `role="alert"` |
| Error | El `titulo` y la `descripcion` del catálogo, y el `idIncidente` si viene |

## El contenido

- **El estado de la versión:** `DeLaPublicacion`, de «Reportes»: «Versión N, publicada el aaaa-mm-dd por {usuario}.» y, si hay reforma, «Hay una reforma en curso: el reporte sale de esta versión publicada.».
- **El reporte:** `Reporte`, de «Reportes», con los datos del docente, sus asignaturas, sus actividades y sus horas por componente con su total. Tiene las mismas tablas, con `caption` y `th` con `scope`.
- **Las descargas:** `Descargas`, de «Reportes», con el PDF y el CSV de las operaciones `descargarMiDistributivo…` y el `AVISO_DEL_CSV`.
- **El acuse:** nada en esta historia (FR-014a).

## Accesibilidad (FR-017, SC-007)

- Un `h1`, y cada parte en su `section` con su `h2`.
- Los mensajes de estado van en regiones `aria-live`; los errores, en `role="alert"`.

## Las pruebas

**Vitest:**
- `MiDistributivo.test.tsx`:
  - cada estado;
  - el contenido con una asignatura y una actividad;
  - la reforma;
  - las dos descargas y el aviso;
  - el cambio de periodo;
  - que nunca pida una ruta con una identificación.
- `Marco.test.tsx`: el menú para `DOCENTE` y no para los demás.
- `Reportes.test.tsx`: sigue igual.

**Playwright (`frontend/e2e/mi-distributivo.spec.ts`):**
- el docente ve su distributivo y descarga el CSV;
- desde la campana, la notificación de la publicación lleva a «Mi distributivo»;
- el Rector no ve la opción;
- axe-core sin fallas en «con datos», «sin publicaciones» y «sin carga».
