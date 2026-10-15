package com.felipe.valibank.conta.service;

import com.felipe.valibank.cliente.entity.Cliente;
import com.felipe.valibank.cliente.exception.ClienteNaoEncontradoException;
import com.felipe.valibank.cliente.repository.ClienteRepository;
import com.felipe.valibank.conta.dto.request.ContaRequest;
import com.felipe.valibank.conta.dto.response.ContaResponse;
import com.felipe.valibank.conta.entity.Conta;
import com.felipe.valibank.conta.entity.StatusConta;
import com.felipe.valibank.conta.exception.ContaJaExisteException;
import com.felipe.valibank.conta.exception.ContaInativaException;
import com.felipe.valibank.conta.exception.ContaNaoEncontradaException;
import com.felipe.valibank.conta.exception.SaldoInsuficienteException;
import com.felipe.valibank.conta.mapper.ContaMapper;
import com.felipe.valibank.conta.repository.ContaRepository;
import com.felipe.valibank.movimentacao.entity.Movimentacao;
import com.felipe.valibank.movimentacao.entity.TipoMovimentacao;
import com.felipe.valibank.movimentacao.repository.MovimentacaoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class ContaService {

    private final ContaRepository contaRepository;
    private final ClienteRepository clienteRepository;
    private final ContaMapper contaMapper;
    private final MovimentacaoRepository movimentacaoRepository;

    public ContaResponse consultar(Long id) {
        Conta conta = contaRepository.findById(id)
                .orElseThrow(() -> new ContaNaoEncontradaException(id));
        return contaMapper.toResponse(conta);
    }

    @Transactional
    public ContaResponse depositar(Long id, BigDecimal valor) {
        Conta conta = obterContaAtiva(id);

        conta.setSaldo(conta.getSaldo().add(valor));
        movimentacaoRepository.save(Movimentacao.builder()
                .conta(conta)
                .tipo(TipoMovimentacao.DEPOSITO)
                .valor(valor)
                .dataMovimentacao(OffsetDateTime.now())
                .build());

        log.info("Depósito realizado na contaId={} no valor={}", id, valor);
        return contaMapper.toResponse(conta);
    }

    @Transactional
    public ContaResponse sacar(Long id, BigDecimal valor) {
        Conta conta = obterContaAtiva(id);

        if (conta.getSaldo().compareTo(valor) < 0) {
            throw new SaldoInsuficienteException(id);
        }

        conta.setSaldo(conta.getSaldo().subtract(valor));
        movimentacaoRepository.save(Movimentacao.builder()
                .conta(conta)
                .tipo(TipoMovimentacao.SAQUE)
                .valor(valor)
                .dataMovimentacao(OffsetDateTime.now())
                .build());

        log.info("Saque realizado na contaId={} no valor={}", id, valor);
        return contaMapper.toResponse(conta);
    }

    @Transactional
    public ContaResponse abrir(ContaRequest request) {
        Cliente cliente = clienteRepository.findById(request.clienteId())
                .orElseThrow(() -> new ClienteNaoEncontradoException(request.clienteId()));

        if (contaRepository.existsByClienteId(request.clienteId())) {
            throw new ContaJaExisteException();
        }

        Conta conta = Conta.builder()
                .cliente(cliente)
                .numero(contaRepository.proximoNumero())
                .saldo(BigDecimal.ZERO)
                .status(StatusConta.ATIVA)
                .dataAbertura(OffsetDateTime.now())
                .build();

        try {
            Conta contaSalva = contaRepository.save(conta);
            log.info("Conta aberta com numero={} para clienteId={}", contaSalva.getNumero(), request.clienteId());
            return contaMapper.toResponse(contaSalva);
        } catch (DataIntegrityViolationException exception) {
            log.warn("Tentativa de abrir segunda conta para clienteId={}", request.clienteId());
            throw new ContaJaExisteException();
        }
    }

    private Conta obterContaAtiva(Long id) {
        Conta conta = contaRepository.findByIdComBloqueio(id)
                .orElseThrow(() -> new ContaNaoEncontradaException(id));

        if (conta.getStatus() != StatusConta.ATIVA) {
            throw new ContaInativaException(id);
        }
        return conta;
    }
}
