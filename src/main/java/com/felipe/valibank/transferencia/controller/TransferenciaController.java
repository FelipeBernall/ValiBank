package com.felipe.valibank.transferencia.controller;

import com.felipe.valibank.transferencia.documentation.TransferenciaApi;
import com.felipe.valibank.transferencia.dto.request.TransferenciaRequest;
import com.felipe.valibank.transferencia.dto.response.TransferenciaResponse;
import com.felipe.valibank.transferencia.service.TransferenciaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/transferencias")
@RequiredArgsConstructor
public class TransferenciaController implements TransferenciaApi {

    private final TransferenciaService transferenciaService;

    @Override
    @PostMapping
    public ResponseEntity<TransferenciaResponse> transferir(@Valid @RequestBody TransferenciaRequest request) {
        return ResponseEntity.ok(transferenciaService.transferir(request));
    }
}
