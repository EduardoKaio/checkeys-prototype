package br.ufrn.sepa.checkeys.web;

import br.ufrn.sepa.checkeys.service.RegraException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

/** Erros saem como ProblemDetail com {@code codigo} (para o app decidir a tela) e {@code detail} (para o operador). */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(RegraException.class)
    ProblemDetail regra(RegraException e) {
        ProblemDetail p = ProblemDetail.forStatusAndDetail(e.getStatus(), e.getMessage());
        p.setProperty("codigo", e.getCodigo());
        return p;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail invalido(MethodArgumentNotValidException e) {
        String campos = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + " " + f.getDefaultMessage())
                .collect(Collectors.joining("; "));
        ProblemDetail p = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Dados inválidos: " + campos);
        p.setProperty("codigo", "dados_invalidos");
        return p;
    }
}
