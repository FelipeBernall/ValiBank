package com.felipe.valibank.cliente.mapper;

import com.felipe.valibank.cliente.dto.request.ClienteRequest;
import com.felipe.valibank.cliente.dto.response.ClienteResponse;
import com.felipe.valibank.cliente.entity.Cliente;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ClienteMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "dataCadastro", ignore = true)
    Cliente toEntity(ClienteRequest request);

    ClienteResponse toResponse(Cliente cliente);
}
