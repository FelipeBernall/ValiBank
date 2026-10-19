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
import java.util.UUID;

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

        ContasDaTransferencia contas = obterContasAtivasComBloqueio(request);
        Conta contaOrigem = contas.origem();
        Conta contaDestino = contas.destino();

        if (contaOrigem.getSaldo().compareTo(request.valor()) < 0) {
            throw new SaldoInsuficienteException(request.contaOrigemId(), "transferência");
        }

        contaOrigem.setSaldo(contaOrigem.getSaldo().subtract(request.valor()));
        contaDestino.setSaldo(contaDestino.getSaldo().add(request.valor()));
        OffsetDateTime dataMovimentacao = OffsetDateTime.now();
        UUID transferenciaId = UUID.randomUUID();

        movimentacaoRepository.save(Movimentacao.builder()
                .conta(contaOrigem)
                .contaOrigem(contaOrigem)
                .contaDestino(contaDestino)
                .transferenciaId(transferenciaId)
                .tipo(TipoMovimentacao.TRANSFERENCIA_SAIDA)
                .valor(request.valor())
                .dataMovimentacao(dataMovimentacao)
                .build());
        movimentacaoRepository.save(Movimentacao.builder()
                .conta(contaDestino)
                .contaOrigem(contaOrigem)
                .contaDestino(contaDestino)
                .transferenciaId(transferenciaId)
                .tipo(TipoMovimentacao.TRANSFERENCIA_ENTRADA)
                .valor(request.valor())
                .dataMovimentacao(dataMovimentacao)
                .build());

        log.info("Transferência realizada da contaOrigemId={} para contaDestinoId={} no valor={}",
                request.contaOrigemId(), request.contaDestinoId(), request.valor());
        return new TransferenciaResponse(transferenciaId, toResponse(contaOrigem), toResponse(contaDestino));
    }

    private void validarContasDiferentes(TransferenciaRequest request) {
        if (request.contaOrigemId().equals(request.contaDestinoId())) {
            throw new TransferenciaParaMesmaContaException(request.contaOrigemId());
        }
    }

    private ContasDaTransferencia obterContasAtivasComBloqueio(TransferenciaRequest request) {
        Long primeiroId = Math.min(request.contaOrigemId(), request.contaDestinoId());
        Long segundoId = Math.max(request.contaOrigemId(), request.contaDestinoId());

        Conta primeiraConta = obterContaComBloqueio(primeiroId);
        Conta segundaConta = obterContaComBloqueio(segundoId);
        Conta contaOrigem = request.contaOrigemId().equals(primeiroId) ? primeiraConta : segundaConta;
        Conta contaDestino = request.contaDestinoId().equals(primeiroId) ? primeiraConta : segundaConta;

        validarContaAtiva(contaOrigem, request.contaOrigemId());
        validarContaAtiva(contaDestino, request.contaDestinoId());
        return new ContasDaTransferencia(contaOrigem, contaDestino);
    }

    private Conta obterContaComBloqueio(Long id) {
        return contaRepository.findByIdComBloqueio(id)
                .orElseThrow(() -> new ContaNaoEncontradaException(id));
    }

    private void validarContaAtiva(Conta conta, Long id) {
        if (conta.getStatus() != StatusConta.ATIVA) {
            throw new ContaInativaException(id);
        }
    }

    private ContaResponse toResponse(Conta conta) {
        return contaMapper.toResponse(conta);
    }

    private record ContasDaTransferencia(Conta origem, Conta destino) {
    }
}
