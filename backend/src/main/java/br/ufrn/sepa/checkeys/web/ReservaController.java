package br.ufrn.sepa.checkeys.web;

import br.ufrn.sepa.checkeys.service.ReservaService;
import br.ufrn.sepa.checkeys.web.Dtos.NovaReservaRequest;
import br.ufrn.sepa.checkeys.web.Dtos.ReservaDto;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/reservas")
public class ReservaController {

    private final ReservaService reservas;

    public ReservaController(ReservaService reservas) {
        this.reservas = reservas;
    }

    @GetMapping
    public List<ReservaDto> doDia(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data) {
        return reservas.doDia(data);
    }

    /** Reserva confirmada para a sala neste momento; 204 se não houver. */
    @GetMapping("/ativa")
    public ResponseEntity<ReservaDto> ativa(@RequestParam String sala) {
        return reservas.ativa(sala).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReservaDto criar(@Valid @RequestBody NovaReservaRequest req) {
        return reservas.criar(req);
    }

    @PostMapping("/{id}/cancelar")
    public ReservaDto cancelar(@PathVariable String id) {
        return reservas.cancelar(id);
    }

    @PostMapping("/exemplos")
    public List<ReservaDto> gerarExemplos() {
        return reservas.gerarExemplos();
    }
}
