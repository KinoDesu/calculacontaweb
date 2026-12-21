package dev.kinodesu.rachamesa.application.usecases;

import dev.kinodesu.rachamesa.domain.entity.OrderRequestDTO;
import dev.kinodesu.rachamesa.domain.entity.OrderResponseDTO;

import java.util.List;
import java.util.UUID;

public interface OrderUseCase {
    void deleteOrder(UUID orderId);

    OrderResponseDTO getOrderById(UUID orderId);

    OrderResponseDTO createOrUpdateTableOrder(UUID tableId, OrderRequestDTO orderRequestDTO);

    List<OrderResponseDTO> getAllOrdersByTableId(UUID tableId);
}
