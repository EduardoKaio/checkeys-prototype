package br.ufrn.sepa.checkeys.service;

import br.ufrn.sepa.checkeys.domain.Chave;
import br.ufrn.sepa.checkeys.domain.Reserva;
import br.ufrn.sepa.checkeys.domain.StatusChave;
import br.ufrn.sepa.checkeys.domain.TipoChave;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * RN06 (docs/modelagem-chave-principal-reserva.md): a recepção entrega sempre a chave principal. A reserva só sai
 * quando a principal está indisponível (atrasada de uma reserva encerrada ou extraviada), e uma reserva ativa só
 * retira uma chave. Mesma regra de {@code podeRetirarChave} em {@code checkeys-app/src/data/queries.ts}.
 */
final class RegraChaveReserva {

    private RegraChaveReserva() {
    }

    /** Motivo do bloqueio, ou vazio se a chave {@code k} pode sair para a {@code reserva}. */
    static Optional<String> motivoBloqueio(List<Chave> daSala, Chave k, Reserva reserva, Instant t) {
        Optional<Chave> mesmaReserva = daSala.stream()
                .filter(c -> c.emUso() && c.getReservaAtual().getId().equals(reserva.getId()))
                .findFirst();
        if (mesmaReserva.isPresent()) {
            return Optional.of("A chave " + rotulo(mesmaReserva.get().getTipo()) + " já foi retirada para esta reserva.");
        }
        if (k.getTipo() == TipoChave.RESERVA) {
            Optional<Chave> principal = daSala.stream().filter(c -> c.getTipo() == TipoChave.PRINCIPAL).findFirst();
            if (principal.isPresent() && principal.get().getStatus() == StatusChave.DISPONIVEL) {
                return Optional.of("A chave principal está disponível na bancada. Pela RN06, entregue a chave principal primeiro.");
            }
            if (principal.isPresent() && principal.get().emUso() && !principal.get().atrasadaEm(t)) {
                return Optional.of("A chave principal está em uso dentro do horário. A reserva só pode sair se a principal estiver atrasada.");
            }
            return Optional.empty();
        }
        boolean reservaEmUso = daSala.stream()
                .anyMatch(c -> c.getTipo() == TipoChave.RESERVA && c.emUso() && !c.atrasadaEm(t));
        if (reservaEmUso) {
            return Optional.of("A chave reserva desta sala já está em uso dentro do horário.");
        }
        return Optional.empty();
    }

    private static String rotulo(TipoChave tipo) {
        return tipo == TipoChave.PRINCIPAL ? "principal" : "reserva";
    }
}
