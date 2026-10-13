package com.felipe.valibank.transferencia.documentation;

import com.felipe.valibank.exception.ApiErrorResponse;
import com.felipe.valibank.transferencia.dto.request.TransferenciaRequest;
import com.felipe.valibank.transferencia.dto.response.TransferenciaResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;

@Tag(name = "Transferências", description = "Operações de transferência entre contas")
public interface TransferenciaApi {

    @Operation(summary = "Transfere um valor entre duas contas")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Transferência realizada"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos ou contas iguais", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Conta não encontrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "Conta inativa ou saldo insuficiente", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    ResponseEntity<TransferenciaResponse> transferir(TransferenciaRequest request);
}
