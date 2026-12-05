package br.ufrn.sepa.checkeys.service;

import br.ufrn.sepa.checkeys.domain.Chave;
import br.ufrn.sepa.checkeys.domain.Metodo;
import br.ufrn.sepa.checkeys.domain.Movimentacao;
import br.ufrn.sepa.checkeys.domain.OrigemReserva;
import br.ufrn.sepa.checkeys.domain.Reserva;
import br.ufrn.sepa.checkeys.domain.StatusChave;
import br.ufrn.sepa.checkeys.domain.StatusReserva;
import br.ufrn.sepa.checkeys.domain.TipoChave;
import br.ufrn.sepa.checkeys.domain.TipoMovimento;
import br.ufrn.sepa.checkeys.repository.ChaveRepository;
import br.ufrn.sepa.checkeys.repository.MovimentacaoRepository;
import br.ufrn.sepa.checkeys.repository.ReservaRepository;
import br.ufrn.sepa.checkeys.repository.SalaRepository;
import br.ufrn.sepa.checkeys.web.Dtos.DevolucaoDto;
import br.ufrn.sepa.checkeys.web.Dtos.DevolucaoRequest;
import br.ufrn.sepa.checkeys.web.Dtos.RetiradaRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;

/** Regras da retirada e da devolução, com os repositórios simulados e o relógio parado. Não precisa de banco. */
@ExtendWith(MockitoExtension.class)
class MovimentacaoServiceTest {

    private static final Instant AGORA = Instant.parse("2026-12-05T14:00:00Z");
    private static final String MATRICULA = "20230047815";

    @Mock
    ChaveRepository chaves;
    @Mock
    ReservaRepository reservas;
    @Mock
    SalaRepository salas;
    @Mock
    MovimentacaoRepository movimentacoes;

    MovimentacaoService service;
    Chave principal;
    Chave reserva;

