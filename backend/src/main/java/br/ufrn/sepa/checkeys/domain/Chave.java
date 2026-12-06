package br.ufrn.sepa.checkeys.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "chave")
public class Chave {

    @Id
    private String id;

    @Column(name = "sala_id", nullable = false)
    private String salaId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoChave tipo;

    @Column(nullable = false, unique = true)
    private String codigo;

    @Column(name = "nfc_uid", unique = true)
    private String nfcUid;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusChave status = StatusChave.DISPONIVEL;

    /** Reserva de quem está com a chave agora (posse). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reserva_atual_id")
    private Reserva reservaAtual;

    @Column(name = "retirada_em")
    private Instant retiradaEm;

    @Column(name = "operador_retirada")
    private String operadorRetirada;

    @Column(name = "aviso_atraso_enviado_em")
    private Instant avisoAtrasoEnviadoEm;

    protected Chave() {
    }

    public Chave(String id, String salaId, TipoChave tipo, String codigo) {
        this.id = id;
        this.salaId = salaId;
        this.tipo = tipo;
        this.codigo = codigo;
    }

    public boolean emUso() {
        return status == StatusChave.EM_USO && reservaAtual != null;
    }

    /** Em uso depois do fim da reserva de quem está com ela. */
    public boolean atrasadaEm(Instant t) {
        return emUso() && t.isAfter(reservaAtual.getFim());
    }

    public void entregar(Reserva reserva, Instant quando, String operador) {
        this.status = StatusChave.EM_USO;
        this.reservaAtual = reserva;
        this.retiradaEm = quando;
        this.operadorRetirada = operador;
        this.avisoAtrasoEnviadoEm = null;
    }

    public void receberDeVolta() {
        this.status = StatusChave.DISPONIVEL;
        this.reservaAtual = null;
        this.retiradaEm = null;
        this.operadorRetirada = null;
        this.avisoAtrasoEnviadoEm = null;
    }

    public String getId() {
        return id;
    }

    public String getSalaId() {
        return salaId;
    }

    public TipoChave getTipo() {
        return tipo;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getNfcUid() {
        return nfcUid;
    }

    public void setNfcUid(String nfcUid) {
        this.nfcUid = nfcUid;
    }

    public StatusChave getStatus() {
        return status;
    }

    public Reserva getReservaAtual() {
        return reservaAtual;
    }

    public Instant getRetiradaEm() {
        return retiradaEm;
    }

    public String getOperadorRetirada() {
        return operadorRetirada;
    }
}
