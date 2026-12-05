package br.ufrn.sepa.checkeys.service;

import br.ufrn.sepa.checkeys.domain.OrigemReserva;
import br.ufrn.sepa.checkeys.domain.Reserva;
import br.ufrn.sepa.checkeys.domain.StatusReserva;
import br.ufrn.sepa.checkeys.repository.ReservaRepository;
import br.ufrn.sepa.checkeys.repository.SalaRepository;
import br.ufrn.sepa.checkeys.web.Dtos.NovaReservaRequest;
import br.ufrn.sepa.checkeys.web.Dtos.ReservaDto;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

/** Simulação do Módulo de Reservas: enquanto a integração não existe, as reservas ficam no próprio banco. */
@Service
public class ReservaService {

    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");

    private final ReservaRepository reservas;
    private final SalaRepository salas;
    private final DemoService demo;
    private final Clock clock;

    public ReservaService(ReservaRepository reservas, SalaRepository salas, DemoService demo, Clock clock) {
        this.reservas = reservas;
        this.salas = salas;
        this.demo = demo;
        this.clock = clock;
    }

    /** Reservas que cruzam o dia informado (hoje, se nulo). */
    @Transactional(readOnly = true)
    public List<ReservaDto> doDia(LocalDate dia) {
        LocalDate d = dia != null ? dia : LocalDate.now(clock);
        Instant de = d.atStartOfDay(clock.getZone()).toInstant();
        Instant ate = d.plusDays(1).atStartOfDay(clock.getZone()).toInstant();
        return reservas.findByInicioLessThanAndFimGreaterThanOrderByInicioAsc(ate, de).stream().map(ReservaDto::of).toList();
    }

    @Transactional(readOnly = true)
    public Optional<ReservaDto> ativa(String salaId) {
        Instant agora = clock.instant();
        return reservas.findFirstBySalaIdAndStatusAndInicioLessThanEqualAndFimGreaterThanOrderByInicioAsc(
                salaId, StatusReserva.CONFIRMADA, agora, agora).map(ReservaDto::of);
    }

    @Transactional
    public ReservaDto criar(NovaReservaRequest req) {
        if (!salas.existsById(req.salaId())) throw RegraException.naoEncontrada("Sala");
        Instant inicio = Instant.ofEpochMilli(req.inicio());
        Instant fim = Instant.ofEpochMilli(req.fim());
        if (!fim.isAfter(inicio)) {
            throw new RegraException(HttpStatus.BAD_REQUEST, "horario_invalido", "O fim precisa ser depois do início.");
        }
        Reserva nova = new Reserva(req.salaId(), req.titular().trim(), req.matricula().trim(), req.email().trim(),
                inicio, fim, "Única", StatusReserva.CONFIRMADA, OrigemReserva.MANUAL);
        reservas.findBySalaIdAndStatus(req.salaId(), StatusReserva.CONFIRMADA).stream()
                .filter(nova::sobrepoe).findFirst().ifPresent(o -> {
                    throw new RegraException(HttpStatus.CONFLICT, "conflito_horario",
                            "A sala já está reservada das " + hm(o.getInicio()) + " às " + hm(o.getFim()) + ".");
                });
        return ReservaDto.of(reservas.save(nova));
    }

    @Transactional
    public ReservaDto cancelar(String id) {
        Reserva r = reservas.findById(id).orElseThrow(() -> RegraException.naoEncontrada("Reserva"));
        r.cancelar();
        return ReservaDto.of(r);
    }

    /** Acrescenta as reservas de exemplo que não batem com nenhuma reserva confirmada. */
    @Transactional
    public List<ReservaDto> gerarExemplos() {
        List<Reserva> existentes = reservas.findAll().stream().filter(r -> r.getStatus() == StatusReserva.CONFIRMADA).toList();
        List<Reserva> novas = demo.exemplos(clock.instant()).lista().stream()
                .filter(r -> existentes.stream().noneMatch(r::sobrepoe))
                .toList();
        return reservas.saveAll(novas).stream().map(ReservaDto::of).toList();
    }

    private String hm(Instant t) {
        return HM.format(t.atZone(clock.getZone()));
    }
}
