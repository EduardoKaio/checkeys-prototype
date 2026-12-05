package br.ufrn.sepa.checkeys.web;

import br.ufrn.sepa.checkeys.domain.Chave;
import br.ufrn.sepa.checkeys.domain.Metodo;
import br.ufrn.sepa.checkeys.domain.Movimentacao;
import br.ufrn.sepa.checkeys.domain.OrigemReserva;
import br.ufrn.sepa.checkeys.domain.Reserva;
import br.ufrn.sepa.checkeys.domain.Sala;
import br.ufrn.sepa.checkeys.domain.StatusChave;
import br.ufrn.sepa.checkeys.domain.StatusReserva;
import br.ufrn.sepa.checkeys.domain.TipoChave;
import br.ufrn.sepa.checkeys.domain.TipoMovimento;
import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Map;

/**
 * Corpo das requisições e respostas da API. Espelham os tipos de {@code checkeys-app/src/types.ts}:
 * ids em texto, enums em minúsculas e datas em milissegundos (epoch).
 */
public final class Dtos {

    private Dtos() {
    }

    /* ---------- respostas ---------- */

    public record SalaDto(String id, String nome) {
        public static SalaDto of(Sala s) {
            return new SalaDto(s.getId(), s.getNome());
        }
    }

    public record PosseDto(String reservaId, String titular, String matricula, long desde, long fim, String operador) {
    }

    public record ChaveDto(String id, String salaId, TipoChave tipo, String codigo, StatusChave status, PosseDto posse,
                           String nfcUid) {
        public static ChaveDto of(Chave k) {
            PosseDto posse = null;
            if (k.emUso()) {
                Reserva r = k.getReservaAtual();
                posse = new PosseDto(r.getId(), r.getTitular(), r.getMatricula(), k.getRetiradaEm().toEpochMilli(),
                        r.getFim().toEpochMilli(), k.getOperadorRetirada());
            }
            return new ChaveDto(k.getId(), k.getSalaId(), k.getTipo(), k.getCodigo(), k.getStatus(), posse, k.getNfcUid());
        }
    }

    public record ReservaDto(String id, String salaId, String titular, String matricula, String email, long inicio,
                             long fim, String recorrencia, StatusReserva status, OrigemReserva origem) {
        public static ReservaDto of(Reserva r) {
            return new ReservaDto(r.getId(), r.getSalaId(), r.getTitular(), r.getMatricula(), r.getEmailTitular(),
                    r.getInicio().toEpochMilli(), r.getFim().toEpochMilli(), r.getRecorrencia(), r.getStatus(), r.getOrigem());
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record MovimentoDto(String id, TipoMovimento tipo, long ts, String operador, Metodo metodo, String salaId,
                               String chaveId, TipoChave tipoChave, String reservaId, String titular, String matricula,
                               Integer atrasoMin, String codigo, String detalhe) {
        /** {@code tipos} leva o id da chave ao tipo (principal/reserva), que não fica gravado na movimentação. */
        public static MovimentoDto of(Movimentacao m, Map<String, TipoChave> tipos) {
            return new MovimentoDto(m.getId(), m.getTipo(), m.getCriadoEm().toEpochMilli(), m.getOperador(), m.getMetodo(),
                    m.getSalaId(), m.getChaveId(), m.getChaveId() == null ? null : tipos.get(m.getChaveId()),
                    m.getReservaId(), m.getTitular(), m.getMatricula(), m.getAtrasoMin(), m.getCodigoLido(), m.getDetalhe());
        }
    }

    public record EstadoDto(List<SalaDto> salas, List<ChaveDto> chaves, List<ReservaDto> reservas,
                            List<MovimentoDto> movimentos) {
    }

    public record RetiradaDto(ChaveDto chave, MovimentoDto movimento) {
    }

    public record DevolucaoDto(int atrasoMin, ChaveDto chave, MovimentoDto movimento) {
    }

    /* ---------- requisições ---------- */

    public record RetiradaRequest(
            @NotBlank String chaveId,
            @NotBlank String reservaId,
            /** Matrícula de quem está no balcão, conferida pelo operador. Precisa ser a do titular da reserva. */
            @NotBlank String matricula,
            @NotNull Metodo metodo,
            @Size(max = 60) String operador) {
    }

    public record DevolucaoRequest(@NotBlank String chaveId, @NotNull Metodo metodo, @Size(max = 60) String operador) {
    }

    public record OcorrenciaRequest(
            @NotNull TipoMovimento tipo,
            @NotNull Metodo metodo,
            @Size(max = 60) String operador,
            String salaId,
            String chaveId,
            @Size(max = 100) String titular,
            @Size(max = 20) String matricula,
            @Size(max = 60) String codigo,
            @Size(max = 2000) String detalhe) {
    }

    public record NovaReservaRequest(
            @NotBlank String salaId,
            @NotBlank @Size(max = 100) String titular,
            @NotBlank @Size(max = 20) String matricula,
            @NotBlank @Email @Size(max = 120) String email,
            long inicio,
            long fim) {
    }

    public record NfcRequest(@Size(max = 64) String serial) {
    }

    public record NomeRequest(@NotBlank String nome) {
    }
}
