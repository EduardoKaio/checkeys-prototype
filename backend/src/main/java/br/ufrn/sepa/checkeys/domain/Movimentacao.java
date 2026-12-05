package br.ufrn.sepa.checkeys.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Linha do histórico: retirada, devolução ou ocorrência (negada, bloqueada, não reconhecida). */
@Entity
@Table(name = "movimentacao")
public class Movimentacao {

    @Id
    private String id;

    @Column(name = "chave_id")
    private String chaveId;

    @Column(name = "sala_id")
    private String salaId;

    @Column(name = "reserva_id")
    private String reservaId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoMovimento tipo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Metodo metodo;

    @Column(nullable = false)
    private String operador;

    private String titular;

    private String matricula;

    @Column(name = "atraso_min")
    private Integer atrasoMin;

    @Column(name = "codigo_lido")
    private String codigoLido;

    @Column(columnDefinition = "text")
    private String detalhe;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    protected Movimentacao() {
    }

    public Movimentacao(TipoMovimento tipo, Metodo metodo, String operador, Instant criadoEm) {
        this.id = UUID.randomUUID().toString();
        this.tipo = tipo;
        this.metodo = metodo;
        this.operador = operador;
        this.criadoEm = criadoEm;
    }

    public Movimentacao chave(Chave k) {
        this.chaveId = k.getId();
        this.salaId = k.getSalaId();
        return this;
    }

    public Movimentacao reserva(Reserva r) {
        this.reservaId = r.getId();
        this.salaId = r.getSalaId();
        this.titular = r.getTitular();
        this.matricula = r.getMatricula();
        return this;
    }

    public Movimentacao detalhe(String detalhe) {
        this.detalhe = detalhe;
        return this;
    }

    public void setChaveId(String chaveId) {
        this.chaveId = chaveId;
    }

    public void setSalaId(String salaId) {
        this.salaId = salaId;
    }

    public void setTitular(String titular) {
        this.titular = titular;
    }

    public void setMatricula(String matricula) {
        this.matricula = matricula;
    }

    public void setAtrasoMin(Integer atrasoMin) {
        this.atrasoMin = atrasoMin;
    }

    public void setCodigoLido(String codigoLido) {
        this.codigoLido = codigoLido;
    }

    public String getId() {
        return id;
    }

    public String getChaveId() {
        return chaveId;
    }

    public String getSalaId() {
        return salaId;
    }

    public String getReservaId() {
        return reservaId;
    }

    public TipoMovimento getTipo() {
        return tipo;
    }

    public Metodo getMetodo() {
        return metodo;
    }

    public String getOperador() {
        return operador;
    }

    public String getTitular() {
        return titular;
    }

    public String getMatricula() {
        return matricula;
    }

    public Integer getAtrasoMin() {
        return atrasoMin;
    }

    public String getCodigoLido() {
        return codigoLido;
    }

    public String getDetalhe() {
        return detalhe;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }
}
