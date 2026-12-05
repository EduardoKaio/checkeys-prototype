package br.ufrn.sepa.checkeys.service;

import br.ufrn.sepa.checkeys.domain.Chave;
import br.ufrn.sepa.checkeys.domain.Metodo;
import br.ufrn.sepa.checkeys.domain.Movimentacao;
import br.ufrn.sepa.checkeys.domain.OrigemReserva;
import br.ufrn.sepa.checkeys.domain.Reserva;
import br.ufrn.sepa.checkeys.domain.StatusReserva;
import br.ufrn.sepa.checkeys.domain.TipoChave;
import br.ufrn.sepa.checkeys.domain.TipoMovimento;
import br.ufrn.sepa.checkeys.repository.ChaveRepository;
import br.ufrn.sepa.checkeys.repository.MovimentacaoRepository;
import br.ufrn.sepa.checkeys.repository.ReservaRepository;
import br.ufrn.sepa.checkeys.repository.SalaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Cenário de demonstração (porte de {@code checkeys-app/src/data/seed.ts}). As reservas têm horários relativos ao
 * momento atual, por isso não ficam numa migration:
 * Sala 03 com reserva ativa (retirada), Sala 14 com a chave atrasada (devolução com atraso) e Sala 12 com reserva
 * cancelada (retirada bloqueada).
 */
