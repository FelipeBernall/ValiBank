package com.felipe.valibank.exception;

import com.felipe.valibank.cliente.exception.ClienteNaoEncontradoException;
import com.felipe.valibank.cliente.exception.ClienteJaExisteException;
import com.felipe.valibank.conta.exception.ContaJaExisteException;
import com.felipe.valibank.conta.exception.ContaInativaException;
import com.felipe.valibank.conta.exception.ContaNaoEncontradaException;
import com.felipe.valibank.conta.exception.SaldoInsuficienteException;
import com.felipe.valibank.transferencia.exception.TransferenciaParaMesmaContaException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.OffsetDateTime;
import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(MethodArgumentNotValidException exception) {
        List<String> erros = exception.getBindingResult().getFieldErrors().stream()
                .map(this::formatarErro)
                .toList();
        return resposta(HttpStatus.BAD_REQUEST, "Dados da requisição são inválidos", erros);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleHttpMessageNotReadable(HttpMessageNotReadableException exception) {
        return resposta(HttpStatus.BAD_REQUEST, "Corpo da requisição inválido", List.of());
    }

    @ExceptionHandler(ClienteJaExisteException.class)
    public ResponseEntity<ApiErrorResponse> handleClienteJaExiste(ClienteJaExisteException exception) {
        return resposta(HttpStatus.CONFLICT, exception.getMessage(), List.of());
    }

    @ExceptionHandler(ClienteNaoEncontradoException.class)
    public ResponseEntity<ApiErrorResponse> handleClienteNaoEncontrado(ClienteNaoEncontradoException exception) {
        return resposta(HttpStatus.NOT_FOUND, exception.getMessage(), List.of());
    }

    @ExceptionHandler(ContaJaExisteException.class)
    public ResponseEntity<ApiErrorResponse> handleContaJaExiste(ContaJaExisteException exception) {
        return resposta(HttpStatus.CONFLICT, exception.getMessage(), List.of());
    }

    @ExceptionHandler(ContaNaoEncontradaException.class)
    public ResponseEntity<ApiErrorResponse> handleContaNaoEncontrada(ContaNaoEncontradaException exception) {
        return resposta(HttpStatus.NOT_FOUND, exception.getMessage(), List.of());
    }

    @ExceptionHandler(ContaInativaException.class)
    public ResponseEntity<ApiErrorResponse> handleContaInativa(ContaInativaException exception) {
        return resposta(HttpStatus.UNPROCESSABLE_CONTENT, exception.getMessage(), List.of());
    }

    @ExceptionHandler(SaldoInsuficienteException.class)
    public ResponseEntity<ApiErrorResponse> handleSaldoInsuficiente(SaldoInsuficienteException exception) {
        return resposta(HttpStatus.UNPROCESSABLE_CONTENT, exception.getMessage(), List.of());
    }

    @ExceptionHandler(TransferenciaParaMesmaContaException.class)
    public ResponseEntity<ApiErrorResponse> handleTransferenciaParaMesmaConta(TransferenciaParaMesmaContaException exception) {
        return resposta(HttpStatus.BAD_REQUEST, exception.getMessage(), List.of());
    }

    private String formatarErro(FieldError erro) {
        return erro.getField() + ": " + erro.getDefaultMessage();
    }

    private ResponseEntity<ApiErrorResponse> resposta(HttpStatus status, String mensagem, List<String> erros) {
        ApiErrorResponse response = new ApiErrorResponse(OffsetDateTime.now(), status.value(), mensagem, erros);
        return ResponseEntity.status(status).body(response);
    }
}
