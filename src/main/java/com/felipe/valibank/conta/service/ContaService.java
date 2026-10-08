package com.felipe.valibank.conta.service;

import com.felipe.valibank.cliente.entity.Cliente;
import com.felipe.valibank.cliente.exception.ClienteNaoEncontradoException;
import com.felipe.valibank.cliente.repository.ClienteRepository;
import com.felipe.valibank.conta.dto.request.ContaRequest;
import com.felipe.valibank.conta.dto.response.ContaResponse;
import com.felipe.valibank.conta.entity.Conta;
import com.felipe.valibank.conta.entity.StatusConta;
import com.felipe.valibank.conta.exception.ContaJaExisteException;
import com.felipe.valibank.conta.exception.ContaNaoEncontradaException;
import com.felipe.valibank.conta.mapper.ContaMapper;
import com.felipe.valibank.conta.repository.ContaRepository;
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

    public ContaResponse consultar(Long id) {
        Conta conta = contaRepository.findById(id)
                .orElseThrow(() -> new ContaNaoEncontradaException(id));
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
}
