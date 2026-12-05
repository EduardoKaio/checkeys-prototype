package br.ufrn.sepa.checkeys.service;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Regras que não precisam de banco. */
class RegrasSimplesTest {

    private static final Instant FIM = Instant.parse("2026-12-05T15:00:00Z");

    @Test
    void semAtrasoAteOFimDaReserva() {
        assertEquals(0, MovimentacaoService.minutosDeAtraso(FIM, FIM));
        assertEquals(0, MovimentacaoService.minutosDeAtraso(FIM, FIM.minusSeconds(600)));
    }

    @Test
    void atrasoArredondadoEmMinutos() {
        assertEquals(25, MovimentacaoService.minutosDeAtraso(FIM, FIM.plusSeconds(25 * 60 + 20)));
        assertEquals(26, MovimentacaoService.minutosDeAtraso(FIM, FIM.plusSeconds(25 * 60 + 40)));
    }

    @Test
    void extraiCodigoDoQueFoiLido() {
        assertEquals("CHK-C40E57", ChaveService.extrairCodigo("chk-c40e57"));
        assertEquals("CHK-C40E57", ChaveService.extrairCodigo("https://checkeys.vercel.app/?k=CHK-C40E57"));
        assertEquals("CHK-C40E57", ChaveService.extrairCodigo("c40e57"));
        assertNull(ChaveService.extrairCodigo("qualquer coisa"));
    }
}
