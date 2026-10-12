package com.felipe.valibank.movimentacao.controller;

import com.felipe.valibank.movimentacao.documentation.ExtratoApi;
import com.felipe.valibank.movimentacao.dto.response.MovimentacaoResponse;
import com.felipe.valibank.movimentacao.service.ExtratoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/contas/{contaId}/extrato")
@RequiredArgsConstructor
public class  ExtratoController implements ExtratoApi {

    private final ExtratoService extratoService;

    @Override
    @GetMapping
    public ResponseEntity<List<MovimentacaoResponse>> consultar(@PathVariable Long contaId) {
        return ResponseEntity.ok(extratoService.consultar(contaId));
    }
}
