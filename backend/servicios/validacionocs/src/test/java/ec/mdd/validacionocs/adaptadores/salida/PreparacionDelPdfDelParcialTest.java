package ec.mdd.validacionocs.adaptadores.salida;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import ec.mdd.firma.puertos.entrada.PrepararPdfDelParcial;
import ec.mdd.firma.puertos.entrada.SolicitudDePdfDelParcial;
import ec.mdd.validacionocs.puertos.salida.AvisoDeParcialEnviado;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Aprobación le pide a Firma el PDF de cada parcial enviado (F09-H01, D-126). */
class PreparacionDelPdfDelParcialTest {

    private static final Instant MOMENTO = Instant.parse("2026-12-04T15:32:10Z");

    private final PrepararPdfDelParcial firma = mock(PrepararPdfDelParcial.class);
    private final PreparacionDelPdfDelParcial oyente = new PreparacionDelPdfDelParcial(firma);

    @Test
    void dadoUnParcialEnviado_cuandoLlegaElAviso_entoncesLePideElPdfAFirma() {
        UUID envio = UUID.randomUUID();

        oyente.alEnviarElParcial(
                new AvisoDeParcialEnviado.ParcialEnviado(
                        envio, "2026-I", "TDS", 2, "e".repeat(64), "coordinacion.demo", MOMENTO));

        verify(firma)
                .preparar(
                        new SolicitudDePdfDelParcial(
                                envio,
                                "2026-I",
                                "TDS",
                                2,
                                "e".repeat(64),
                                "coordinacion.demo",
                                MOMENTO));
    }
}
