package com.felipe.valibank.transferencia.service;

import com.felipe.valibank.conta.dto.response.ContaResponse;
import com.felipe.valibank.conta.entity.Conta;
import com.felipe.valibank.conta.entity.StatusConta;
import com.felipe.valibank.conta.exception.ContaInativaException;
import com.felipe.valibank.conta.exception.ContaNaoEncontradaException;
import com.felipe.valibank.conta.exception.SaldoInsuficienteException;
import com.felipe.valibank.conta.mapper.ContaMapper;
import com.felipe.valibank.conta.repository.ContaRepository;
import com.felipe.valibank.movimentacao.entity.Movimentacao;
import com.felipe.valibank.movimentacao.entity.TipoMovimentacao;
import com.felipe.valibank.movimentacao.repository.MovimentacaoRepository;
import com.felipe.valibank.transferencia.dto.request.TransferenciaRequest;
import com.felipe.valibank.transferencia.dto.response.TransferenciaResponse;
import com.felipe.valibank.transferencia.exception.TransferenciaParaMesmaContaException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class TransferenciaService {

    private final ContaRepository contaRepository;
    private final MovimentacaoRepository movimentacaoRepository;
    private final ContaMapper contaMapper;

    @Transactional
    public TransferenciaResponse transferir(TransferenciaRequest request) {
        validarContasDiferentes(request);

        Conta contaOrigem = obterContaAtiva(request.contaOrigemId());
        Conta contaDestino = obterContaAtiva(request.contaDestinoId());

        if (contaOrigem.getSaldo().compareTo(request.valor()) < 0) {
            throw new SaldoInsuficienteException(request.contaOrigemId(), "transferência");
        }

        contaOrigem.setSaldo(contaOrigem.getSaldo().subtract(request.valor()));
        contaDestino.setSaldo(contaDestino.getSaldo().add(request.valor()));
        OffsetDateTime dataMovimentacao = OffsetDateTime.now();

        movimentacaoRepository.save(Movimentacao.builder()
                .conta(contaOrigem)
                .tipo(TipoMovimentacao.TRANSFERENCIA_SAIDA)
                .valor(request.valor())
                .dataMovimentacao(dataMovimentacao)
                .build());
        movimentacaoRepository.save(Movimentacao.builder()
                .conta(contaDestino)
                .tipo(TipoMovimentacao.TRANSFERENCIA_ENTRADA)
                .valor(request.valor())
                .dataMovimentacao(dataMovimentacao)
                .build());

        log.info("Transferência realizada da contaOrigemId={} para contaDestinoId={} no valor={}",
                request.contaOrigemId(), request.contaDestinoId(), request.valor());
        return new TransferenciaResponse(toResponse(contaOrigem), toResponse(contaDestino));
    }

    private void validarContasDiferentes(TransferenciaRequest request) {
        if (request.contaOrigemId().equals(request.contaDestinoId())) {
            throw new TransferenciaParaMesmaContaException(request.contaOrigemId());
        }
    }

    private Conta obterContaAtiva(Long id) {
        Conta conta = contaRepository.findById(id)
                .orElseThrow(() -> new ContaNaoEncontradaException(id));

        if (conta.getStatus() != StatusConta.ATIVA) {
            throw new ContaInativaException(id);
        }
        return conta;
    }

    private ContaResponse toResponse(Conta conta) {
        return contaMapper.toResponse(conta);
    }
}
