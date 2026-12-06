package br.ufrn.sepa.checkeys.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Reserva simulada do Módulo de Reservas: quem pode retirar a chave da sala e em que horário. */
@Entity
@Table(name = "reserva")
public class Reserva {

    @Id
    private String id;

    @Column(name = "sala_id", nullable = false)
    private String salaId;

    @Column(nullable = false)
    private String titular;

    @Column(nullable = false)
    private String matricula;

    @Column(name = "email_titular", nullable = false)
    private String emailTitular;

    @Column(nullable = false)
    private Instant inicio;

    @Column(nullable = false)
    private Instant fim;

    @Column(nullable = false)
    private String recorrencia = "Única";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusReserva status = StatusReserva.CONFIRMADA;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrigemReserva origem = OrigemReserva.EXEMPLO;

    protected Reserva() {
    }

    public Reserva(String salaId, String titular, String matricula, String emailTitular, Instant inicio, Instant fim,
                   String recorrencia, StatusReserva status, OrigemReserva origem) {
        this.id = UUID.randomUUID().toString();
        this.salaId = salaId;
        this.titular = titular;
        this.matricula = matricula;
        this.emailTitular = emailTitular;
        this.inicio = inicio;
        this.fim = fim;
        this.recorrencia = recorrencia;
        this.status = status;
        this.origem = origem;
    }

    /** Confirmada e dentro do horário no instante {@code t}. */
    public boolean ativaEm(Instant t) {
        return status == StatusReserva.CONFIRMADA && !inicio.isAfter(t) && t.isBefore(fim);
    }

    public boolean sobrepoe(Reserva outra) {
        return salaId.equals(outra.salaId) && inicio.isBefore(outra.fim) && outra.inicio.isBefore(fim);
    }

    public void cancelar() {
        this.status = StatusReserva.CANCELADA;
    }

    public String getId() {
        return id;
    }

    public String getSalaId() {
        return salaId;
    }

    public String getTitular() {
        return titular;
    }

    public String getMatricula() {
        return matricula;
    }

    public String getEmailTitular() {
        return emailTitular;
    }

    public Instant getInicio() {
        return inicio;
    }

    public Instant getFim() {
        return fim;
    }

    public String getRecorrencia() {
        return recorrencia;
    }

    public StatusReserva getStatus() {
        return status;
    }

    public OrigemReserva getOrigem() {
        return origem;
    }
}
