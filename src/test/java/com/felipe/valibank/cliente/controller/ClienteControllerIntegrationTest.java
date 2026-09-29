package com.felipe.valibank.cliente.controller;

import com.felipe.valibank.cliente.repository.ClienteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class ClienteControllerIntegrationTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine")
            .withDatabaseName("valibank_test")
            .withUsername("valibank")
            .withPassword("valibank");

    @Autowired
    private MockMvc mockMvc;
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
        clienteRepository.deleteAll();
    }

    @Test
    void deveCadastrarClienteValidoEPersistirNoBanco() throws Exception {
        mockMvc.perform(post("/api/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload("maria@email.com", "529.982.247-25")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nome").value("Maria Silva"))
                .andExpect(jsonPath("$.dataCadastro").exists());

        org.assertj.core.api.Assertions.assertThat(clienteRepository.count()).isEqualTo(1);
    }

    @Test
    void deveRetornarConflitoParaCpfDuplicado() throws Exception {
        String payload = payload("maria@email.com", "529.982.247-25");
        mockMvc.perform(post("/api/clientes").contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload("outro@email.com", "529.982.247-25")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensagem").value("Já existe cliente cadastrado com este CPF"));
    }

    @Test
    void deveRetornarConflitoParaEmailDuplicado() throws Exception {
        mockMvc.perform(post("/api/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload("maria@email.com", "529.982.247-25")))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload("maria@email.com", "111.444.777-35")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensagem").value("Já existe cliente cadastrado com este e-mail"));
    }

    @Test
    void deveRetornarBadRequestParaDadosInvalidos() throws Exception {
        mockMvc.perform(post("/api/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"\",\"cpf\":\"11111111111\",\"email\":\"invalido\",\"telefone\":\"\",\"dataNascimento\":\"2999-01-01\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros").isArray());
    }

    private String payload(String email, String cpf) {
        return """
                {"nome":"Maria Silva","cpf":"%s","email":"%s","telefone":"11999999999","dataNascimento":"1990-01-01"}
                """.formatted(cpf, email);
    }
}
