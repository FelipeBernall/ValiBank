package com.felipe.valibank.conta.controller;

import com.felipe.valibank.conta.documentation.ContaApi;
import com.felipe.valibank.conta.dto.request.ContaRequest;
import com.felipe.valibank.conta.dto.request.DepositoRequest;
import com.felipe.valibank.conta.dto.request.SaqueRequest;
import com.felipe.valibank.conta.dto.response.ContaResponse;
import com.felipe.valibank.conta.service.ContaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/contas")
@RequiredArgsConstructor
public class ContaController implements ContaApi {

    private final ContaService contaService;

    @Override
    @GetMapping("/{id}")
    public ResponseEntity<ContaResponse> consultar(@PathVariable Long id) {
        return ResponseEntity.ok(contaService.consultar(id));
    }

    @Override
    @PostMapping("/{id}/depositos")
    public ResponseEntity<ContaResponse> depositar(@PathVariable Long id, @Valid @RequestBody DepositoRequest request) {
        return ResponseEntity.ok(contaService.depositar(id, request.valor()));
    }

    @Override
    @PostMapping("/{id}/saques")
    public ResponseEntity<ContaResponse> sacar(@PathVariable Long id, @Valid @RequestBody SaqueRequest request) {
        return ResponseEntity.ok(contaService.sacar(id, request.valor()));
    }

    @Override
    @PostMapping
    public ResponseEntity<ContaResponse> abrir(@Valid @RequestBody ContaRequest request) {
        ContaResponse response = contaService.abrir(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
