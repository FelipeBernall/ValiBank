package com.felipe.valibank.conta.repository;

import com.felipe.valibank.conta.entity.Conta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ContaRepository extends JpaRepository<Conta, Long> {

    boolean existsByClienteId(Long clienteId);

    @Query(value = "SELECT nextval('conta_numero_seq')", nativeQuery = true)
    Long proximoNumero();
}