    @BeforeEach
    void preparar() {
        service = new MovimentacaoService(chaves, reservas, salas, movimentacoes, Clock.fixed(AGORA, ZoneOffset.UTC));
        principal = new Chave("k03", "s03", TipoChave.PRINCIPAL, "CHK-C40E57");
        reserva = new Chave("k03r", "s03", TipoChave.RESERVA, "CHK-1D7B29");
        lenient().when(chaves.findParaAtualizar("k03")).thenReturn(Optional.of(principal));
        lenient().when(chaves.findParaAtualizar("k03r")).thenReturn(Optional.of(reserva));
        lenient().when(chaves.findBySalaId("s03")).thenReturn(List.of(principal, reserva));
        lenient().when(movimentacoes.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    /** Reserva da Sala 03 entre {@code AGORA + inicioMin} e {@code AGORA + fimMin}. */
    private Reserva reservaDaSala(long inicioMin, long fimMin) {
        Reserva r = new Reserva("s03", "Ana Beatriz Souza", MATRICULA, "ana.souza@example.org",
                AGORA.plus(Duration.ofMinutes(inicioMin)), AGORA.plus(Duration.ofMinutes(fimMin)),
                "Única", StatusReserva.CONFIRMADA, OrigemReserva.MANUAL);
        lenient().when(reservas.findById(r.getId())).thenReturn(Optional.of(r));
        return r;
    }

    private RetiradaRequest retirada(Chave k, Reserva r, String matricula) {
        return new RetiradaRequest(k.getId(), r.getId(), matricula, Metodo.QR, "Teste");
    }

    /** Última movimentação gravada. */
    private Movimentacao gravada() {
        ArgumentCaptor<Movimentacao> captor = ArgumentCaptor.forClass(Movimentacao.class);
        verify(movimentacoes, atLeast(1)).save(captor.capture());
        return captor.getValue();
    }

    @Test
    void semReservaAtivaAChaveNaoSaiEOBloqueioFicaRegistrado() {
        Reserva futura = reservaDaSala(60, 120);

        RegraException e = assertThrows(RegraException.class, () -> service.retirar(retirada(principal, futura, MATRICULA)));

        assertEquals("sem_reserva_ativa", e.getCodigo());
        assertEquals(StatusChave.DISPONIVEL, principal.getStatus());
        assertEquals(TipoMovimento.BLOQUEADA, gravada().getTipo());
    }

    @Test
    void reservaCanceladaNaoLiberaAChave() {
        Reserva r = reservaDaSala(-30, 90);
        r.cancelar();

        RegraException e = assertThrows(RegraException.class, () -> service.retirar(retirada(principal, r, MATRICULA)));

        assertEquals("sem_reserva_ativa", e.getCodigo());
    }

    @Test
    void soOTitularRetira() {
        Reserva r = reservaDaSala(-30, 90);

        RegraException e = assertThrows(RegraException.class, () -> service.retirar(retirada(principal, r, "99999999999")));

        assertEquals(HttpStatus.FORBIDDEN, e.getStatus());
        assertEquals(StatusChave.DISPONIVEL, principal.getStatus());
        assertEquals(TipoMovimento.NEGADA, gravada().getTipo());
    }

    @Test
    void chaveReservaNaoSaiComAPrincipalNaBancada() {
        Reserva r = reservaDaSala(-30, 90);

        RegraException e = assertThrows(RegraException.class, () -> service.retirar(retirada(reserva, r, MATRICULA)));

        assertEquals("regra_chave_reserva", e.getCodigo());
        assertEquals(TipoMovimento.BLOQUEADA, gravada().getTipo());
    }

    @Test
    void chaveReservaSaiQuandoAPrincipalEstaAtrasada() {
        Reserva anterior = reservaDaSala(-150, -30);
        principal.entregar(anterior, AGORA.minus(Duration.ofMinutes(140)), "Recepção");
        Reserva atual = reservaDaSala(-30, 90);

        service.retirar(retirada(reserva, atual, MATRICULA));

        assertEquals(StatusChave.EM_USO, reserva.getStatus());
    }

    @Test
    void retiradaDoTitularComReservaAtiva() {
        Reserva r = reservaDaSala(-30, 90);

        service.retirar(retirada(principal, r, MATRICULA));

        assertEquals(StatusChave.EM_USO, principal.getStatus());
        assertEquals(r, principal.getReservaAtual());
        assertEquals(AGORA, principal.getRetiradaEm());
        Movimentacao m = gravada();
        assertEquals(TipoMovimento.RETIRADA, m.getTipo());
        assertEquals(MATRICULA, m.getMatricula());

        RegraException outra = assertThrows(RegraException.class, () -> service.retirar(retirada(principal, r, MATRICULA)));
        assertEquals("chave_indisponivel", outra.getCodigo());
    }

    @Test
    void devolucaoRegistraOAtraso() {
        // A reserva terminou há 40 minutos e a chave ainda não voltou.
        Reserva r = reservaDaSala(-130, -40);
        principal.entregar(r, AGORA.minus(Duration.ofMinutes(125)), "Recepção");

        DevolucaoDto d = service.devolver(new DevolucaoRequest("k03", Metodo.NFC, "Teste"));

        assertEquals(40, d.atrasoMin());
        assertEquals(StatusChave.DISPONIVEL, principal.getStatus());
        assertNull(principal.getReservaAtual());
        Movimentacao m = gravada();
        assertEquals(TipoMovimento.DEVOLUCAO, m.getTipo());
        assertEquals(40, m.getAtrasoMin());
        assertEquals(StatusReserva.CONFIRMADA, r.getStatus());
    }

    @Test
    void devolucaoDentroDoHorarioNaoTemAtraso() {
        Reserva r = reservaDaSala(-30, 90);
        principal.entregar(r, AGORA.minus(Duration.ofMinutes(20)), "Recepção");

        assertEquals(0, service.devolver(new DevolucaoRequest("k03", Metodo.QR, "Teste")).atrasoMin());
    }

    @Test
    void naoDevolveChaveQueJaEstaNaBancada() {
        RegraException e = assertThrows(RegraException.class,
                () -> service.devolver(new DevolucaoRequest("k03", Metodo.QR, "Teste")));

        assertEquals("chave_disponivel", e.getCodigo());
    }
}
