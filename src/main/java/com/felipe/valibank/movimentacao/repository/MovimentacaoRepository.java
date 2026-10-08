package com.felipe.valibank.movimentacao.repository;

import com.felipe.valibank.movimentacao.entity.Movimentacao;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovimentacaoRepository extends JpaRepository<Movimentacao, Long> {
}
