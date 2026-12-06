package br.ufrn.sepa.checkeys.service;

import br.ufrn.sepa.checkeys.repository.ChaveRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.time.Clock;

@Component
public class AvisoAtrasoScheduler {
    private static final Logger log = LoggerFactory.getLogger(AvisoAtrasoScheduler.class);
    private final ChaveRepository chaves;
    private final AvisoAtrasoService avisos;
    private final Clock clock;

    public AvisoAtrasoScheduler(ChaveRepository chaves, AvisoAtrasoService avisos, Clock clock) {
        this.chaves = chaves; this.avisos = avisos; this.clock = clock;
    }

    @Scheduled(cron = "0 * * * * *")
    public void verificar() {
        for (String id : chaves.idsComReservaEncerrada(clock.instant())) {
            try { avisos.avisar(id); }
            catch (Exception ex) {
                // Não registrar mensagens de exceção SMTP: podem conter endereços ou credenciais.
                log.warn("Não foi possível enviar aviso de atraso para a chave {}; haverá nova tentativa.", id);
            }
        }
    }
}
