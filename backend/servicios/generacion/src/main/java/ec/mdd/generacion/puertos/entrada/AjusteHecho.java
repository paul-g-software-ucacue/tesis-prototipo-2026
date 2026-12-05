package ec.mdd.generacion.puertos.entrada;

import java.util.UUID;

/**
 * El ajuste que quedó y la versión en la que quedó (F11-H01, D-127).
 *
 * @param id el del ajuste
 * @param version el número de la versión
 * @param versionCreada si este ajuste la creó, el primero de la revisión
 */
public record AjusteHecho(UUID id, int version, boolean versionCreada) {}
