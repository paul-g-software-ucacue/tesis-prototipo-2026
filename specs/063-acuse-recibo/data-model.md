# Data Model: Registrar el acuse de recibo

F21-H02 (#271). Lo nuevo y lo que cambia, por servicio. Los nombres salen del glosario (principio III): `Acuse` y `AcuseRegistrado` ya están; «Seguimiento de los acuses» y la funcionalidad «Acuses» (su permiso, «Acuses: lectura») entran con esta historia.

## Reporting · dominio (`ec.mdd.reporting.dominio`)

### `Acuse` (nuevo)

| Campo | Tipo | Regla |
|---|---|---|
| `id` | UUID | Nuevo en cada registro |
| `periodo` | texto | El de la publicación vigente; patrón `^[A-Za-z0-9._-]{1,20}$` |
| `version` | entero | La publicada vigente al registrar; ≥ 1 |
| `hashVersion` | texto | El hash de esa publicación; `^[0-9a-f]{64}$` |
| `identificacion` | texto | La de la cuenta (D-122); no vacía |
| `usuario` | texto | La cuenta que lo registró; no vacía |
| `registradoEn` | instante | Del reloj del servidor |

- **Se crea** con `Acuse.de(publicacion, identificacion, usuario, momento)`. No tiene métodos que lo cambien.
- **Unicidad:** uno por `(periodo, version, identificacion)`.

### `AcuseYaRegistrado` (nuevo, error de dominio)

Lleva el acuse existente (su versión y su fecha), para la respuesta 409 `REPORTING_ACUSE_YA_REGISTRADO`.

### `EstadoDelAcuse` (nuevo)

Para «Mi distributivo»: la `Publicacion` vigente, el `Acuse` de esa versión (opcional) y el último `Acuse` de una versión anterior del mismo periodo (opcional, solo si no hay el de la vigente).

### `SeguimientoDeAcuses` (nuevo, calculado)

- **De qué sale:** `SeguimientoDeAcuses.de(publicacion, docentesDeLaVersion, acusesDelPeriodo)`.
- **Lleva:** la publicación; el resumen `acusados`, `pendientes` y `total` (`acusados + pendientes = total`); y una fila por docente de la versión, ordenada por nombre y, a igual nombre, por identificación: `identificacion`, `nombre`, el acuse de la versión (opcional) y el último anterior (opcional).
- **Reglas:** cada docente una vez; un acuse de alguien que no está en la versión no cuenta; un acuse de otra versión solo sirve como «anterior» si su versión es menor.

Los demás tipos ya existen: `Publicacion`, `DocentesDeLaVersion`, `SinPublicacion`, `DocenteSinDistributivo`, `CuentaSinDocente` y `ContenidoInconsistente`.

## Reporting · puertos

| Puerto | Tipo | Contrato |
|---|---|---|
| `RegistrarAcuse` | entrada (nuevo) | `Acuse registrar(String periodo, String usuario)`. Lanza `CuentaSinDocente`, `SinPublicacion`, `DocenteSinDistributivo`, `AcuseYaRegistrado` o los errores de proceso |
| `ConsultarAcuses` | entrada (nuevo) | `EstadoDelAcuse mio(String periodo, String usuario)`; `List<Publicacion> publicaciones()`; `SeguimientoDeAcuses seguimiento(String periodo)` |
| `Acuses` | salida (nuevo) | `Optional<Acuse> guardarSiNoExiste(Acuse)` (vacío si se guardó; el existente si ya había uno); `List<Acuse> delPeriodo(String periodo)`; `List<Acuse> delDocente(String periodo, String identificacion)` |
| `RegistroEnBitacora` | salida (existente) | Suma `registrar(Acuse)` |
| `IdentificacionDeCuentas`, `PublicacionesDelDistributivo`, `ContenidoDeLaVersion` y `Transaccion` | salida (existentes) | Sin cambios |

## Reporting · persistencia (`V4__acuse.sql`)

```text
reporting.acuse
  id              uuid         primary key
  periodo         varchar(20)  not null, check ^[A-Za-z0-9._-]{1,20}$
  version         integer      not null, check >= 1
  hash_version    char(64)     not null, check ^[0-9a-f]{64}$
  identificacion  varchar(20)  not null, check length > 0
  usuario         varchar(64)  not null, check length > 0
  registrado_en   timestamptz  not null
  unique (periodo, version, identificacion)
  índice (periodo, identificacion, version desc)
  disparador: rechaza update y delete
```

## Reporting · adaptadores

- **`AcusesJdbc`** (salida, nuevo): `insert … on conflict (periodo, version, identificacion) do nothing`; si no insertó, lee el existente.
- **`AcusesControlador`** (entrada, nuevo): implementa `AcusesApi` (el seguimiento) con `ACUSES:LECTURA`.
- **`MiDistributivoControlador`** (entrada, existente): suma `consultarMiAcuse` (`MI_DISTRIBUTIVO:LECTURA`) y `registrarMiAcuse` (`MI_DISTRIBUTIVO:ESCRITURA`).
- **`RegistroEnBitacoraEventos`:** la entrada `ACUSE_REGISTRADO` (research §3).
- **`ErroresReporting`:** `REPORTING_ACUSE_YA_REGISTRADO`, con los detalles `version` y `registradoEn`.

## Roles (`V10__acuses_lectura.sql`)

| Qué | Valor |
|---|---|
| `funcionalidad` | `('ACUSES', 'Acuses', 17)`: el permiso se lee «Acuses: lectura» |
| `funcionalidad_tipo` | `('ACUSES', 'LECTURA')` |
| `rol_permiso` | `ACUSES:LECTURA:TODO` para `VICERRECTOR`, `OPERADOR_DATOS` y `ADMINISTRADOR` |

## La SPA

| Archivo | Qué |
|---|---|
| `pantallas/mi-distributivo/` | La sección «Acuse de recibo», su diálogo y sus consultas (`['mi-distributivo', periodo, 'acuse']`) |
| `pantallas/acuses/Acuses.tsx`, `consultas.ts` | La pantalla del seguimiento (`['acuses', 'publicaciones']` y `['acuses', periodo]`) |
| `sesion/funcionalidades.ts` | `ACUSES`, «Acuses» |
| `navegacion/Marco.tsx` y `rutas.tsx` | «Acuses» (`/acuses`) con `ACUSES:LECTURA` |

## Las transiciones

El acuse no tiene estados: existe o no. El distributivo, su versión y su proceso no cambian (FR-021). Cuando se publica una reforma, los acuses de la versión anterior quedan como estaban, y el de la nueva está pendiente.
