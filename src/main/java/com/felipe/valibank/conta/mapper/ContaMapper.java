package com.felipe.valibank.conta.mapper;

import com.felipe.valibank.conta.dto.response.ContaResponse;
import com.felipe.valibank.conta.entity.Conta;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ContaMapper {

    @Mapping(target = "clienteId", source = "cliente.id")
    ContaResponse toResponse(Conta conta);
}
