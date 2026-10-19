package com.felipe.valibank.transferencia.service;

import com.felipe.valibank.conta.dto.response.ContaResponse;
import com.felipe.valibank.conta.entity.Conta;
import com.felipe.valibank.conta.entity.StatusConta;
import com.felipe.valibank.conta.exception.ContaInativaException;
import com.felipe.valibank.conta.exception.SaldoInsuficienteException;
import com.felipe.valibank.conta.mapper.ContaMapper;
import com.felipe.valibank.conta.repository.ContaRepository;
import com.felipe.valibank.movimentacao.entity.Movimentacao;
import com.felipe.valibank.movimentacao.entity.TipoMovimentacao;
import com.felipe.valibank.movimentacao.repository.MovimentacaoRepository;
import com.felipe.valibank.transferencia.dto.request.TransferenciaRequest;
import com.felipe.valibank.transferencia.dto.response.TransferenciaResponse;
import com.felipe.valibank.transferencia.exception.TransferenciaParaMesmaContaException;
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
class TransferenciaServiceTest {

    @Mock
    private ContaRepository contaRepository;
    @Mock
    private MovimentacaoRepository movimentacaoRepository;
    @Mock
    private ContaMapper contaMapper;
    @InjectMocks
    private TransferenciaService transferenciaService;

    @Test
    void deveTransferirEntreContasAtivasERegistrarDuasMovimentacoes() {
        Conta origem = contaAtiva("100.00");
        Conta destino = contaAtiva("20.00");
        TransferenciaRequest request = new TransferenciaRequest(1L, 2L, new BigDecimal("50.00"));
        ContaResponse origemResponse = response(1L, "50.00");
        ContaResponse destinoResponse = response(2L, "70.00");
        when(contaRepository.findByIdComBloqueio(1L)).thenReturn(Optional.of(origem));
        when(contaRepository.findByIdComBloqueio(2L)).thenReturn(Optional.of(destino));
        when(contaMapper.toResponse(origem)).thenReturn(origemResponse);
        when(contaMapper.toResponse(destino)).thenReturn(destinoResponse);

        TransferenciaResponse resultado = transferenciaService.transferir(request);

        ArgumentCaptor<Movimentacao> movimentacoes = ArgumentCaptor.forClass(Movimentacao.class);
        verify(movimentacaoRepository, org.mockito.Mockito.times(2)).save(movimentacoes.capture());
        assertThat(resultado.transferenciaId()).isNotNull();
        assertThat(resultado.contaOrigem()).isEqualTo(origemResponse);
        assertThat(resultado.contaDestino()).isEqualTo(destinoResponse);
        assertThat(origem.getSaldo()).isEqualByComparingTo("50.00");
        assertThat(destino.getSaldo()).isEqualByComparingTo("70.00");
        assertThat(movimentacoes.getAllValues())
                .extracting(Movimentacao::getConta, Movimentacao::getContaOrigem, Movimentacao::getContaDestino,
                        Movimentacao::getTipo, Movimentacao::getValor, Movimentacao::getTransferenciaId)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(origem, origem, destino, TipoMovimentacao.TRANSFERENCIA_SAIDA,
                                new BigDecimal("50.00"), resultado.transferenciaId()),
                        org.assertj.core.groups.Tuple.tuple(destino, origem, destino, TipoMovimentacao.TRANSFERENCIA_ENTRADA,
                                new BigDecimal("50.00"), resultado.transferenciaId()));
    }

    @Test
    void deveImpedirTransferenciaComSaldoInsuficienteSemAlterarSaldosOuMovimentacoes() {
        Conta origem = contaAtiva("20.00");
        Conta destino = contaAtiva("10.00");
        when(contaRepository.findByIdComBloqueio(1L)).thenReturn(Optional.of(origem));
        when(contaRepository.findByIdComBloqueio(2L)).thenReturn(Optional.of(destino));

        assertThatThrownBy(() -> transferenciaService.transferir(new TransferenciaRequest(1L, 2L, new BigDecimal("50.00"))))
                .isInstanceOf(SaldoInsuficienteException.class)
                .hasMessage("Saldo insuficiente para transferência na conta: 1");

        assertThat(origem.getSaldo()).isEqualByComparingTo("20.00");
        assertThat(destino.getSaldo()).isEqualByComparingTo("10.00");
        verify(movimentacaoRepository, never()).save(any());
    }

    @Test
    void deveImpedirTransferenciaParaMesmaContaSemAlteracoes() {
        assertThatThrownBy(() -> transferenciaService.transferir(new TransferenciaRequest(1L, 1L, BigDecimal.TEN)))
                .isInstanceOf(TransferenciaParaMesmaContaException.class)
                .hasMessage("A conta de origem e destino devem ser diferentes: 1");

        verify(contaRepository, never()).findByIdComBloqueio(any());
        verify(movimentacaoRepository, never()).save(any());
    }

    @Test
    void deveImpedirTransferenciaParaContaInativaSemAlteracoes() {
        Conta origem = contaAtiva("100.00");
        Conta destino = contaAtiva("20.00");
        destino.setStatus(StatusConta.INATIVA);
        when(contaRepository.findByIdComBloqueio(1L)).thenReturn(Optional.of(origem));
        when(contaRepository.findByIdComBloqueio(2L)).thenReturn(Optional.of(destino));

        assertThatThrownBy(() -> transferenciaService.transferir(new TransferenciaRequest(1L, 2L, BigDecimal.TEN)))
                .isInstanceOf(ContaInativaException.class)
                .hasMessage("Conta inativa: 2");

        assertThat(origem.getSaldo()).isEqualByComparingTo("100.00");
        assertThat(destino.getSaldo()).isEqualByComparingTo("20.00");
        verify(movimentacaoRepository, never()).save(any());
    }

    private Conta contaAtiva(String saldo) {
        Conta conta = new Conta();
        conta.setSaldo(new BigDecimal(saldo));
        conta.setStatus(StatusConta.ATIVA);
        return conta;
    }

    private ContaResponse response(Long id, String saldo) {
        return new ContaResponse(id, 1000000L + id, new BigDecimal(saldo), StatusConta.ATIVA, OffsetDateTime.now(), id);
    }
}
