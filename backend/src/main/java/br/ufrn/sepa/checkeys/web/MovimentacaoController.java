package br.ufrn.sepa.checkeys.web;

import br.ufrn.sepa.checkeys.service.MovimentacaoService;
import br.ufrn.sepa.checkeys.web.Dtos.DevolucaoDto;
import br.ufrn.sepa.checkeys.web.Dtos.DevolucaoRequest;
import br.ufrn.sepa.checkeys.web.Dtos.MovimentoDto;
import br.ufrn.sepa.checkeys.web.Dtos.OcorrenciaRequest;
import br.ufrn.sepa.checkeys.web.Dtos.RetiradaDto;
import br.ufrn.sepa.checkeys.web.Dtos.RetiradaRequest;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/movimentacoes")
public class MovimentacaoController {

    private final MovimentacaoService movimentacoes;

    public MovimentacaoController(MovimentacaoService movimentacoes) {
        this.movimentacoes = movimentacoes;
    }

    @PostMapping("/retirada")
    @ResponseStatus(HttpStatus.CREATED)
    public RetiradaDto retirar(@Valid @RequestBody RetiradaRequest req) {
        return movimentacoes.retirar(req);
    }

    @PostMapping("/devolucao")
    @ResponseStatus(HttpStatus.CREATED)
    public DevolucaoDto devolver(@Valid @RequestBody DevolucaoRequest req) {
        return movimentacoes.devolver(req);
    }

    @PostMapping("/ocorrencia")
    @ResponseStatus(HttpStatus.CREATED)
    public MovimentoDto ocorrencia(@Valid @RequestBody OcorrenciaRequest req) {
        return movimentacoes.registrarOcorrencia(req);
    }

    @GetMapping
    public List<MovimentoDto> historico(@RequestParam(required = false) String sala,
                                        @RequestParam(required = false) String pessoa,
                                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
                                        @RequestParam(defaultValue = "500") int limite) {
        return movimentacoes.historico(sala, pessoa, data, Math.clamp(limite, 1, 3000));
    }
}
