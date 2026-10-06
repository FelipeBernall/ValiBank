package com.felipe.valibank.cliente.repository;

import com.felipe.valibank.cliente.entity.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    boolean existsByCpf(String cpf);

    boolean existsByEmailIgnoreCase(String email);
}
