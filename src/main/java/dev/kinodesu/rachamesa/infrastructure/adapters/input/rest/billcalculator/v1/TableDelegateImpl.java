package dev.kinodesu.rachamesa.infrastructure.adapters.input.rest.billcalculator.v1;

import dev.kinodesu.rachamesa.api.TableApiDelegate;
import dev.kinodesu.rachamesa.application.usecases.ClientUseCase;
import dev.kinodesu.rachamesa.application.usecases.OrderUseCase;
import dev.kinodesu.rachamesa.application.usecases.TableUseCase;
import dev.kinodesu.rachamesa.domain.entity.ClientRequestDTO;
import dev.kinodesu.rachamesa.domain.entity.ClientResponseDTO;
import dev.kinodesu.rachamesa.domain.entity.OrderRequestDTO;
import dev.kinodesu.rachamesa.domain.entity.OrderResponseDTO;
import dev.kinodesu.rachamesa.domain.entity.TableQrCodeResponseDTO;
import dev.kinodesu.rachamesa.domain.entity.TableRequestDTO;
import dev.kinodesu.rachamesa.domain.entity.TableResponseDTO;
import dev.kinodesu.rachamesa.domain.entity.TableStateResponseDTO;
import dev.kinodesu.rachamesa.domain.entity.TableServiceRequestDTO;
import lombok.extern.slf4j.Slf4j;
import dev.kinodesu.rachamesa.domain.exception.UnauthorizedException;
import dev.kinodesu.rachamesa.infrastructure.config.TableKeyInterceptor;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import dev.kinodesu.rachamesa.infrastructure.config.AsyncConfig;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

@Component
@Slf4j
public class TableDelegateImpl implements TableApiDelegate {

    private final TableUseCase tableUseCase;
    private final ClientUseCase clientUseCase;
    private final OrderUseCase orderUseCase;
    private final Executor executor;

    public TableDelegateImpl(
            TableUseCase tableUseCase,
            ClientUseCase clientUseCase,
            OrderUseCase orderUseCase,
            @Qualifier(AsyncConfig.API_EXECUTOR) Executor executor
    ) {
        this.tableUseCase = tableUseCase;
        this.clientUseCase = clientUseCase;
        this.orderUseCase = orderUseCase;
        this.executor = executor;
    }

    @Override
    public CompletableFuture<ResponseEntity<Void>> clearTableOrders(UUID tableId) {
        return CompletableFuture.supplyAsync(() -> {
            tableUseCase.clearTableOrders(tableId);
            return ResponseEntity.noContent().build();
        }, executor);
    }

    @Override
    public CompletableFuture<ResponseEntity<TableResponseDTO>> createOrUpdateTable(TableRequestDTO tableRequestDTO) {

        ServletUriComponentsBuilder servletUriComponentsBuilder = ServletUriComponentsBuilder.fromCurrentContextPath();

        // Lido ainda na thread da requisição, antes de passar para o executor.
        requireOwnTableOnUpdate(tableRequestDTO);

        return CompletableFuture.supplyAsync(() -> {
            TableResponseDTO savedTable = tableUseCase.createOrUpdateTable(tableRequestDTO);

            URI location = servletUriComponentsBuilder
                    .path("/table/{tableId}")
                    .buildAndExpand(savedTable.getTableId())
                    .toUri();

            return ResponseEntity.created(location).body(savedTable);
        }, executor);
    }

    @Override
    public CompletableFuture<ResponseEntity<ClientResponseDTO>> createOrUpdateTableClient(UUID tableId, ClientRequestDTO clientRequestDTO) {

        ServletUriComponentsBuilder servletUriComponentsBuilder = ServletUriComponentsBuilder.fromCurrentContextPath();

        return CompletableFuture.supplyAsync(() -> {
            ClientResponseDTO savedClient = clientUseCase.createOrUpdateTableClient(tableId, clientRequestDTO);

            URI location = servletUriComponentsBuilder
                    .path("/client/{clientId}")
                    .buildAndExpand(savedClient.getClientId())
                    .toUri();

            return ResponseEntity.created(location).body(savedClient);
        }, executor);
    }

