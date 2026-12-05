# Contrato: Validación OCS para el ajuste del Vicerrector

## Puerto requerido de Generación: `EtapaDelConsolidado.revisionParaAjustar`

```java
/**
 * Si quien tiene esos roles puede ajustar el consolidado ahora (F11-H01, D-127): el distributivo
 * en EN_REVISION_VRA y el rol de esa etapa entre sus roles. Dentro de una transacción, con el
 * mismo bloqueo compartido que admiteCambios.
 *
 * @return Permitida con el inicio de la revisión en curso, FueraDeLaRevision con la etapa, o
 *     RolDeOtraEtapa
 */
RevisionParaAjustar revisionParaAjustar(
        String periodo, Instant distributivoCreadoEn, Set<String> roles);
```

- `RevisionParaAjustar` es un tipo sellado de `puertos.requeridos` de Generación. Validación OCS lo devuelve sin importar el dominio de Generación, como hoy con `admiteCambios`.
- **Sin proceso, o con el de otro distributivo:** `FueraDeLaRevision("BORRADOR_CARRERA")`.
- **El inicio:** el `momento` de la última transición cuyo `destino` es EN_REVISION_VRA. Puede venir de:
  - el envío a revisión;
  - el `PASO_DE_ETAPA` desde la consolidación;
  - la vuelta de un rechazo en firma (D-105), que es otra revisión.

## HTTP: `aprobarContenido` · `POST /api/validacionocs/periodos/{periodo}/aprobacion` (cambia)

- **Nueva condición**, después del rol y la etapa y antes de congelar: 0 duras y 0 blandas sin justificar en la versión vigente (MD-07).
- **409** `VALIDACIONOCS_INCONSISTENCIAS_ABIERTAS`, el código del envío a revisión, con su detalle `inconsistencias` (cuántas duras y cuántas blandas quedan). El catálogo amplía su «Cuándo» con aprobar el contenido.
- Con el rechazo, la versión no se congela y no hay transición ni entrada en la bitácora.
- La descripción del 409 en el contrato suma el código.

## HTTP: `consultarFlujo` (cambia)

- `acciones` suma `AJUSTAR` (enum `AccionDelFlujo`) en tres condiciones:
  - el distributivo está en EN_REVISION_VRA;
  - quien consulta tiene el rol de esa etapa;
  - el periodo está abierto.
- Va junto a `APROBAR_CONTENIDO` (y a la devolución de F11-H02 cuando exista).
- Sin cambios para los demás roles y etapas.

## Lo que no cambia

- Las transiciones: un ajuste no registra ninguna. La aprobación registra, como hoy, el `PASO_DE_ETAPA` con la versión y el hash que devuelve la congelación, la versión del último ajuste.
- La configuración del flujo: la etapa y su rol salen de la copia del proceso.
