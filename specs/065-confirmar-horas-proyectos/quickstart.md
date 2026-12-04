# Quickstart: comprobar la confirmación de las horas de los proyectos

**Requisitos:**
- el perfil consolidado levantado, con las cargas 01 a 09 de prueba confirmadas;
- 2026-I con su política;
- `gestion.demo` con la unidad `G-INV` (F08-H01).

## 1. La etapa de unidades (US4)

- Crear el distributivo de 2026-I y enviar los parciales de todas las carreras. El distributivo queda en `BORRADOR_UNIDADES`, no en `EN_CONSOLIDACION`, y `gestion.demo` recibe la notificación.
- Antes de eso, con el distributivo en `BORRADOR_CARRERA`, confirmar con `gestion.demo` responde 409 `GENERACION_FUERA_DE_LA_ETAPA_DE_UNIDADES`. «Proyectos» no ofrece la acción.

## 2. Confirmar (US1)

- En «Proyectos», `INV-2026-02`, confirmar 10 h de investigación para su investigador (aprobadas: 10).
- `consultarPlanificacionDeUnidad` trae la confirmación.
- La carga horaria del docente suma 10 h de investigación.
- La bitácora tiene `ACTIVIDAD_GUARDADA` con `unidad` `G-INV`.
- Confirmar otra vez lo mismo no deja otra entrada.

## 3. El tope (US2)

- Confirmar 12 h para ese investigador: 409 `GENERACION_HORAS_DEL_PROYECTO_EXCEDIDAS`, con aprobadas 10 y asignadas 0.
- Con 4 h asignadas antes por una carrera contra el mismo proyecto, confirmar 8 h: 409, con aprobadas 10 y asignadas 4. Confirmar 6 h: 200.
- Pedir un proyecto de `G-VIN` desde `G-INV`: 409 `GENERACION_PROYECTO_NO_VALIDO`.

## 4. Las reglas (US3)

- Para un docente de tiempo completo con su dedicación llena, confirmar horas responde 409 `GENERACION_HORAS_EXCEDIDAS`, como en una carrera.

## 5. Cerrar la etapa (US4)

- `gestion.demo` avanza a `EN_CONSOLIDACION`. Confirmar, corregir y quitar responden 409. Las confirmaciones siguen en los totales y en el consolidado.

## 6. Punta a punta

- `deploy/probar_horas_unidad.sh` repite estos pasos y deja la base como estaba.
- Los siete scripts que envían todos los parciales pasan con el paso nuevo de `gestion.demo` (research §4).