    @Override
    public CompletableFuture<ResponseEntity<OrderResponseDTO>> createOrUpdateTableOrder(UUID tableId, OrderRequestDTO orderRequestDTO) {

        ServletUriComponentsBuilder servletUriComponentsBuilder = ServletUriComponentsBuilder.fromCurrentContextPath();

        return CompletableFuture.supplyAsync(() -> {
            OrderResponseDTO savedOrder = orderUseCase.createOrUpdateTableOrder(tableId, orderRequestDTO);

            URI location = servletUriComponentsBuilder
                    .path("/order/{orderId}")
                    .buildAndExpand(savedOrder.getOrderId())
                    .toUri();

            return ResponseEntity.created(location).body(savedOrder);
        }, executor);
    }

    @Override
    public CompletableFuture<ResponseEntity<TableResponseDTO>> createTableKey(String tableCode) {
        return CompletableFuture.supplyAsync(() ->
                ResponseEntity.status(HttpStatus.CREATED).body(tableUseCase.createTableKey(tableCode)), executor);
    }

    @Override
    public CompletableFuture<ResponseEntity<TableResponseDTO>> updateTableService(
            UUID tableId, TableServiceRequestDTO tableServiceRequestDTO) {
        return CompletableFuture.supplyAsync(() -> ResponseEntity.ok(
                tableUseCase.updateServicePercent(tableId, tableServiceRequestDTO.getServicePercent())), executor);
    }

    @Override
    public CompletableFuture<ResponseEntity<TableResponseDTO>> getTableById(UUID tableId) {
        return CompletableFuture.supplyAsync(() -> ResponseEntity.ok(tableUseCase.getTableById(tableId)), executor);
    }

    @Override
    public CompletableFuture<ResponseEntity<List<ClientResponseDTO>>> getTableClients(UUID tableId) {
        return CompletableFuture.supplyAsync(() -> ResponseEntity.ok(clientUseCase.getAllClientsByTableId(tableId)), executor);
    }

    @Override
    public CompletableFuture<ResponseEntity<List<OrderResponseDTO>>> getTableOrders(UUID tableId) {
        return CompletableFuture.supplyAsync(() -> ResponseEntity.ok(orderUseCase.getAllOrdersByTableId(tableId)), executor);
    }

    @Override
    public CompletableFuture<ResponseEntity<TableQrCodeResponseDTO>> getTableQrCode(UUID tableId) {
        return CompletableFuture.supplyAsync(() -> ResponseEntity.ok(tableUseCase.getTableQrCode(tableId)), executor);
    }

    @Override
    public CompletableFuture<ResponseEntity<TableResponseDTO>> getTableByCode(String tableCode) {
        return CompletableFuture.supplyAsync(() -> ResponseEntity.ok(tableUseCase.getTableByCode(tableCode)), executor);
    }

    @Override
    public CompletableFuture<ResponseEntity<TableStateResponseDTO>> getTableStateByCode(String tableCode) {
        return CompletableFuture.supplyAsync(() -> {
            TableResponseDTO table = tableUseCase.getTableByCode(tableCode);
            UUID tableId = table.getTableId();

            return ResponseEntity.ok(new TableStateResponseDTO()
                    .table(table)
                    .clients(clientUseCase.getAllClientsByTableId(tableId))
                    .orders(orderUseCase.getAllOrdersByTableId(tableId)));
        }, executor);
    }

    private static void requireOwnTableOnUpdate(TableRequestDTO request) {
        if (request.getTableId() == null) {
            return;
        }

        RequestAttributes attributes = RequestContextHolder.currentRequestAttributes();
        Object authenticated = attributes.getAttribute(
                TableKeyInterceptor.TABLE_ID_ATTRIBUTE, RequestAttributes.SCOPE_REQUEST);

        if (authenticated == null) {
            throw new UnauthorizedException("Sua sessão não é válida. Entre na mesa novamente.");
        }

        if (!authenticated.equals(request.getTableId())) {
            throw new EntityNotFoundException("Mesa não encontrada");
        }
    }
}
