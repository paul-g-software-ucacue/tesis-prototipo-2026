# Data Model: Consultar mi distributivo publicado

F21-H01 (#270). No hay entidades nuevas ni tablas nuevas: «Mi distributivo» es el reporte individual de F20-H01 para el docente de la cuenta. Lo nuevo y lo que cambia, por servicio. Los nombres salen del glosario (principio III).

## Reporting · dominio (`ec.mdd.reporting.dominio`)

### `CuentaSinDocente` (nuevo, error de dominio)

- **Qué es:** la cuenta no está asociada a una identificación de docente (FR-008).
- **Lleva:** el usuario, solo para el log. El mensaje público es el del catálogo (`REPORTING_CUENTA_SIN_DOCENTE`, research §4).

Los demás tipos ya existen: `ReporteIndividual`, `Publicacion`, `Formato`, `SinPublicacion`, `DocenteSinDistributivo`, `ContenidoInconsistente` y `DescargaDeReporte`.

## Reporting · puertos

| Puerto | Tipo | Contrato |
|---|---|---|
| `ConsultarMiDistributivo` | entrada (nuevo) | `List<Publicacion> publicaciones()`; `ReporteIndividual miDistributivo(String periodo, String usuario)`; `ArchivoDelReporte descargar(String periodo, Formato formato, String usuario)`. Lanza `CuentaSinDocente`, `SinPublicacion`, `DocenteSinDistributivo` o `ContenidoInconsistente`. El usuario es el de la sesión |
| `IdentificacionDeCuentas` | salida (nuevo) | `Optional<String> de(String usuario)`: la identificación de la persona de la cuenta; vacío si no tiene. Lanza el error de proceso si Usuarios no responde |
| `ConsultarReportes` y `DescargarReporte` | entrada (existentes) | Sin cambios; los usa `ConsultarMiDistributivoServicio` |

## Reporting · aplicación

**`ConsultarMiDistributivoServicio` (nuevo):**
- **Recibe:** `ConsultarReportes`, `DescargarReporte` e `IdentificacionDeCuentas`.
- **Qué hace:** `identificacion = cuentas.de(usuario).orElseThrow(CuentaSinDocente)`, y después delega con `quien = usuario`.
- **No guarda nada:** la bitácora de las descargas la escribe `DescargarReporte`, como en F20-H01.

## Reporting · adaptadores

- **`IdentificacionDesdeUsuarios`** (salida, nuevo):
  - qué llama: `GET {mdd.procesos.identidad}/interno/usuarios/{usuario}/identificacion`, con `ConsultasEntreProcesos`;
  - el 404 es vacío, y una identificación en blanco también;
  - una respuesta sin el campo es `ProcesoConError` (502).
- **`MiDistributivoControlador`** (entrada, nuevo): implementa la interfaz generada `MiDistributivoApi`, con `@PreAuthorize("hasAuthority('PERMISO_MI_DISTRIBUTIVO:LECTURA')")`. El usuario sale de `ReportesControlador.quien()`. Las descargas usan las mismas cabeceras de `DescargasControlador` (`Content-Disposition` con el nombre del reporte y `no-store`).
- **`ErroresReporting`:** suma `REPORTING_CUENTA_SIN_DOCENTE`.

## Aprobación (`ec.mdd.validacionocs.dominio`)

**`MensajesDeTransicion`:**
- **La publicación:** el destino con rol `DOCENTE` lleva el enlace `/mi-distributivo`. `COORDINADOR_CARRERA` sigue en `/oferta` y los demás en `/`.
- **`enlaceDeLaReforma`:** `DOCENTE` va a `/mi-distributivo` y `OPERADOR_DATOS` sigue en `/`.

## Usuarios (`usuarios-demo.yaml`)

| Cuenta | Cambio |
|---|---|
| `docente.demo` | Suma `identificacion: '0109990341'` (ficticia, de `06_docentes.csv`) |
| `docente.coordinador.demo` | Sin cambio: sin identificación, para el caso de la cuenta sin docente |

## La SPA

| Archivo | Qué |
|---|---|
| `pantallas/mi-distributivo/MiDistributivo.tsx` y `consultas.ts` | La pantalla y sus consultas (`['mi-distributivo', 'publicaciones']` y `['mi-distributivo', periodo]`) |
| `pantallas/reportes/Reportes.tsx` | Exporta `Reporte`, `Descargas`, `DeLaPublicacion` y `AVISO_DEL_CSV` para reutilizarlos; `Descargas` recibe de dónde descargar |
| `navegacion/Marco.tsx` | La entrada «Mi distributivo» |
| El router | La ruta `/mi-distributivo` |

## Las transiciones

No hay estados nuevos. «Mi distributivo» lee la versión publicada vigente, que cambia solo cuando se publica una reforma (D-113).
