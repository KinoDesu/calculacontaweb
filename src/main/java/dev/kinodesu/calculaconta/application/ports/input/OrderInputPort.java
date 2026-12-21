package dev.kinodesu.calculaconta.application.ports.input;

import dev.kinodesu.calculaconta.application.ports.input.mapper.OrderMapper;
import dev.kinodesu.calculaconta.application.ports.output.OrderOutputPort;
import dev.kinodesu.calculaconta.application.ports.output.PushNotificationOutputPort;
import dev.kinodesu.calculaconta.application.usecases.OrderUseCase;
import dev.kinodesu.calculaconta.domain.entity.OrderRequestDTO;
import dev.kinodesu.calculaconta.domain.entity.OrderResponseDTO;
import dev.kinodesu.calculaconta.domain.model.ClientOrder;
import dev.kinodesu.calculaconta.domain.model.Order;
import dev.kinodesu.calculaconta.domain.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class OrderInputPort implements OrderUseCase {

    private final OrderOutputPort orderOutputPort;
    private final OrderMapper orderMapper;
    private final OrderService orderService;
    private final PushNotificationOutputPort pushNotificationOutputPort;

    @Override
    public void deleteOrder(UUID orderId) {
        orderOutputPort.deleteOrder(orderId);
    }

    @Override
    public OrderResponseDTO getOrderById(UUID orderId) {

        Order order = orderOutputPort.findById(orderId);

        return orderMapper.toResponse(order);
    }

    @Override
    public OrderResponseDTO createOrUpdateTableOrder(UUID tableId, OrderRequestDTO orderRequestDTO) {

        orderService.validateOrder(orderRequestDTO);

        // O mesmo cliente repetido na lista contaria duas vezes na divisão.
        List<UUID> clientIds = orderRequestDTO.getClientList().stream().distinct().toList();

        BigDecimal unitPrice = orderService.normalizeUnitPrice(orderRequestDTO.getUnitPrice());
        BigDecimal totalAmount = orderService.calculateTotalAmount(unitPrice, orderRequestDTO.getQuantity());
        BigDecimal pricePerPerson = orderService.calculatePricePerPerson(totalAmount, clientIds.size());
        List<BigDecimal> shares = orderService.splitAmount(totalAmount, clientIds.size());

        Order newOrder = orderMapper.toEntity(orderRequestDTO, tableId, totalAmount, pricePerPerson);
        newOrder.setUnitPrice(unitPrice);

        // Cada cliente recebe a sua parte exata; a soma das partes é igual ao total do pedido.
        List<ClientOrder> clientOrders = new ArrayList<>(clientIds.size());
        for (int i = 0; i < clientIds.size(); i++) {
            clientOrders.add(ClientOrder.builder()
                    .clientId(clientIds.get(i))
                    .amount(shares.get(i))
                    .build());
        }
        newOrder.setClientOrderList(clientOrders);

        boolean isNewOrder = orderRequestDTO.getOrderId() == null;

        Order saved = orderOutputPort.createOrUpdateTableOrder(newOrder);

        // Só pedidos novos avisam a mesa; editar um pedido não gera notificação.
        if (isNewOrder) {
            // Usa os dados calculados aqui: não depende do que o adaptador devolve.
            Order toNotify = Order.builder()
                    .orderId(saved.getOrderId())
                    .name(newOrder.getName())
                    .totalPrice(totalAmount)
                    .clientOrderList(clientOrders)
                    .build();
            pushNotificationOutputPort.notifyNewOrder(tableId, toNotify);
        }

        return orderMapper.toResponse(saved);
    }

    @Override
    public List<OrderResponseDTO> getAllOrdersByTableId(UUID tableId) {
        List<Order> orderList = orderOutputPort.findAllByTableId(tableId);
        return orderList.stream().map(orderMapper::toResponse).toList();
    }
}
