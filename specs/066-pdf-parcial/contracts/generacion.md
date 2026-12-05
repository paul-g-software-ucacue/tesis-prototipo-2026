# Contrato: Generación (en el proceso, sin HTTP nuevo)

## API publicada nueva: `ContenidoDeParcial`

```java
/**
 * El contenido del parcial de una carrera en la versión vigente, para su PDF (F09-H01, D-126).
 * Solo lee y puede llamar a Datos (D-83): no se usa dentro de una transacción.
 * @throws DistributivoNoEncontrado sin distributivo
 */
ParcialParaElPdf contenido(String periodo, String carrera);
```

`ParcialParaElPdf`:
- `periodo`, `carrera`, `nombreCarrera` (el código si Datos no lo tiene) y `version`;
- `hash`: el de `ContenidoDelParcial.de` para esa carrera y versión, el mismo que `marcarParcialEnviado` devuelve;
- `paralelos`: las asignaturas-paralelo ofertadas de la carrera;
- `horas`: las de la carrera por componente;
- `docentes`, por apellidos y nombres:
  - `identificacion` y `nombre`;
  - `asignaturas`: código, nombre, paralelo, horas y, si la propuesta la tiene, la justificación (`tipo` y `texto`);
  - `actividades`: nombre, componente, proyecto (código, opcional) y horas;
  - `horas`: las de este parcial por componente.

Sin datos de contacto ni de contrato (principio IX). Un parcial sin asignaciones devuelve `docentes` vacío y las horas en cero.

Los tipos son de `puertos.entrada`: Firma no importa el dominio de Generación (principio V).