@Service
public class DemoService implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoService.class);
    private static final String RECEPCAO = MovimentacaoService.OPERADOR_PADRAO;

    /** Mesmos códigos de V2__seed_salas_chaves.sql e da folha de etiquetas. */
    private static final String[] CODIGOS = {
            "CHK-7F3A9C", "CHK-2B81D4", "CHK-C40E57", "CHK-91AF26", "CHK-5D0B38", "CHK-E62C71", "CHK-38F4A0", "CHK-A7193E",
            "CHK-4C5D82", "CHK-F02B69", "CHK-1E8A47", "CHK-B39C05", "CHK-6A47E1", "CHK-D85F13", "CHK-0C92BA", "CHK-8E16D7",
            "CHK-73BA4F",
    };
    private static final String[] CODIGOS_RESERVA = {
            "CHK-4A9E12", "CHK-8C3F60", "CHK-1D7B29", "CHK-E50A84", "CHK-6F21C7", "CHK-9B4E03", "CHK-2E8C51", "CHK-D16A98",
            "CHK-70F3B6", "CHK-3C59E2", "CHK-A82D4F", "CHK-54E710", "CHK-C91B6A", "CHK-0F64D8", "CHK-83A2F5", "CHK-B70C3E",
            "CHK-49D8A1",
    };

    private final ChaveRepository chaves;
    private final ReservaRepository reservas;
    private final SalaRepository salas;
    private final MovimentacaoRepository movimentacoes;
    private final Clock clock;
    private final boolean carregarNaInicializacao;

    public DemoService(ChaveRepository chaves, ReservaRepository reservas, SalaRepository salas,
                       MovimentacaoRepository movimentacoes, Clock clock,
                       @Value("${checkeys.demo.seed-on-startup:false}") boolean carregarNaInicializacao) {
        this.chaves = chaves;
        this.reservas = reservas;
        this.salas = salas;
        this.movimentacoes = movimentacoes;
        this.clock = clock;
        this.carregarNaInicializacao = carregarNaInicializacao;
    }

    public record Exemplos(List<Reserva> lista, Reserva pedro, Reserva camila, Reserva julia, Reserva larissa) {
    }

    /** Reservas simuladas do Módulo de Reservas, com horários relativos a {@code agora}. */
    public Exemplos exemplos(Instant agora) {
        Instant f = arredondar(agora, 30);
        Instant atrasada = arredondar(agora.minus(Duration.ofMinutes(25)), 5);
        List<Reserva> lista = new ArrayList<>();
        Fabrica add = (n, titular, matricula, email, inicio, dur, recorrencia, status) -> {
            Reserva r = new Reserva("s%02d".formatted(n), titular, matricula, email, inicio,
                    inicio.plus(Duration.ofMinutes(dur)), recorrencia, status, OrigemReserva.EXEMPLO);
            lista.add(r);
            return r;
        };
        StatusReserva ok = StatusReserva.CONFIRMADA;
        add.criar(3, "Ana Beatriz Souza", "20230047815", "ana.souza@example.org", min(f, -30), 120, "Semanal", ok);
        Reserva pedro = add.criar(5, "Pedro Henrique Lima", "20220031094", "pedro.lima@example.org", min(f, -60), 150, "Única", ok);
        add.criar(7, "Lucas Ferreira Dantas", "20230119462", "lucas.dantas@example.org", f, 90, "Semanal", ok);
        Reserva camila = add.criar(9, "Camila Rocha Bezerra", "20210077340", "camila.bezerra@example.org", min(f, -90), 180, "Quinzenal", ok);
        Reserva julia = add.criar(14, "Júlia Medeiros Costa", "20210058362", "julia.costa@example.org", min(atrasada, -90), 90, "Semanal", ok);
        add.criar(11, "Rafael Monteiro", "20240012707", "rafael.monteiro@example.org", min(f, 60), 60, "Quinzenal", ok);
        add.criar(1, "Beatriz Nogueira", "20240033518", "beatriz.nogueira@example.org", min(f, 90), 120, "Única", ok);
        add.criar(3, "Thiago Araújo Lins", "20220064127", "thiago.lins@example.org", min(f, 120), 60, "Semanal", ok);
        Reserva larissa = add.criar(16, "Larissa Cavalcanti", "20230088251", "larissa.cavalcanti@example.org", min(f, -210), 90, "Semanal", ok);
        add.criar(12, "Gabriel Souto", "20220090316", "gabriel.souto@example.org", min(f, -30), 120, "Única", StatusReserva.CANCELADA);
        return new Exemplos(lista, pedro, camila, julia, larissa);
    }

    /** Apaga reservas e histórico e volta ao cenário da demonstração (nomes, códigos e tags originais). */
    @Transactional
    public void restaurar() {
        movimentacoes.deleteAllInBatch();
        salas.findAll().forEach(s -> s.setNome("Sala " + s.getId().substring(1)));
        for (Chave k : chaves.findAll()) {
            int i = Integer.parseInt(k.getId().substring(1, 3)) - 1;
            k.receberDeVolta();
            k.setNfcUid(null);
            k.setCodigo(k.getTipo() == TipoChave.PRINCIPAL ? CODIGOS[i] : CODIGOS_RESERVA[i]);
        }
        chaves.flush();
        reservas.deleteAllInBatch();
        carregar(clock.instant());
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (carregarNaInicializacao && reservas.count() == 0) {
            log.info("Banco sem reservas: criando o cenário de demonstração.");
            carregar(clock.instant());
        }
    }

    private void carregar(Instant agora) {
        Exemplos ex = exemplos(agora);
        reservas.saveAll(ex.lista());
        retirar(ex.pedro(), 3);
        retirar(ex.camila(), 6);
        retirar(ex.julia(), 4);
        Reserva l = ex.larissa();
        Chave k16 = chaves.findById("k16").orElseThrow();
        movimentacoes.save(new Movimentacao(TipoMovimento.RETIRADA, Metodo.NFC, RECEPCAO, min(l.getInicio(), 5)).chave(k16).reserva(l));
        Movimentacao devolucao = new Movimentacao(TipoMovimento.DEVOLUCAO, Metodo.NFC, RECEPCAO, min(l.getFim(), -10)).chave(k16).reserva(l);
        devolucao.setAtrasoMin(0);
        movimentacoes.save(devolucao);
    }

    private void retirar(Reserva r, int minutosDepois) {
        Chave k = chaves.findBySalaId(r.getSalaId()).stream()
                .filter(c -> c.getTipo() == TipoChave.PRINCIPAL).findFirst().orElseThrow();
        Instant t = min(r.getInicio(), minutosDepois);
        k.entregar(r, t, RECEPCAO);
        movimentacoes.save(new Movimentacao(TipoMovimento.RETIRADA, Metodo.QR, RECEPCAO, t).chave(k).reserva(r));
    }

    private static Instant min(Instant t, long minutos) {
        return t.plus(Duration.ofMinutes(minutos));
    }

    private static Instant arredondar(Instant t, int minutos) {
        long passo = minutos * 60_000L;
        return Instant.ofEpochMilli(Math.floorDiv(t.toEpochMilli(), passo) * passo);
    }

    @FunctionalInterface
    private interface Fabrica {
        Reserva criar(int sala, String titular, String matricula, String email, Instant inicio, int duracaoMin,
                      String recorrencia, StatusReserva status);
    }
}
