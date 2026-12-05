package br.ufrn.sepa.checkeys.service;

import br.ufrn.sepa.checkeys.domain.Chave;
import br.ufrn.sepa.checkeys.domain.TipoChave;
import br.ufrn.sepa.checkeys.repository.ChaveRepository;
import br.ufrn.sepa.checkeys.repository.ReservaRepository;
import br.ufrn.sepa.checkeys.repository.SalaRepository;
import br.ufrn.sepa.checkeys.web.Dtos.ChaveDto;
import br.ufrn.sepa.checkeys.web.Dtos.EstadoDto;
import br.ufrn.sepa.checkeys.web.Dtos.ReservaDto;
import br.ufrn.sepa.checkeys.web.Dtos.SalaDto;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Tudo o que as telas do app precisam de uma vez só (painel, reservas, histórico, cadastro das chaves). */
@Service
public class EstadoService {

    /** Mesmo limite de histórico que o protótipo guardava no aparelho. */
    static final int LIMITE_MOVIMENTOS = 3000;

    private final SalaRepository salas;
    private final ChaveRepository chaves;
    private final ReservaRepository reservas;
    private final MovimentacaoService movimentacoes;
    private final Clock clock;

    public EstadoService(SalaRepository salas, ChaveRepository chaves, ReservaRepository reservas,
                         MovimentacaoService movimentacoes, Clock clock) {
        this.salas = salas;
        this.chaves = chaves;
        this.reservas = reservas;
        this.movimentacoes = movimentacoes;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public EstadoDto estado() {
        List<Chave> todas = chaves.findAllByOrderByIdAsc();
        Map<String, TipoChave> tipos = todas.stream().collect(Collectors.toMap(Chave::getId, Chave::getTipo));
        return new EstadoDto(
                salas.findAll(Sort.by("id")).stream().map(SalaDto::of).toList(),
                todas.stream().map(ChaveDto::of).toList(),
                reservas.findByFimAfterOrderByInicioAsc(clock.instant().minus(Duration.ofDays(7))).stream()
                        .map(ReservaDto::of).toList(),
                movimentacoes.recentes(LIMITE_MOVIMENTOS, tipos));
    }
}
