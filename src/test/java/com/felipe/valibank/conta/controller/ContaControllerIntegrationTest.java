package com.felipe.valibank.conta.controller;

import com.felipe.valibank.cliente.entity.Cliente;
import com.felipe.valibank.cliente.repository.ClienteRepository;
import com.felipe.valibank.conta.entity.Conta;
import com.felipe.valibank.conta.entity.StatusConta;
import com.felipe.valibank.conta.repository.ContaRepository;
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

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @BeforeEach
    void limparBanco() {
        contaRepository.deleteAll();
        clienteRepository.deleteAll();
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
}
