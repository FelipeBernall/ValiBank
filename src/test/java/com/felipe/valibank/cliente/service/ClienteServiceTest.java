package com.felipe.valibank.cliente.service;

import com.felipe.valibank.cliente.dto.request.ClienteRequest;
import com.felipe.valibank.cliente.dto.response.ClienteResponse;
import com.felipe.valibank.cliente.entity.Cliente;
import com.felipe.valibank.cliente.exception.ClienteJaExisteException;
import com.felipe.valibank.cliente.mapper.ClienteMapper;
import com.felipe.valibank.cliente.repository.ClienteRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClienteServiceTest {

    @Mock
    private ClienteRepository clienteRepository;
    @Mock
    private ClienteMapper clienteMapper;
    @InjectMocks
    private ClienteService clienteService;

    @Test
    void deveCadastrarClienteQuandoCpfEEmailSaoUnicos() {
        ClienteRequest request = request();
        Cliente cliente = new Cliente();
        ClienteResponse response = new ClienteResponse(1L, "Maria Silva", "52998224725", "maria@email.com", "11999999999", LocalDate.of(1990, 1, 1), OffsetDateTime.now());
        when(clienteRepository.existsByCpf("52998224725")).thenReturn(false);
        when(clienteRepository.existsByEmailIgnoreCase("maria@email.com")).thenReturn(false);
        when(clienteMapper.toEntity(new ClienteRequest(
                "Maria Silva", "52998224725", "maria@email.com", "11999999999", LocalDate.of(1990, 1, 1)
        ))).thenReturn(cliente);
        when(clienteRepository.save(cliente)).thenReturn(cliente);
        when(clienteMapper.toResponse(cliente)).thenReturn(response);

        ClienteResponse resultado = clienteService.cadastrar(request);

        assertThat(resultado).isEqualTo(response);
        verify(clienteRepository).save(cliente);
    }

    @Test
    void deveImpedirCadastroComCpfDuplicado() {
        ClienteRequest request = request();
        when(clienteRepository.existsByCpf("52998224725")).thenReturn(true);

        assertThatThrownBy(() -> clienteService.cadastrar(request))
                .isInstanceOf(ClienteJaExisteException.class)
                .hasMessage("Já existe cliente cadastrado com este CPF");

        verify(clienteRepository, never()).save(any());
    }

    @Test
    void deveImpedirCadastroComEmailDuplicado() {
        ClienteRequest request = request();
        when(clienteRepository.existsByCpf("52998224725")).thenReturn(false);
        when(clienteRepository.existsByEmailIgnoreCase("maria@email.com")).thenReturn(true);

        assertThatThrownBy(() -> clienteService.cadastrar(request))
                .isInstanceOf(ClienteJaExisteException.class)
                .hasMessage("Já existe cliente cadastrado com este e-mail");

        verify(clienteRepository, never()).save(any());
    }

    private ClienteRequest request() {
        return new ClienteRequest("Maria Silva", "529.982.247-25", "maria@email.com", "11999999999", LocalDate.of(1990, 1, 1));
    }
}
