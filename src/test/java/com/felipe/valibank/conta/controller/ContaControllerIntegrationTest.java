package com.felipe.valibank.conta.controller;

import com.felipe.valibank.cliente.entity.Cliente;
import com.felipe.valibank.cliente.repository.ClienteRepository;
import com.felipe.valibank.conta.entity.Conta;
import com.felipe.valibank.conta.entity.StatusConta;
import com.felipe.valibank.conta.repository.ContaRepository;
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

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class ContaControllerIntegrationTest {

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
    void deveRetornarDepositosESaquesNoExtratoEmOrdemCronologica() throws Exception {
        Conta conta = criarConta(StatusConta.ATIVA, new BigDecimal("100.00"));

        mockMvc.perform(post("/api/contas/{id}/depositos", conta.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valor\":50.00}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/contas/{id}/saques", conta.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valor\":30.00}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/contas/{id}/extrato", conta.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].tipo").value("DEPOSITO"))
                .andExpect(jsonPath("$[0].valor").value(50.00))
                .andExpect(jsonPath("$[0].dataMovimentacao").exists())
                .andExpect(jsonPath("$[1].tipo").value("SAQUE"))
                .andExpect(jsonPath("$[1].valor").value(30.00))
                .andExpect(jsonPath("$[1].dataMovimentacao").exists());
    }

    @Test
    void deveRetornarExtratoVazioParaContaSemMovimentacoes() throws Exception {
        Conta conta = criarConta(StatusConta.ATIVA, BigDecimal.ZERO);

        mockMvc.perform(get("/api/contas/{id}/extrato", conta.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void deveRetornarNotFoundParaExtratoDeContaInexistente() throws Exception {
        mockMvc.perform(get("/api/contas/{id}/extrato", 999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensagem").value("Conta não encontrada: 999"));
    }

    @Test
    void deveSacarDeContaAtivaERegistrarMovimentacao() throws Exception {
        Conta conta = criarConta(StatusConta.ATIVA, new BigDecimal("100.00"));

        mockMvc.perform(post("/api/contas/{id}/saques", conta.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valor\":50.50}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saldo").value(49.50));

        assertThat(contaRepository.findById(conta.getId()).orElseThrow().getSaldo())
                .isEqualByComparingTo("49.50");
        assertThat(movimentacaoRepository.count()).isEqualTo(1);
        assertThat(movimentacaoRepository.findAll().getFirst())
                .extracting(movimentacao -> movimentacao.getConta().getId(), movimentacao -> movimentacao.getTipo(), movimentacao -> movimentacao.getValor())
                .containsExactly(conta.getId(), TipoMovimentacao.SAQUE, new BigDecimal("50.50"));
    }

    @Test
    void deveRetornarBadRequestESemAlteracoesParaValorDeSaqueInvalido() throws Exception {
        Conta conta = criarConta(StatusConta.ATIVA, new BigDecimal("100.00"));

        mockMvc.perform(post("/api/contas/{id}/saques", conta.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valor\":0}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/contas/{id}/saques", conta.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valor\":-1.00}"))
                .andExpect(status().isBadRequest());

        assertThat(contaRepository.findById(conta.getId()).orElseThrow().getSaldo())
                .isEqualByComparingTo("100.00");
        assertThat(movimentacaoRepository.count()).isZero();
    }

    @Test
    void deveImpedirSaqueComSaldoInsuficienteSemAlteracoes() throws Exception {
        Conta conta = criarConta(StatusConta.ATIVA, new BigDecimal("20.00"));

        mockMvc.perform(post("/api/contas/{id}/saques", conta.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valor\":50.00}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.mensagem").value("Saldo insuficiente para saque na conta: " + conta.getId()));

        assertThat(contaRepository.findById(conta.getId()).orElseThrow().getSaldo())
                .isEqualByComparingTo("20.00");
        assertThat(movimentacaoRepository.count()).isZero();
    }

    @Test
    void deveRetornarNotFoundParaSaqueEmContaInexistente() throws Exception {
        mockMvc.perform(post("/api/contas/{id}/saques", 999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valor\":50.00}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensagem").value("Conta não encontrada: 999"));
    }

    @Test
    void deveImpedirSaqueEmContaInativaSemAlteracoes() throws Exception {
        Conta conta = criarConta(StatusConta.INATIVA, new BigDecimal("100.00"));

        mockMvc.perform(post("/api/contas/{id}/saques", conta.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valor\":50.00}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.mensagem").value("Conta inativa: " + conta.getId()));

        assertThat(contaRepository.findById(conta.getId()).orElseThrow().getSaldo())
                .isEqualByComparingTo("100.00");
        assertThat(movimentacaoRepository.count()).isZero();
    }

    @Test
    void deveImpedirQueSaquesConcorrentesUsemOMesmoSaldo() throws Exception {
        Conta conta = criarConta(StatusConta.ATIVA, new BigDecimal("100.00"));
        CyclicBarrier inicioSimultaneo = new CyclicBarrier(2);
        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            Future<Integer> primeiroSaque = executor.submit(() -> executarSaqueConcorrente(conta.getId(), inicioSimultaneo));
            Future<Integer> segundoSaque = executor.submit(() -> executarSaqueConcorrente(conta.getId(), inicioSimultaneo));

            assertThat(List.of(primeiroSaque.get(), segundoSaque.get()))
                    .containsExactlyInAnyOrder(200, 422);
        } finally {
            executor.shutdownNow();
        }

        assertThat(contaRepository.findById(conta.getId()).orElseThrow().getSaldo())
                .isEqualByComparingTo("20.00");
        assertThat(movimentacaoRepository.count()).isEqualTo(1);
    }

    @Test
    void deveDepositarEmContaAtivaERegistrarMovimentacao() throws Exception {
        Conta conta = criarConta(StatusConta.ATIVA, new BigDecimal("100.00"));

        mockMvc.perform(post("/api/contas/{id}/depositos", conta.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valor\":50.50}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saldo").value(150.50));

        assertThat(contaRepository.findById(conta.getId()).orElseThrow().getSaldo())
                .isEqualByComparingTo("150.50");
        assertThat(movimentacaoRepository.count()).isEqualTo(1);
        assertThat(movimentacaoRepository.findAll().getFirst())
                .extracting(movimentacao -> movimentacao.getConta().getId(), movimentacao -> movimentacao.getTipo(), movimentacao -> movimentacao.getValor())
                .containsExactly(conta.getId(), TipoMovimentacao.DEPOSITO, new BigDecimal("50.50"));
    }

    @Test
    void deveSomarDepositosConcorrentesSemPerderAtualizacao() throws Exception {
        Conta conta = criarConta(StatusConta.ATIVA, new BigDecimal("100.00"));
        CyclicBarrier inicioSimultaneo = new CyclicBarrier(2);
        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            Future<Integer> primeiroDeposito = executor.submit(() -> executarDepositoConcorrente(conta.getId(), inicioSimultaneo));
            Future<Integer> segundoDeposito = executor.submit(() -> executarDepositoConcorrente(conta.getId(), inicioSimultaneo));

            assertThat(List.of(primeiroDeposito.get(), segundoDeposito.get()))
                    .containsExactly(200, 200);
        } finally {
            executor.shutdownNow();
        }

        assertThat(contaRepository.findById(conta.getId()).orElseThrow().getSaldo())
                .isEqualByComparingTo("120.00");
        assertThat(movimentacaoRepository.count()).isEqualTo(2);
    }

    @Test
    void deveRetornarBadRequestESemAlteracoesParaValorInvalido() throws Exception {
        Conta conta = criarConta(StatusConta.ATIVA, new BigDecimal("100.00"));

        mockMvc.perform(post("/api/contas/{id}/depositos", conta.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valor\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros").value(org.hamcrest.Matchers.hasItem("valor: valor deve ser maior que zero")));

        mockMvc.perform(post("/api/contas/{id}/depositos", conta.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valor\":-1.00}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros").value(org.hamcrest.Matchers.hasItem("valor: valor deve ser maior que zero")));

        assertThat(contaRepository.findById(conta.getId()).orElseThrow().getSaldo())
                .isEqualByComparingTo("100.00");
        assertThat(movimentacaoRepository.count()).isZero();
    }

    @Test
    void deveRetornarNotFoundParaDepositoEmContaInexistente() throws Exception {
        mockMvc.perform(post("/api/contas/{id}/depositos", 999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valor\":50.00}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensagem").value("Conta não encontrada: 999"));
    }

    @Test
    void deveImpedirDepositoEmContaInativaSemAlteracoes() throws Exception {
        Conta conta = criarConta(StatusConta.INATIVA, new BigDecimal("100.00"));

        mockMvc.perform(post("/api/contas/{id}/depositos", conta.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valor\":50.00}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.mensagem").value("Conta inativa: " + conta.getId()));

        assertThat(contaRepository.findById(conta.getId()).orElseThrow().getSaldo())
                .isEqualByComparingTo("100.00");
        assertThat(movimentacaoRepository.count()).isZero();
    }

    @Test
    void deveConsultarContaExistente() throws Exception {
        Cliente cliente = clienteRepository.save(cliente());
        Conta conta = contaRepository.save(Conta.builder()
                .cliente(cliente)
                .numero(1000001L)
                .saldo(new BigDecimal("150.50"))
                .status(StatusConta.ATIVA)
                .dataAbertura(OffsetDateTime.now())
                .build());

        mockMvc.perform(get("/api/contas/{id}", conta.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(conta.getId()))
                .andExpect(jsonPath("$.numero").value(1000001))
                .andExpect(jsonPath("$.saldo").value(150.50))
                .andExpect(jsonPath("$.status").value("ATIVA"))
                .andExpect(jsonPath("$.dataAbertura").exists())
                .andExpect(jsonPath("$.clienteId").value(cliente.getId()));
    }

    @Test
    void deveRetornarNotFoundParaContaInexistente() throws Exception {
        mockMvc.perform(get("/api/contas/{id}", 999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensagem").value("Conta não encontrada: 999"));
    }

    @Test
    void deveAbrirContaEPersistirDadosIniciais() throws Exception {
        Cliente cliente = clienteRepository.save(cliente());

        mockMvc.perform(post("/api/contas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"clienteId\":%d}".formatted(cliente.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.numero").isNumber())
                .andExpect(jsonPath("$.saldo").value(0))
                .andExpect(jsonPath("$.status").value("ATIVA"))
                .andExpect(jsonPath("$.dataAbertura").exists())
                .andExpect(jsonPath("$.clienteId").value(cliente.getId()));

        assertThat(contaRepository.count()).isEqualTo(1);
        assertThat(contaRepository.findAll().getFirst().getSaldo()).isEqualByComparingTo(java.math.BigDecimal.ZERO);
        assertThat(contaRepository.findAll().getFirst().getStatus()).isEqualTo(StatusConta.ATIVA);
        assertThat(contaRepository.findAll().getFirst().getNumero()).isPositive();
    }

    @Test
    void deveRetornarNotFoundParaClienteInexistente() throws Exception {
        mockMvc.perform(post("/api/contas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"clienteId\":999}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensagem").value("Cliente não encontrado: 999"));
    }

    @Test
    void deveImpedirSegundaContaParaMesmoCliente() throws Exception {
        Cliente cliente = clienteRepository.save(cliente());
        String payload = "{\"clienteId\":%d}".formatted(cliente.getId());
        mockMvc.perform(post("/api/contas").contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/contas").contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensagem").value("O cliente já possui uma conta cadastrada"));
    }

    @Test
    void deveGerarNumerosDiferentesParaContasDistintas() throws Exception {
        Cliente primeiroCliente = clienteRepository.save(cliente());
        Cliente segundoCliente = clienteRepository.save(cliente());

        mockMvc.perform(post("/api/contas").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"clienteId\":%d}".formatted(primeiroCliente.getId())))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/contas").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"clienteId\":%d}".formatted(segundoCliente.getId())))
                .andExpect(status().isCreated());

        assertThat(contaRepository.findAll())
                .extracting(conta -> conta.getNumero())
                .doesNotHaveDuplicates();
    }

    private Cliente cliente() {
        Cliente cliente = new Cliente();
        cliente.setNome("Maria Silva");
        cliente.setCpf("%011d".formatted(System.nanoTime() % 1_000_000_000_00L));
        cliente.setEmail("maria-%d@email.com".formatted(System.nanoTime()));
        cliente.setTelefone("11999999999");
        cliente.setDataNascimento(LocalDate.of(1990, 1, 1));
        return cliente;
    }

    private int executarSaqueConcorrente(Long contaId, CyclicBarrier inicioSimultaneo) throws Exception {
        inicioSimultaneo.await();
        return mockMvc.perform(post("/api/contas/{id}/saques", contaId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valor\":80.00}"))
                .andReturn()
                .getResponse()
                .getStatus();
    }

    private int executarDepositoConcorrente(Long contaId, CyclicBarrier inicioSimultaneo) throws Exception {
        inicioSimultaneo.await();
        return mockMvc.perform(post("/api/contas/{id}/depositos", contaId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valor\":10.00}"))
                .andReturn()
                .getResponse()
                .getStatus();
    }

    private Conta criarConta(StatusConta status, BigDecimal saldo) {
        Cliente cliente = clienteRepository.save(cliente());
        return contaRepository.save(Conta.builder()
                .cliente(cliente)
                .numero(1000001L)
                .saldo(saldo)
                .status(status)
                .dataAbertura(OffsetDateTime.now())
                .build());
    }
}
