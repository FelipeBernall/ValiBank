package com.felipe.valibank.conta.repository;

import com.felipe.valibank.conta.entity.Conta;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ContaRepository extends JpaRepository<Conta, Long> {

    boolean existsByClienteId(Long clienteId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT conta FROM Conta conta WHERE conta.id = :id")
    Optional<Conta> findByIdComBloqueio(@Param("id") Long id);

    @Query(value = "SELECT nextval('conta_numero_seq')", nativeQuery = true)
    Long proximoNumero();
}
