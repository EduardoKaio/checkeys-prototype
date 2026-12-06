package br.ufrn.sepa.checkeys.service;

import br.ufrn.sepa.checkeys.domain.*;
import br.ufrn.sepa.checkeys.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailSendException;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.Session;
import java.util.Properties;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.javamail.JavaMailSender;
import java.time.*;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AvisoAtrasoServiceTest {
    ChaveRepository chaves = mock(ChaveRepository.class);
    SalaRepository salas = mock(SalaRepository.class);
    MovimentacaoRepository movimentos = mock(MovimentacaoRepository.class);
    JdbcTemplate jdbc = mock(JdbcTemplate.class);
    JavaMailSender mail = mock(JavaMailSender.class);
    Instant agora = Instant.parse("2026-12-06T16:00:00Z");
    AvisoAtrasoService service = new AvisoAtrasoService(chaves, salas, movimentos, jdbc, mail,
            Clock.fixed(agora, ZoneId.of("America/Fortaleza")), "checkeys@example.test");
    Chave chave = new Chave("k", "s", TipoChave.PRINCIPAL, "codigo");
    Reserva reserva(Instant fim) {
        return new Reserva("s", "Pessoa", "1", "pessoa@example.test", agora.minusSeconds(7200), fim,
                "Unica", StatusReserva.CONFIRMADA, OrigemReserva.MANUAL);
    }
    void preparar(Instant fim) {
        chave.entregar(reserva(fim), agora.minusSeconds(3600), "Recep\u00e7\u00e3o");
        when(chaves.findParaAtualizar("k")).thenReturn(Optional.of(chave));
        when(mail.createMimeMessage()).thenAnswer(i -> new MimeMessage(Session.getInstance(new Properties())));
    }
    @Test void enviaERegistraUmaVez() {
        preparar(agora.minusSeconds(60));
        when(salas.findById("s")).thenReturn(Optional.of(new Sala("s", "Sala 01")));
        when(jdbc.queryForObject(anyString(), eq(Integer.class), any(), any(), any())).thenReturn(0, 1);
        service.avisar("k"); service.avisar("k");
        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mail).send(captor.capture());
        try {
            MimeMessage msg = captor.getValue();
            assertEquals("Lembrete de devolu\u00e7\u00e3o de chave \u2013 Sala 01", msg.getSubject());
            String body = msg.getContent().toString();
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            msg.writeTo(out);
            assertTrue(out.toString(java.nio.charset.StandardCharsets.UTF_8).contains("text/html"));
        } catch (Exception e) { throw new AssertionError(e); }
        verify(movimentos).save(argThat(m -> m.getTipo() == TipoMovimento.AVISO_ATRASO && m.getReservaId().equals(chave.getReservaAtual().getId())));
    }
    @Test void ignoraVigenteEDevolvida() {
        preparar(agora.plusSeconds(60)); service.avisar("k");
        chave.receberDeVolta(); service.avisar("k");
        verifyNoInteractions(mail);
    }
    @Test void falhaNaoRegistraEPermiteNovaTentativa() {
        preparar(agora.minusSeconds(60));
        when(salas.findById("s")).thenReturn(Optional.of(new Sala("s", "Sala 01")));
        when(jdbc.queryForObject(anyString(), eq(Integer.class), any(), any(), any())).thenReturn(0);
        doThrow(new MailSendException("falha")).doNothing().when(mail).send(any(MimeMessage.class));
        assertThrows(MailSendException.class, () -> service.avisar("k"));
        verify(movimentos, never()).save(any());
        verify(jdbc, never()).update(anyString(), any(), any(), any(), any());
        service.avisar("k");
        verify(mail, times(2)).send(any(MimeMessage.class));
        verify(movimentos).save(any());
    }
}
