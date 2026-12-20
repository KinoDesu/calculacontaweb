package dev.kinodesu.calculaconta.infrastructure.adapters.input.rest.billcalculator.v1;

import dev.kinodesu.calculaconta.api.OrderApiDelegate;
import dev.kinodesu.calculaconta.application.usecases.OrderUseCase;
import dev.kinodesu.calculaconta.domain.entity.OrderResponseDTO;
import lombok.extern.slf4j.Slf4j;
import dev.kinodesu.calculaconta.infrastructure.config.AsyncConfig;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

@Component
@Slf4j
public class OrderDelegateImpl implements OrderApiDelegate {

    private final OrderUseCase orderUseCase;
    private final Executor executor;

    public OrderDelegateImpl(OrderUseCase orderUseCase, @Qualifier(AsyncConfig.API_EXECUTOR) Executor executor) {
        this.orderUseCase = orderUseCase;
        this.executor = executor;
    }

    @Override
    public CompletableFuture<ResponseEntity<Void>> deleteOrder(UUID orderId) {
        return CompletableFuture.supplyAsync(() ->
        {
            orderUseCase.deleteOrder(orderId);
            return ResponseEntity.noContent().build();
        }, executor);
    }

    @Override
    public CompletableFuture<ResponseEntity<OrderResponseDTO>> getOrderById(UUID orderId) {
        return CompletableFuture.supplyAsync(() -> ResponseEntity.ok(orderUseCase.getOrderById(orderId)), executor);
    }
}
