package com.felipe.valibank.movimentacao.documentation;

import com.felipe.valibank.exception.ApiErrorResponse;
import com.felipe.valibank.movimentacao.dto.response.MovimentacaoResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;

import java.util.List;

@Tag(name = "Movimentações", description = "Consulta de extrato de contas")
public interface ExtratoApi {

    @Operation(summary = "Consulta o extrato de uma conta")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Extrato consultado"),
            @ApiResponse(responseCode = "404", description = "Conta não encontrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    ResponseEntity<List<MovimentacaoResponse>> consultar(Long contaId);
}
