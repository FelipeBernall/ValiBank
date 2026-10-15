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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ContaServiceTest {

    @Mock
    private ContaRepository contaRepository;
    @Mock
    private ClienteRepository clienteRepository;
    @Mock
    private ContaMapper contaMapper;
    @Mock
    private MovimentacaoRepository movimentacaoRepository;
    @InjectMocks
    private ContaService contaService;

    @Test
    void deveSacarDeContaAtivaERegistrarMovimentacao() {
        Conta conta = new Conta();
        conta.setSaldo(new BigDecimal("100.00"));
        conta.setStatus(StatusConta.ATIVA);
        ContaResponse response = new ContaResponse(10L, 1000001L, new BigDecimal("49.50"), StatusConta.ATIVA, OffsetDateTime.now(), 1L);
        when(contaRepository.findByIdComBloqueio(10L)).thenReturn(Optional.of(conta));
        when(contaMapper.toResponse(conta)).thenReturn(response);

        ContaResponse resultado = contaService.sacar(10L, new BigDecimal("50.50"));

        ArgumentCaptor<Movimentacao> movimentacaoCaptor = ArgumentCaptor.forClass(Movimentacao.class);
        verify(movimentacaoRepository).save(movimentacaoCaptor.capture());
        assertThat(resultado).isEqualTo(response);
        assertThat(conta.getSaldo()).isEqualByComparingTo("49.50");
        assertThat(movimentacaoCaptor.getValue().getConta()).isSameAs(conta);
        assertThat(movimentacaoCaptor.getValue().getTipo()).isEqualTo(TipoMovimentacao.SAQUE);
        assertThat(movimentacaoCaptor.getValue().getValor()).isEqualByComparingTo("50.50");
    }

    @Test
    void deveImpedirSaqueComSaldoInsuficiente() {
        Conta conta = new Conta();
        conta.setSaldo(new BigDecimal("20.00"));
        conta.setStatus(StatusConta.ATIVA);
        when(contaRepository.findByIdComBloqueio(10L)).thenReturn(Optional.of(conta));

        assertThatThrownBy(() -> contaService.sacar(10L, new BigDecimal("50.00")))
                .isInstanceOf(SaldoInsuficienteException.class)
                .hasMessage("Saldo insuficiente para saque na conta: 10");

        assertThat(conta.getSaldo()).isEqualByComparingTo("20.00");
        verify(movimentacaoRepository, never()).save(any());
    }

    @Test
    void deveImpedirSaqueEmContaInexistente() {
        when(contaRepository.findByIdComBloqueio(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> contaService.sacar(10L, BigDecimal.TEN))
                .isInstanceOf(ContaNaoEncontradaException.class)
                .hasMessage("Conta não encontrada: 10");

        verify(movimentacaoRepository, never()).save(any());
    }

    @Test
    void deveImpedirSaqueEmContaInativa() {
        Conta conta = new Conta();
        conta.setSaldo(BigDecimal.TEN);
        conta.setStatus(StatusConta.INATIVA);
        when(contaRepository.findByIdComBloqueio(10L)).thenReturn(Optional.of(conta));

        assertThatThrownBy(() -> contaService.sacar(10L, BigDecimal.TEN))
                .isInstanceOf(ContaInativaException.class)
                .hasMessage("Conta inativa: 10");

        assertThat(conta.getSaldo()).isEqualByComparingTo(BigDecimal.TEN);
        verify(movimentacaoRepository, never()).save(any());
    }

    @Test
    void deveDepositarEmContaAtivaERegistrarMovimentacao() {
        Conta conta = new Conta();
        conta.setSaldo(new BigDecimal("100.00"));
        conta.setStatus(StatusConta.ATIVA);
        ContaResponse response = new ContaResponse(10L, 1000001L, new BigDecimal("150.50"), StatusConta.ATIVA, OffsetDateTime.now(), 1L);
        when(contaRepository.findByIdComBloqueio(10L)).thenReturn(Optional.of(conta));
        when(contaMapper.toResponse(conta)).thenReturn(response);

        ContaResponse resultado = contaService.depositar(10L, new BigDecimal("50.50"));

        ArgumentCaptor<Movimentacao> movimentacaoCaptor = ArgumentCaptor.forClass(Movimentacao.class);
        verify(movimentacaoRepository).save(movimentacaoCaptor.capture());
        assertThat(resultado).isEqualTo(response);
        assertThat(conta.getSaldo()).isEqualByComparingTo("150.50");
        assertThat(movimentacaoCaptor.getValue().getConta()).isSameAs(conta);
        assertThat(movimentacaoCaptor.getValue().getTipo()).isEqualTo(TipoMovimentacao.DEPOSITO);
        assertThat(movimentacaoCaptor.getValue().getValor()).isEqualByComparingTo("50.50");
        assertThat(movimentacaoCaptor.getValue().getDataMovimentacao()).isNotNull();
    }

    @Test
    void deveImpedirDepositoEmContaInexistente() {
        when(contaRepository.findByIdComBloqueio(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> contaService.depositar(10L, BigDecimal.TEN))
                .isInstanceOf(ContaNaoEncontradaException.class)
                .hasMessage("Conta não encontrada: 10");

        verify(movimentacaoRepository, never()).save(any());
    }

    @Test
    void deveImpedirDepositoEmContaInativa() {
        Conta conta = new Conta();
        conta.setSaldo(BigDecimal.TEN);
        conta.setStatus(StatusConta.INATIVA);
        when(contaRepository.findByIdComBloqueio(10L)).thenReturn(Optional.of(conta));

        assertThatThrownBy(() -> contaService.depositar(10L, BigDecimal.TEN))
                .isInstanceOf(ContaInativaException.class)
                .hasMessage("Conta inativa: 10");

        assertThat(conta.getSaldo()).isEqualByComparingTo(BigDecimal.TEN);
        verify(movimentacaoRepository, never()).save(any());
    }

    @Test
    void deveConsultarContaExistente() {
        Conta conta = new Conta();
        ContaResponse response = new ContaResponse(10L, 1000001L, BigDecimal.TEN, StatusConta.ATIVA, OffsetDateTime.now(), 1L);
        when(contaRepository.findById(10L)).thenReturn(Optional.of(conta));
        when(contaMapper.toResponse(conta)).thenReturn(response);

        ContaResponse resultado = contaService.consultar(10L);

        assertThat(resultado).isEqualTo(response);
    }

    @Test
    void deveImpedirConsultaDeContaInexistente() {
        when(contaRepository.findById(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> contaService.consultar(10L))
                .isInstanceOf(ContaNaoEncontradaException.class)
                .hasMessage("Conta não encontrada: 10");
    }

    @Test
    void deveAbrirContaParaClienteExistenteComDadosIniciais() {
        ContaRequest request = new ContaRequest(1L);
        Cliente cliente = new Cliente();
        ContaResponse response = new ContaResponse(10L, 1000001L, BigDecimal.ZERO, StatusConta.ATIVA, OffsetDateTime.now(), 1L);
        when(clienteRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(contaRepository.existsByClienteId(1L)).thenReturn(false);
        when(contaRepository.proximoNumero()).thenReturn(1000001L);
        when(contaRepository.save(any(Conta.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(contaMapper.toResponse(any(Conta.class))).thenReturn(response);

        ContaResponse resultado = contaService.abrir(request);

        ArgumentCaptor<Conta> contaCaptor = ArgumentCaptor.forClass(Conta.class);
        verify(contaRepository).save(contaCaptor.capture());
        assertThat(resultado).isEqualTo(response);
        Conta contaCriada = contaCaptor.getValue();
        assertThat(contaCriada.getCliente()).isSameAs(cliente);
        assertThat(contaCriada.getNumero()).isEqualTo(1000001L);
        assertThat(contaCriada.getSaldo()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(contaCriada.getStatus()).isEqualTo(StatusConta.ATIVA);
        assertThat(contaCriada.getDataAbertura()).isNotNull();
    }

    @Test
    void deveImpedirAberturaParaClienteInexistente() {
        when(clienteRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> contaService.abrir(new ContaRequest(1L)))
                .isInstanceOf(ClienteNaoEncontradoException.class)
                .hasMessage("Cliente não encontrado: 1");

        verify(contaRepository, never()).save(any());
    }

    @Test
    void deveImpedirSegundaContaParaMesmoCliente() {
        Cliente cliente = new Cliente();
        when(clienteRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(contaRepository.existsByClienteId(1L)).thenReturn(true);

        assertThatThrownBy(() -> contaService.abrir(new ContaRequest(1L)))
                .isInstanceOf(ContaJaExisteException.class)
                .hasMessage("O cliente já possui uma conta cadastrada");

        verify(contaRepository, never()).save(any());
    }
}
