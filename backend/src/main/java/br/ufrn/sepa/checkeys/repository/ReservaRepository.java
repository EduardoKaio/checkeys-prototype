package br.ufrn.sepa.checkeys.repository;

import br.ufrn.sepa.checkeys.domain.Reserva;
import br.ufrn.sepa.checkeys.domain.StatusReserva;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ReservaRepository extends JpaRepository<Reserva, String> {

    List<Reserva> findByFimAfterOrderByInicioAsc(Instant depoisDe);

    List<Reserva> findByInicioLessThanAndFimGreaterThanOrderByInicioAsc(Instant ate, Instant desde);

    Optional<Reserva> findFirstBySalaIdAndStatusAndInicioLessThanEqualAndFimGreaterThanOrderByInicioAsc(
            String salaId, StatusReserva status, Instant inicio, Instant fim);

    List<Reserva> findBySalaIdAndStatus(String salaId, StatusReserva status);
}
