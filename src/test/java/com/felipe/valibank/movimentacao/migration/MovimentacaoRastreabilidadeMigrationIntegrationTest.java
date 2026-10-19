package com.felipe.valibank.movimentacao.migration;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
class MovimentacaoRastreabilidadeMigrationIntegrationTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine")
            .withDatabaseName("valibank_test")
            .withUsername("valibank")
            .withPassword("valibank");

    @Test
    void deveRastrearTransferenciaLegadaAoAplicarMigrationV8() throws SQLException {
        flywayAteVersao7().migrate();
        OffsetDateTime dataTransferencia = OffsetDateTime.now();

        try (Connection connection = conexao()) {
            inserirContasETransferenciaLegada(connection, dataTransferencia);
        }

        flywayCompleto().migrate();

        try (Connection connection = conexao()) {
            List<Rastreabilidade> movimentacoes = buscarRastreabilidade(connection);

            assertThat(movimentacoes).hasSize(2);
            assertThat(movimentacoes)
                    .allSatisfy(movimentacao -> {
                        assertThat(movimentacao.transferenciaId()).isNotNull();
                        assertThat(movimentacao.contaOrigemId()).isEqualTo(1L);
                        assertThat(movimentacao.contaDestinoId()).isEqualTo(2L);
                    });
            assertThat(movimentacoes.getFirst().transferenciaId())
                    .isEqualTo(movimentacoes.getLast().transferenciaId());
        }
    }

    private Flyway flywayAteVersao7() {
        return Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration")
                .target("7")
                .load();
    }

    private Flyway flywayCompleto() {
        return Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration")
                .load();
    }

    private Connection conexao() throws SQLException {
        return DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    }

    private void inserirContasETransferenciaLegada(Connection connection, OffsetDateTime dataTransferencia) throws SQLException {
        try (PreparedStatement cliente = connection.prepareStatement("""
                INSERT INTO cliente (nome, cpf, email, telefone, data_nascimento, data_cadastro)
                VALUES (?, ?, ?, ?, ?, ?)
                """)) {
            inserirCliente(cliente, "11111111111", "origem@email.com", dataTransferencia);
            inserirCliente(cliente, "22222222222", "destino@email.com", dataTransferencia);
        }

        try (PreparedStatement conta = connection.prepareStatement("""
                INSERT INTO conta (numero, saldo, status, data_abertura, cliente_id)
                VALUES (?, ?, 'ATIVA', ?, ?)
                """)) {
            inserirConta(conta, 1000001L, 1L, dataTransferencia);
            inserirConta(conta, 1000002L, 2L, dataTransferencia);
        }

        try (PreparedStatement movimentacao = connection.prepareStatement("""
                INSERT INTO movimentacao (conta_id, tipo, valor, data_movimentacao)
                VALUES (?, ?, ?, ?)
                """)) {
            inserirMovimentacao(movimentacao, 1L, "TRANSFERENCIA_SAIDA", dataTransferencia);
            inserirMovimentacao(movimentacao, 2L, "TRANSFERENCIA_ENTRADA", dataTransferencia);
        }
    }

    private void inserirCliente(PreparedStatement statement, String cpf, String email, OffsetDateTime dataCadastro) throws SQLException {
        statement.setString(1, "Cliente de teste");
        statement.setString(2, cpf);
        statement.setString(3, email);
        statement.setString(4, "11999999999");
        statement.setObject(5, java.time.LocalDate.of(1990, 1, 1));
        statement.setObject(6, dataCadastro);
        statement.executeUpdate();
    }

    private void inserirConta(PreparedStatement statement, Long numero, Long clienteId, OffsetDateTime dataAbertura) throws SQLException {
        statement.setLong(1, numero);
        statement.setBigDecimal(2, BigDecimal.ZERO);
        statement.setObject(3, dataAbertura);
        statement.setLong(4, clienteId);
        statement.executeUpdate();
    }

    private void inserirMovimentacao(PreparedStatement statement, Long contaId, String tipo, OffsetDateTime dataMovimentacao) throws SQLException {
        statement.setLong(1, contaId);
        statement.setString(2, tipo);
        statement.setBigDecimal(3, new BigDecimal("50.00"));
        statement.setObject(4, dataMovimentacao);
        statement.executeUpdate();
    }

    private List<Rastreabilidade> buscarRastreabilidade(Connection connection) throws SQLException {
        List<Rastreabilidade> movimentacoes = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT transferencia_id, conta_origem_id, conta_destino_id
                FROM movimentacao
                ORDER BY id
                """); ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                movimentacoes.add(new Rastreabilidade(
                        resultSet.getObject("transferencia_id", UUID.class),
                        resultSet.getLong("conta_origem_id"),
                        resultSet.getLong("conta_destino_id")));
            }
        }
        return movimentacoes;
    }

    private record Rastreabilidade(UUID transferenciaId, Long contaOrigemId, Long contaDestinoId) {
    }
}
