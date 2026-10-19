package com.felipe.valibank.movimentacao.entity;

import com.felipe.valibank.conta.entity.Conta;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@NoArgsConstructor
@Entity
@Table(name = "movimentacao")
public class Movimentacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "conta_id", nullable = false)
    private Conta conta;

    @ManyToOne
    @JoinColumn(name = "conta_origem_id")
    private Conta contaOrigem;

    @ManyToOne
    @JoinColumn(name = "conta_destino_id")
    private Conta contaDestino;

    @Column(name = "transferencia_id")
    private UUID transferenciaId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TipoMovimentacao tipo;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal valor;

    @Column(name = "data_movimentacao", nullable = false, updatable = false)
    private OffsetDateTime dataMovimentacao;

    @Builder
    private Movimentacao(Conta conta, Conta contaOrigem, Conta contaDestino, UUID transferenciaId,
                         TipoMovimentacao tipo, BigDecimal valor, OffsetDateTime dataMovimentacao) {
        this.conta = conta;
        this.contaOrigem = contaOrigem;
        this.contaDestino = contaDestino;
        this.transferenciaId = transferenciaId;
        this.tipo = tipo;
        this.valor = valor;
        this.dataMovimentacao = dataMovimentacao;
    }
}
