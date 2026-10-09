package com.felipe.valibank.conta.documentation;

import com.felipe.valibank.conta.dto.request.ContaRequest;
import com.felipe.valibank.conta.dto.request.DepositoRequest;
import com.felipe.valibank.conta.dto.request.SaqueRequest;
import com.felipe.valibank.conta.dto.response.ContaResponse;
import com.felipe.valibank.exception.ApiErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;

@Tag(name = "Contas", description = "Operações de abertura, consulta, depósito e saque em contas")
public interface ContaApi {

    @Operation(summary = "Consulta uma conta pelo identificador")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Conta encontrada"),
            @ApiResponse(responseCode = "404", description = "Conta não encontrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    ResponseEntity<ContaResponse> consultar(Long id);

    @Operation(summary = "Realiza um depósito em uma conta")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Depósito realizado"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Conta não encontrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "Conta inativa", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    ResponseEntity<ContaResponse> depositar(Long id, DepositoRequest request);

    @Operation(summary = "Realiza um saque em uma conta")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Saque realizado"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Conta não encontrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "Conta inativa ou saldo insuficiente", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    ResponseEntity<ContaResponse> sacar(Long id, SaqueRequest request);

    @Operation(summary = "Abre uma conta para um cliente")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Conta aberta"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Cliente não encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Cliente já possui conta", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    ResponseEntity<ContaResponse> abrir(ContaRequest request);
}
