package br.ufrn.sepa.checkeys.service;

import br.ufrn.sepa.checkeys.domain.Chave;
import br.ufrn.sepa.checkeys.domain.Movimentacao;
import br.ufrn.sepa.checkeys.domain.Reserva;
import br.ufrn.sepa.checkeys.domain.StatusChave;
import br.ufrn.sepa.checkeys.domain.TipoChave;
import br.ufrn.sepa.checkeys.domain.TipoMovimento;
import br.ufrn.sepa.checkeys.repository.ChaveRepository;
import br.ufrn.sepa.checkeys.repository.MovimentacaoRepository;
import br.ufrn.sepa.checkeys.repository.ReservaRepository;
import br.ufrn.sepa.checkeys.repository.SalaRepository;
import br.ufrn.sepa.checkeys.web.Dtos.DevolucaoDto;
import br.ufrn.sepa.checkeys.web.Dtos.DevolucaoRequest;
import br.ufrn.sepa.checkeys.web.Dtos.ChaveDto;
import br.ufrn.sepa.checkeys.web.Dtos.MovimentoDto;
import br.ufrn.sepa.checkeys.web.Dtos.OcorrenciaRequest;
import br.ufrn.sepa.checkeys.web.Dtos.RetiradaDto;
import br.ufrn.sepa.checkeys.web.Dtos.RetiradaRequest;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Retirada, devolução e ocorrências. As regras ficam aqui: a chave só sai com reserva ativa e só para o titular,
 * a RN06 decide entre principal e reserva, e a devolução registra o atraso.
 */
@Service
public class MovimentacaoService {

    static final String OPERADOR_PADRAO = "Recepção";

    private final ChaveRepository chaves;
    private final ReservaRepository reservas;
    private final SalaRepository salas;
    private final MovimentacaoRepository movimentacoes;
    private final Clock clock;

    public MovimentacaoService(ChaveRepository chaves, ReservaRepository reservas, SalaRepository salas,
                               MovimentacaoRepository movimentacoes, Clock clock) {
        this.chaves = chaves;
        this.reservas = reservas;
        this.salas = salas;
        this.movimentacoes = movimentacoes;
        this.clock = clock;
    }

    /**
     * Entrega a chave ao titular da reserva ativa. Quando uma regra recusa, a tentativa fica gravada no histórico
     * (NEGADA ou BLOQUEADA) e a transação é confirmada mesmo com a exceção.
     */
    @Transactional(noRollbackFor = RegraException.class)
    public RetiradaDto retirar(RetiradaRequest req) {
        Instant agora = clock.instant();
        String operador = operador(req.operador());
        Chave k = travarChave(req.chaveId());
        if (k.getStatus() != StatusChave.DISPONIVEL) {
            throw new RegraException(HttpStatus.CONFLICT, "chave_indisponivel", "Esta chave não está na bancada.");
        }
        Reserva r = reservas.findById(req.reservaId()).orElseThrow(() -> RegraException.naoEncontrada("Reserva"));

        if (!r.getSalaId().equals(k.getSalaId()) || !r.ativaEm(agora)) {
            String motivo = "Sem reserva ativa";
            registrar(new Movimentacao(TipoMovimento.BLOQUEADA, req.metodo(), operador, agora).chave(k).detalhe(motivo));
            throw new RegraException(HttpStatus.UNPROCESSABLE_CONTENT, "sem_reserva_ativa",
                    "Esta sala não tem reserva ativa agora. A chave não pode sair.");
        }
        if (!r.getMatricula().equals(req.matricula().trim())) {
            registrar(new Movimentacao(TipoMovimento.NEGADA, req.metodo(), operador, agora).chave(k).reserva(r)
                    .detalhe("Não era o titular"));
            throw new RegraException(HttpStatus.FORBIDDEN, "nao_titular",
                    "A chave só é entregue ao titular da reserva (" + r.getTitular() + ").");
        }
        List<Chave> daSala = chaves.findBySalaId(k.getSalaId());
        Optional<String> bloqueio = RegraChaveReserva.motivoBloqueio(daSala, k, r, agora);
        if (bloqueio.isPresent()) {
            registrar(new Movimentacao(TipoMovimento.BLOQUEADA, req.metodo(), operador, agora).chave(k).reserva(r)
                    .detalhe(bloqueio.get()));
            throw new RegraException(HttpStatus.CONFLICT, "regra_chave_reserva", bloqueio.get());
        }

        k.entregar(r, agora, operador);
        Movimentacao m = registrar(new Movimentacao(TipoMovimento.RETIRADA, req.metodo(), operador, agora).chave(k).reserva(r));
        return new RetiradaDto(ChaveDto.of(k), MovimentoDto.of(m, Map.of(k.getId(), k.getTipo())));
    }

