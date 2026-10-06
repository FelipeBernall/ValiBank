package com.felipe.valibank.cliente.service;

import com.felipe.valibank.cliente.dto.request.ClienteRequest;
import com.felipe.valibank.cliente.dto.response.ClienteResponse;
import com.felipe.valibank.cliente.entity.Cliente;
import com.felipe.valibank.cliente.exception.ClienteJaExisteException;
import com.felipe.valibank.cliente.mapper.ClienteMapper;
import com.felipe.valibank.cliente.repository.ClienteRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ClienteService {

    private final ClienteRepository clienteRepository;
    private final ClienteMapper clienteMapper;

    @Transactional
    public ClienteResponse cadastrar(ClienteRequest request) {
        String cpf = normalizarCpf(request.cpf());
        String email = request.email().trim().toLowerCase();
        String telefone = normalizarTelefone(request.telefone());

        validarDuplicidade(cpf, email);
        Cliente cliente = clienteMapper.toEntity(new ClienteRequest(
                request.nome().trim(), cpf, email, telefone, request.dataNascimento()
        ));

        try {
            Cliente clienteSalvo = clienteRepository.save(cliente);
            log.info("Cliente cadastrado com id={}", clienteSalvo.getId());
            return clienteMapper.toResponse(clienteSalvo);
        } catch (DataIntegrityViolationException exception) {
            log.warn("Conflito ao cadastrar cliente com cpf={}", cpf);
            throw new ClienteJaExisteException("CPF ou e-mail");
        }
    }

    private void validarDuplicidade(String cpf, String email) {
        if (clienteRepository.existsByCpf(cpf)) {
            throw new ClienteJaExisteException("CPF");
        }
        if (clienteRepository.existsByEmailIgnoreCase(email)) {
            throw new ClienteJaExisteException("e-mail");
        }
    }

    private String normalizarCpf(String cpf) {
        return cpf.replaceAll("\\D", "");
    }

    private String normalizarTelefone(String telefone) {
        return telefone.replaceAll("\\D", "");
    }
}
