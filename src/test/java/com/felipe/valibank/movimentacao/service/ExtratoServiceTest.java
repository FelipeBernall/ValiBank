package com.felipe.valibank.movimentacao.service;

import com.felipe.valibank.conta.exception.ContaNaoEncontradaException;
import com.felipe.valibank.conta.repository.ContaRepository;
import com.felipe.valibank.movimentacao.dto.response.MovimentacaoResponse;
import com.felipe.valibank.movimentacao.entity.Movimentacao;
import com.felipe.valibank.movimentacao.entity.TipoMovimentacao;
import com.felipe.valibank.movimentacao.mapper.MovimentacaoMapper;
import com.felipe.valibank.movimentacao.repository.MovimentacaoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExtratoServiceTest {

    @Mock
    private ContaRepository contaRepository;
    @Mock
    private MovimentacaoRepository movimentacaoRepository;
    @Mock
    private MovimentacaoMapper movimentacaoMapper;
    @InjectMocks
    private ExtratoService extratoService;

    @Test
    void deveRetornarMovimentacoesEmOrdemCronologica() {
        Movimentacao deposito = Movimentacao.builder().build();
        Movimentacao saque = Movimentacao.builder().build();
        MovimentacaoResponse depositoResponse = new MovimentacaoResponse(TipoMovimentacao.DEPOSITO, BigDecimal.TEN,
                OffsetDateTime.now().minusHours(1), null, null, null);
        MovimentacaoResponse saqueResponse = new MovimentacaoResponse(TipoMovimentacao.SAQUE, BigDecimal.ONE,
                OffsetDateTime.now(), null, null, null);
        when(contaRepository.existsById(10L)).thenReturn(true);
        when(movimentacaoRepository.findByContaIdOrderByDataMovimentacaoAsc(10L)).thenReturn(List.of(deposito, saque));
        when(movimentacaoMapper.toResponse(deposito)).thenReturn(depositoResponse);
        when(movimentacaoMapper.toResponse(saque)).thenReturn(saqueResponse);

        List<MovimentacaoResponse> resultado = extratoService.consultar(10L);

        assertThat(resultado).containsExactly(depositoResponse, saqueResponse);
        verify(movimentacaoRepository).findByContaIdOrderByDataMovimentacaoAsc(10L);
    }

    @Test
    void deveRetornarListaVaziaParaContaSemMovimentacoes() {
        when(contaRepository.existsById(10L)).thenReturn(true);
        when(movimentacaoRepository.findByContaIdOrderByDataMovimentacaoAsc(10L)).thenReturn(List.of());

        assertThat(extratoService.consultar(10L)).isEmpty();
    }

    @Test
    void deveImpedirConsultaParaContaInexistente() {
        when(contaRepository.existsById(10L)).thenReturn(false);

        assertThatThrownBy(() -> extratoService.consultar(10L))
                .isInstanceOf(ContaNaoEncontradaException.class)
                .hasMessage("Conta não encontrada: 10");
    }
}
