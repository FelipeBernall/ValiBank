package com.felipe.valibank.movimentacao.mapper;

import com.felipe.valibank.movimentacao.dto.response.MovimentacaoResponse;
import com.felipe.valibank.movimentacao.entity.Movimentacao;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface MovimentacaoMapper {

    MovimentacaoResponse toResponse(Movimentacao movimentacao);
}
