package br.ufrn.sepa.checkeys.web;

import br.ufrn.sepa.checkeys.service.ChaveService;
import br.ufrn.sepa.checkeys.service.DemoService;
import br.ufrn.sepa.checkeys.service.EstadoService;
import br.ufrn.sepa.checkeys.web.Dtos.ChaveDto;
import br.ufrn.sepa.checkeys.web.Dtos.EstadoDto;
import br.ufrn.sepa.checkeys.web.Dtos.NfcRequest;
import br.ufrn.sepa.checkeys.web.Dtos.NomeRequest;
import br.ufrn.sepa.checkeys.web.Dtos.SalaDto;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ChaveController {

    private final ChaveService chaves;
    private final EstadoService estado;
    private final DemoService demo;

    public ChaveController(ChaveService chaves, EstadoService estado, DemoService demo) {
        this.chaves = chaves;
        this.estado = estado;
        this.demo = demo;
    }

    /** Salas, chaves, reservas e histórico recente: carga inicial e atualização periódica do app. */
    @GetMapping("/estado")
    public EstadoDto estado() {
        return estado.estado();
    }

    @GetMapping("/chaves")
    public List<ChaveDto> listar() {
        return chaves.listar();
    }

    @GetMapping("/chaves/codigo/{codigo}")
    public ChaveDto porCodigo(@PathVariable String codigo) {
        return chaves.porCodigo(codigo);
    }

    @PutMapping("/chaves/{id}/codigo")
    public ChaveDto novoCodigo(@PathVariable String id) {
        return chaves.novoCodigo(id);
    }

    @PutMapping("/chaves/{id}/nfc")
    public ChaveDto vincularNfc(@PathVariable String id, @Valid @RequestBody NfcRequest req) {
        return chaves.vincularNfc(id, req.serial());
    }

    @PutMapping("/salas/{id}")
    public SalaDto renomearSala(@PathVariable String id, @Valid @RequestBody NomeRequest req) {
        return chaves.renomearSala(id, req.nome());
    }

    /** Volta ao cenário de demonstração (Ajustes > Restaurar dados de exemplo). */
    @PostMapping("/demo/restaurar")
    public EstadoDto restaurar() {
        demo.restaurar();
        return estado.estado();
    }
}
