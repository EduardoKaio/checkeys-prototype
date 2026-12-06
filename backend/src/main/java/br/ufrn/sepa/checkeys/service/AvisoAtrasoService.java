package br.ufrn.sepa.checkeys.service;

import br.ufrn.sepa.checkeys.domain.*;
import br.ufrn.sepa.checkeys.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.web.util.HtmlUtils;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.format.DateTimeFormatter;

@Service
public class AvisoAtrasoService {
    private final ChaveRepository chaves;
    private final SalaRepository salas;
    private final MovimentacaoRepository movimentos;
    private final JdbcTemplate jdbc;
    private final JavaMailSender mail;
    private final Clock clock;
    private final String remetente;

    public AvisoAtrasoService(ChaveRepository chaves, SalaRepository salas, MovimentacaoRepository movimentos,
                              JdbcTemplate jdbc, JavaMailSender mail, Clock clock,
                              @Value("${checkeys.mail.from}") String remetente) {
        this.chaves = chaves; this.salas = salas; this.movimentos = movimentos;
        this.jdbc = jdbc; this.mail = mail; this.clock = clock; this.remetente = remetente;
    }

    @Transactional
    public void avisar(String chaveId) {
        Chave chave = chaves.findParaAtualizar(chaveId).orElse(null);
        Instant agora = clock.instant();
        if (chave == null || !chave.emUso() || chave.getRetiradaEm() == null
                || chave.getReservaAtual().getFim().isAfter(agora)) return;
        Reserva reserva = chave.getReservaAtual();
        Timestamp retirada = Timestamp.from(chave.getRetiradaEm());
        Integer existente = jdbc.queryForObject("select count(*) from aviso_atraso where chave_id = ? and reserva_id = ? and retirada_em = ?",
                Integer.class, chaveId, reserva.getId(), retirada);
        if (existente != null && existente > 0) return;
        String sala = salas.findById(chave.getSalaId()).orElseThrow().getNome();
        String fim = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm").withZone(clock.getZone()).format(reserva.getFim());
        String nome = reserva.getTitular();
        String texto = "Ol\u00e1, " + nome + ".\n\nInformamos que o per\u00edodo de reserva da " + sala
                + " foi encerrado em " + fim.replace(" \u00e0s ", ", \u00e0s ")
                + ".\n\nSolicitamos, por gentileza, a devolu\u00e7\u00e3o da chave \u00e0 recep\u00e7\u00e3o do SEPA."
                + "\n\nAtenciosamente,\nCheckeys\nSistema de Gerenciamento de Chaves"
                + "\nServi\u00e7o de Psicologia Aplicada (SEPA) \u2013 UFRN"
                + "\n\n---\n\nEsta \u00e9 uma mensagem autom\u00e1tica. Por favor, n\u00e3o responda a este e-mail.";
        String html = "<p>Ol\u00e1, " + HtmlUtils.htmlEscape(nome) + ".</p>"
                + "<p>Informamos que o per\u00edodo de reserva da " + HtmlUtils.htmlEscape(sala)
                + " foi encerrado em " + HtmlUtils.htmlEscape(fim.replace(" \u00e0s ", ", \u00e0s ")) + ".</p>"
                + "<p>Solicitamos, por gentileza, a devolu\u00e7\u00e3o da chave \u00e0 recep\u00e7\u00e3o do SEPA.</p>"
                + "<p>Atenciosamente,<br><strong>Checkeys</strong><br>Sistema de Gerenciamento de Chaves"
                + "<br>Servi\u00e7o de Psicologia Aplicada (SEPA) \u2013 UFRN</p>"
                + "<hr><p><em>Esta \u00e9 uma mensagem autom\u00e1tica. Por favor, n\u00e3o responda a este e-mail.</em></p>";
        try {
            MimeMessage mensagem = mail.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mensagem, true, "UTF-8");
            helper.setFrom(remetente);
            helper.setTo(reserva.getEmailTitular());
            helper.setSubject("Lembrete de devolu\u00e7\u00e3o de chave \u2013 " + sala);
            helper.setText(texto, html);
            mail.send(mensagem);
        } catch (MessagingException e) {
            throw new IllegalStateException("N\u00e3o foi poss\u00edvel preparar o aviso de atraso", e);
        }
        jdbc.update("insert into aviso_atraso (chave_id, reserva_id, retirada_em, enviado_em) values (?, ?, ?, ?)",
                chaveId, reserva.getId(), retirada, Timestamp.from(agora));
        Movimentacao movimento = new Movimentacao(TipoMovimento.AVISO_ATRASO, Metodo.SISTEMA, "Sistema", agora)
                .chave(chave).reserva(reserva).detalhe("Aviso de devolução enviado por e-mail");
        movimento.setAtrasoMin(MovimentacaoService.minutosDeAtraso(reserva.getFim(), agora));
        movimentos.save(movimento);
    }
}
