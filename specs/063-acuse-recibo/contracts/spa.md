# Contrato: las pantallas del acuse y del seguimiento

F21-H02 (#271). Los tipos salen de `contratos/reporting/openapi.yaml` con openapi-typescript.

## «Mi distributivo»: la sección «Acuse de recibo» (US1, US3)

- **Dónde:** bajo la cabecera de la versión (`DeLaPublicacion`) y antes del reporte. No aparece si el periodo no está publicado, si el docente no tiene carga o si la cuenta no tiene docente: la pantalla ya muestra su aviso.
- **La consulta:** `consultarMiAcuse`, con la clave `['mi-distributivo', periodo, 'acuse']`.
- **Pendiente:**
  - el texto «Todavía no acusaste recibo de la versión N.»;
  - si hay `anterior`: «Acusaste la versión M el aaaa-mm-dd hh:mm.»;
  - el botón «Acusar recibo», solo con `MI_DISTRIBUTIVO:ESCRITURA`.
- **El diálogo** (con título «Acusar recibo de la versión N»): «El acuse deja constancia de que conoces tu carga de esta versión. No es una aprobación y no se puede deshacer.» Botones «Acusar recibo» y «Cancelar»; el foco vuelve al botón al cancelar.
- **Registrado:** «Acusaste recibo de la versión N el aaaa-mm-dd hh:mm.», sin botón.
- **El resultado:** una región `role="status"` anuncia «Acuse registrado.»; con 409 `REPORTING_ACUSE_YA_REGISTRADO`, vuelve a pedir el estado y anuncia «Ya habías acusado recibo de esta versión.». Otros errores, con `AvisoDeError` dentro del diálogo, sin cerrarlo.
- **Las fechas** en la zona de la institución, como el resto de la SPA.

## «Acuses»: el seguimiento (US2, US3)

- **La ruta:** `/acuses`, con `RutaConPermiso funcionalidad="ACUSES" tipo="LECTURA"`. El menú muestra «Acuses» después de «Reportes».
- **El periodo:** `listarPublicacionesDeAcuses`; propone el más reciente (`Eleccion`, como «Reportes»). Sin publicaciones: «Todavía no hay un distributivo publicado.»
- **La cabecera:** `DeLaPublicacion`, reutilizada.
- **El resumen:** «N de T docentes acusaron recibo; faltan P.»
- **El filtro:** un grupo de botones «Todos», «Pendientes» y «Acusados» (por defecto, «Todos»). Cambia la lista, no el resumen.
- **La tabla** (con encabezados de tabla y su título): Identificación, Docente, Estado y Fecha. Estado: «Acusó» o «Pendiente»; para un pendiente con `anterior`, «Pendiente · acusó la versión M» y su fecha.
- **Errores:** `AvisoDeError`, como «Reportes».

## Accesibilidad

WCAG 2.1 AA: axe-core sin fallas en la sección pendiente, la registrada, el diálogo abierto, el seguimiento con datos y sin publicaciones; todo se usa con el teclado.

## Las pruebas

- `MiDistributivo.test.tsx` (ampliada): pendiente, con anterior, registrado, el diálogo (confirmar y cancelar), el 409 ya registrado, sin `ESCRITURA` sin botón, y sin carga sin sección.
- `Acuses.test.tsx` (nueva): el resumen, el filtro que no cambia el resumen, la versión anterior, el cambio de periodo, sin publicaciones y el error.
- `Marco.test.tsx`: «Acuses» solo con `ACUSES:LECTURA`.
- Playwright: `mi-distributivo.spec.ts` (el acuse con el teclado y axe-core) y `acuses.spec.ts` (el seguimiento, el filtro, el Rector sin la opción y axe-core).
