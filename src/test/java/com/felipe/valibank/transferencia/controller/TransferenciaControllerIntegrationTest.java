package com.felipe.valibank.transferencia.controller;

import com.felipe.valibank.cliente.entity.Cliente;
import com.felipe.valibank.cliente.repository.ClienteRepository;
import com.felipe.valibank.conta.entity.Conta;
import com.felipe.valibank.conta.entity.StatusConta;
import com.felipe.valibank.conta.repository.ContaRepository;
import com.felipe.valibank.movimentacao.entity.Movimentacao;
import com.felipe.valibank.movimentacao.entity.TipoMovimentacao;
import com.felipe.valibank.movimentacao.repository.MovimentacaoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class TransferenciaControllerIntegrationTest {

    private static final AtomicLong NUMERO_CONTA = new AtomicLong(1000000L);

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine")
            .withDatabaseName("valibank_test")
            .withUsername("valibank")
            .withPassword("valibank");

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ContaRepository contaRepository;
    @Autowired
    private ClienteRepository clienteRepository;
    @Autowired
    private MovimentacaoRepository movimentacaoRepository;

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @BeforeEach
    void limparBanco() {
        movimentacaoRepository.deleteAll();
        contaRepository.deleteAll();
        clienteRepository.deleteAll();
    }

    @Test
    void deveTransferirAtualizarSaldosERegistrarDuasMovimentacoes() throws Exception {
        Conta origem = criarConta(StatusConta.ATIVA, "100.00");
        Conta destino = criarConta(StatusConta.ATIVA, "20.00");

        mockMvc.perform(transferencia(origem.getId(), destino.getId(), "50.00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transferenciaId").isNotEmpty())
                .andExpect(jsonPath("$.contaOrigem.id").value(origem.getId()))
                .andExpect(jsonPath("$.contaOrigem.saldo").value(50.00))
                .andExpect(jsonPath("$.contaDestino.id").value(destino.getId()))
                .andExpect(jsonPath("$.contaDestino.saldo").value(70.00));

        assertThat(contaRepository.findById(origem.getId()).orElseThrow().getSaldo()).isEqualByComparingTo("50.00");
        assertThat(contaRepository.findById(destino.getId()).orElseThrow().getSaldo()).isEqualByComparingTo("70.00");
        List<Movimentacao> movimentacoes = movimentacaoRepository.findAll();
        assertThat(movimentacoes)
                .extracting(movimentacao -> movimentacao.getConta().getId(), Movimentacao::getTipo, Movimentacao::getValor)
                .containsExactlyInAnyOrder(
                        org.assertj.core.groups.Tuple.tuple(origem.getId(), TipoMovimentacao.TRANSFERENCIA_SAIDA, new BigDecimal("50.00")),
                        org.assertj.core.groups.Tuple.tuple(destino.getId(), TipoMovimentacao.TRANSFERENCIA_ENTRADA, new BigDecimal("50.00")));
        assertThat(movimentacoes)
                .allSatisfy(movimentacao -> {
                    assertThat(movimentacao.getTransferenciaId()).isNotNull();
                    assertThat(movimentacao.getContaOrigem().getId()).isEqualTo(origem.getId());
                    assertThat(movimentacao.getContaDestino().getId()).isEqualTo(destino.getId());
                });
        assertThat(movimentacoes.getFirst().getTransferenciaId())
                .isEqualTo(movimentacoes.getLast().getTransferenciaId());
    }

    @Test
    void deveImpedirTransferenciaComSaldoInsuficienteSemAlteracoes() throws Exception {
        Conta origem = criarConta(StatusConta.ATIVA, "20.00");
        Conta destino = criarConta(StatusConta.ATIVA, "10.00");

        mockMvc.perform(transferencia(origem.getId(), destino.getId(), "50.00"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.mensagem").value("Saldo insuficiente para transferência na conta: " + origem.getId()));

        assertSaldosEMovimentacoesInalterados(origem, "20.00", destino, "10.00");
    }

    @Test
    void deveImpedirValorInvalidoSemAlteracoes() throws Exception {
        Conta origem = criarConta(StatusConta.ATIVA, "100.00");
        Conta destino = criarConta(StatusConta.ATIVA, "10.00");

        mockMvc.perform(transferencia(origem.getId(), destino.getId(), "0"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(transferencia(origem.getId(), destino.getId(), "-1.00"))
                .andExpect(status().isBadRequest());

        assertSaldosEMovimentacoesInalterados(origem, "100.00", destino, "10.00");
    }

    @Test
    void deveRetornarErroPadronizadoParaTipoNumericoIncompativel() throws Exception {
        mockMvc.perform(post("/api/transferencias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contaOrigemId\":\"invalido\",\"contaDestinoId\":2,\"valor\":10.00}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.mensagem").value("Corpo da requisição inválido"))
                .andExpect(jsonPath("$.erros").isEmpty());
    }

    @Test
    void deveImpedirTransferenciaParaContaInexistenteSemAlteracoes() throws Exception {
        Conta origem = criarConta(StatusConta.ATIVA, "100.00");

        mockMvc.perform(transferencia(origem.getId(), 999L, "10.00"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensagem").value("Conta não encontrada: 999"));

        assertThat(contaRepository.findById(origem.getId()).orElseThrow().getSaldo()).isEqualByComparingTo("100.00");
        assertThat(movimentacaoRepository.count()).isZero();
    }

    @Test
    void deveImpedirTransferenciaComContaInativaSemAlteracoes() throws Exception {
        Conta origem = criarConta(StatusConta.ATIVA, "100.00");
        Conta destino = criarConta(StatusConta.INATIVA, "10.00");

        mockMvc.perform(transferencia(origem.getId(), destino.getId(), "10.00"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.mensagem").value("Conta inativa: " + destino.getId()));

        assertSaldosEMovimentacoesInalterados(origem, "100.00", destino, "10.00");
    }

    @Test
    void deveImpedirTransferenciaParaPropriaContaSemAlteracoes() throws Exception {
        Conta conta = criarConta(StatusConta.ATIVA, "100.00");

        mockMvc.perform(transferencia(conta.getId(), conta.getId(), "10.00"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("A conta de origem e destino devem ser diferentes: " + conta.getId()));

        assertThat(contaRepository.findById(conta.getId()).orElseThrow().getSaldo()).isEqualByComparingTo("100.00");
        assertThat(movimentacaoRepository.count()).isZero();
    }

    @Test
    void deveImpedirQueTransferenciasConcorrentesUsemOMesmoSaldoDaOrigem() throws Exception {
        Conta origem = criarConta(StatusConta.ATIVA, "100.00");
        Conta primeiroDestino = criarConta(StatusConta.ATIVA, "0.00");
        Conta segundoDestino = criarConta(StatusConta.ATIVA, "0.00");
        CyclicBarrier inicioSimultaneo = new CyclicBarrier(2);
        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            Future<Integer> primeiraTransferencia = executor.submit(
                    () -> executarTransferenciaConcorrente(origem.getId(), primeiroDestino.getId(), inicioSimultaneo));
            Future<Integer> segundaTransferencia = executor.submit(
                    () -> executarTransferenciaConcorrente(origem.getId(), segundoDestino.getId(), inicioSimultaneo));

            assertThat(List.of(primeiraTransferencia.get(), segundaTransferencia.get()))
                    .containsExactlyInAnyOrder(200, 422);
        } finally {
            executor.shutdownNow();
        }

        BigDecimal saldoPrimeiroDestino = contaRepository.findById(primeiroDestino.getId()).orElseThrow().getSaldo();
        BigDecimal saldoSegundoDestino = contaRepository.findById(segundoDestino.getId()).orElseThrow().getSaldo();
        assertThat(contaRepository.findById(origem.getId()).orElseThrow().getSaldo()).isEqualByComparingTo("20.00");
        assertThat(saldoPrimeiroDestino.add(saldoSegundoDestino)).isEqualByComparingTo("80.00");
        assertThat(movimentacaoRepository.findAll())
                .extracting(Movimentacao::getTipo)
                .containsExactlyInAnyOrder(TipoMovimentacao.TRANSFERENCIA_SAIDA, TipoMovimentacao.TRANSFERENCIA_ENTRADA);
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder transferencia(Long origemId, Long destinoId, String valor) {
        return post("/api/transferencias")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"contaOrigemId\":%d,\"contaDestinoId\":%d,\"valor\":%s}".formatted(origemId, destinoId, valor));
    }

    private int executarTransferenciaConcorrente(Long origemId, Long destinoId, CyclicBarrier inicioSimultaneo) throws Exception {
        inicioSimultaneo.await();
        return mockMvc.perform(transferencia(origemId, destinoId, "80.00"))
                .andReturn()
                .getResponse()
                .getStatus();
    }

    private void assertSaldosEMovimentacoesInalterados(Conta origem, String saldoOrigem, Conta destino, String saldoDestino) {
        assertThat(contaRepository.findById(origem.getId()).orElseThrow().getSaldo()).isEqualByComparingTo(saldoOrigem);
        assertThat(contaRepository.findById(destino.getId()).orElseThrow().getSaldo()).isEqualByComparingTo(saldoDestino);
        assertThat(movimentacaoRepository.count()).isZero();
    }

    private Conta criarConta(StatusConta status, String saldo) {
        Cliente cliente = new Cliente();
        cliente.setNome("Maria Silva");
        cliente.setCpf("%011d".formatted(NUMERO_CONTA.incrementAndGet()));
        cliente.setEmail("maria-%d@email.com".formatted(NUMERO_CONTA.get()));
        cliente.setTelefone("11999999999");
        cliente.setDataNascimento(LocalDate.of(1990, 1, 1));
        Cliente clienteSalvo = clienteRepository.save(cliente);
        return contaRepository.save(Conta.builder()
                .cliente(clienteSalvo)
                .numero(NUMERO_CONTA.incrementAndGet())
                .saldo(new BigDecimal(saldo))
                .status(status)
                .dataAbertura(OffsetDateTime.now())
                .build());
    }
}
