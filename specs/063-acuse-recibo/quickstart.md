# Quickstart: Registrar el acuse de recibo

F21-H02 (#271). Cómo comprobar la historia de punta a punta en el perfil local. Los detalles están en [contracts/reporting.md](contracts/reporting.md), [contracts/roles.md](contracts/roles.md), [contracts/spa.md](contracts/spa.md) y [contracts/demostracion.md](contracts/demostracion.md).

## Requisitos

- **El perfil:** construido desde la rama, con `docker compose build identidad salida frontend` y `docker compose up -d --wait`. `identidad` migra Roles (V10) y `salida` migra Reporting (V4) al arrancar.
- **El distributivo:** 2026-I publicado, con `deploy/probar_documento_firmable.sh` y `MDD_CONSERVAR=PUBLICADO`. Esa corrida ya registra el acuse de `docente.demo` (R13); para recorrerlo a mano desde cero, usar otra cuenta de docente con identificación, o la versión 2 tras una reforma.

## 1. El docente acusa recibo (US1)

1. Entrar como `docente.demo` y abrir «Mi distributivo». **Pasa si** la sección «Acuse de recibo» dice si está pendiente o registrado, con la versión.
2. Con el acuse pendiente, pulsar «Acusar recibo». **Pasa si** el diálogo dice que no es una aprobación y que no se puede deshacer; «Cancelar» no registra nada.
3. Confirmar. **Pasa si** se anuncia «Acuse registrado.», aparece la fecha y desaparece el botón.
4. Por la API, repetir el `POST`. **Pasa si** responde 409 `REPORTING_ACUSE_YA_REGISTRADO` con la misma fecha.
5. Como `vicerrectorado.demo`, abrir «Bitácora». **Pasa si** hay una entrada `ACUSE_REGISTRADO` de `docente.demo`.

## 2. El seguimiento (US2)

1. Como `vicerrectorado.demo` y como `datos.demo`, abrir «Acuses». **Pasa si** propone 2026-I, el resumen suma el total y `docente.demo` aparece como acusado.
2. Elegir «Pendientes» y «Acusados». **Pasa si** la lista cambia y el resumen no.
3. Como `rectorado.demo` y como `docente.demo`. **Pasa si** el menú no tiene «Acuses» y la API responde 403.

## 3. La reforma (US3)

Con la versión 2 publicada (el script completo, sin `MDD_CONSERVAR`, lo recorre en R6): **pasa si** «Mi distributivo» dice que el acuse de la versión 2 está pendiente y que acusó la 1, el seguimiento lo muestra pendiente con la versión 1, y el acuse de la 2 se registra sin tocar el de la 1.

## 4. Accesibilidad

La sección, el diálogo y «Acuses» pasan axe-core (SC-008), y se usan solo con el teclado. El recorrido con lector de pantalla queda para el autor.

## 5. Las pruebas automáticas

```bash
cd backend
./gradlew :servicios:reporting:check :servicios:roles:check \
          :servicios:reporting:integrationTest :servicios:roles:integrationTest :apps:salida:integrationTest
cd ../frontend && npx vitest run src/pantallas/mi-distributivo src/pantallas/acuses src/navegacion \
          && npx playwright test e2e/mi-distributivo.spec.ts e2e/acuses.spec.ts
deploy/probar_documento_firmable.sh
```

**Pasa si** todo está en verde y el script pasa R1, R5, R6 y R13.

**SC-007:** se mide en la evidencia con `curl -w '%{time_total}'` por el API Gateway (menos de 2 s).
