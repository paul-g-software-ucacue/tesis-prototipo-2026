package ec.mdd.docentes.dominio;

/** Tipo de un proyecto aprobado (glosario «Proyecto aprobado», POL 5.3, carga 9). */
public enum TipoDeProyecto {
    INVESTIGACION("G07"),
    VINCULACION("G06"),
    PRACTICAS_PREPROFESIONALES("G06"),
    SERVICIO_COMUNITARIO("G06");

    private final String gestion;

    TipoDeProyecto(String gestion) {
        this.gestion = gestion;
    }

    /**
     * La gestión autorizada de POL 6 a cuya unidad pertenece el proyecto (F08-H01, D-124): la de
     * investigación (G07) para los de investigación; la de vinculación (G06) para los demás.
     */
    public String gestion() {
        return gestion;
    }
}