    /** Recebe a chave de volta e grava os minutos de atraso em relação ao fim da reserva. O atraso não cancela nada. */
    @Transactional
    public DevolucaoDto devolver(DevolucaoRequest req) {
        Instant agora = clock.instant();
        Chave k = travarChave(req.chaveId());
        if (!k.emUso()) {
            throw new RegraException(HttpStatus.CONFLICT, "chave_disponivel", "Esta chave já está na bancada.");
        }
        Reserva r = k.getReservaAtual();
        int atraso = minutosDeAtraso(r.getFim(), agora);
        Movimentacao m = new Movimentacao(TipoMovimento.DEVOLUCAO, req.metodo(), operador(req.operador()), agora)
                .chave(k).reserva(r);
        m.setAtrasoMin(atraso);
        registrar(m);
        k.receberDeVolta();
        return new DevolucaoDto(atraso, ChaveDto.of(k), MovimentoDto.of(m, Map.of(k.getId(), k.getTipo())));
    }

    private static final EnumSet<TipoMovimento> OCORRENCIAS =
            EnumSet.of(TipoMovimento.NEGADA, TipoMovimento.BLOQUEADA, TipoMovimento.DESCONHECIDA);

    /** Tentativa recusada no balcão (não era o titular, sem reserva, etiqueta não reconhecida). */
    @Transactional
    public MovimentoDto registrarOcorrencia(OcorrenciaRequest req) {
        if (!OCORRENCIAS.contains(req.tipo())) {
            throw new RegraException(HttpStatus.BAD_REQUEST, "tipo_invalido",
                    "Ocorrência precisa ser negada, bloqueada ou desconhecida.");
        }
        Movimentacao m = new Movimentacao(req.tipo(), req.metodo(), operador(req.operador()), clock.instant());
        Optional<Chave> k = Optional.ofNullable(req.chaveId()).flatMap(chaves::findById);
        if (k.isPresent()) {
            m.chave(k.get());
        } else if (req.salaId() != null && salas.existsById(req.salaId())) {
            m.setSalaId(req.salaId());
        }
        m.setTitular(req.titular());
        m.setMatricula(req.matricula());
        m.setCodigoLido(req.codigo());
        m.detalhe(req.detalhe());
        registrar(m);
        return MovimentoDto.of(m, tiposDeChave());
    }

    /** Histórico com filtros opcionais: sala, pessoa (nome ou matrícula) e dia. */
    @Transactional(readOnly = true)
    public List<MovimentoDto> historico(String salaId, String pessoa, LocalDate dia, int limite) {
        Specification<Movimentacao> spec = (root, q, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (salaId != null && !salaId.isBlank()) ps.add(cb.equal(root.get("salaId"), salaId));
            if (pessoa != null && !pessoa.isBlank()) {
                String like = "%" + pessoa.trim().toLowerCase() + "%";
                ps.add(cb.or(cb.like(cb.lower(root.get("titular")), like), cb.like(root.get("matricula"), like)));
            }
            if (dia != null) {
                Instant de = dia.atStartOfDay(clock.getZone()).toInstant();
                Instant ate = dia.plusDays(1).atStartOfDay(clock.getZone()).toInstant();
                ps.add(cb.greaterThanOrEqualTo(root.get("criadoEm"), de));
                ps.add(cb.lessThan(root.get("criadoEm"), ate));
            }
            return cb.and(ps.toArray(Predicate[]::new));
        };
        Map<String, TipoChave> tipos = tiposDeChave();
        return movimentacoes.findBy(spec, f -> f.sortBy(Sort.by(Sort.Direction.DESC, "criadoEm")).limit(limite).all())
                .stream().map(m -> MovimentoDto.of(m, tipos)).toList();
    }

    @Transactional(readOnly = true)
    public List<MovimentoDto> recentes(int limite, Map<String, TipoChave> tipos) {
        return movimentacoes.findAllByOrderByCriadoEmDesc(Limit.of(limite)).stream().map(m -> MovimentoDto.of(m, tipos)).toList();
    }

    static int minutosDeAtraso(Instant fim, Instant agora) {
        if (!agora.isAfter(fim)) return 0;
        return (int) Math.round(Duration.between(fim, agora).toMillis() / 60_000.0);
    }

    private Chave travarChave(String id) {
        return chaves.findParaAtualizar(id).orElseThrow(() -> RegraException.naoEncontrada("Chave"));
    }

    private Movimentacao registrar(Movimentacao m) {
        return movimentacoes.save(m);
    }

    private Map<String, TipoChave> tiposDeChave() {
        return chaves.findAll().stream().collect(Collectors.toMap(Chave::getId, Chave::getTipo));
    }

    private static String operador(String nome) {
        if (nome == null || nome.isBlank()) return OPERADOR_PADRAO;
        String n = nome.trim();
        return n.length() > 60 ? n.substring(0, 60) : n;
    }
}
