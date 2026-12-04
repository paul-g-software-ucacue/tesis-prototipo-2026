package ec.mdd.validacionocs.adaptadores.salida;

import ec.mdd.validacionocs.puertos.salida.AvisoDeParcialEnviado;
import org.springframework.context.ApplicationEventPublisher;

/**
 * Publica cada envío de un parcial con el {@link ApplicationEventPublisher} del contexto (F09-H01,
 * D-126). El registro de Spring Modulith lo guarda en la transacción en curso (ADR-018): si el
 * envío no confirma, no sale.
 */
public final class AvisoDeParcialEnviadoSpring implements AvisoDeParcialEnviado {

    private final ApplicationEventPublisher eventos;

    /** Recibe el publicador de Spring. */
    public AvisoDeParcialEnviadoSpring(ApplicationEventPublisher eventos) {
        this.eventos = eventos;
    }

    @Override
    public void avisar(ParcialEnviado aviso) {
        eventos.publishEvent(aviso);
    }
}
