package com.felipe.valibank.movimentacao.service;

import com.felipe.valibank.conta.exception.ContaNaoEncontradaException;
import com.felipe.valibank.conta.repository.ContaRepository;
import com.felipe.valibank.movimentacao.dto.response.MovimentacaoResponse;
import com.felipe.valibank.movimentacao.mapper.MovimentacaoMapper;
import com.felipe.valibank.movimentacao.repository.MovimentacaoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ExtratoService {

    private final ContaRepository contaRepository;
    private final MovimentacaoRepository movimentacaoRepository;
    private final MovimentacaoMapper movimentacaoMapper;

    @Transactional(readOnly = true)
    public List<MovimentacaoResponse> consultar(Long contaId) {
        if (!contaRepository.existsById(contaId)) {
            throw new ContaNaoEncontradaException(contaId);
        }

        return movimentacaoRepository.findByContaIdOrderByDataMovimentacaoAsc(contaId).stream()
                .map(movimentacaoMapper::toResponse)
                .toList();
    }
}
