package dev.kinodesu.calculaconta.infrastructure.adapters.output.jpa;

import dev.kinodesu.calculaconta.application.ports.output.ClientOrderOutputPort;
import dev.kinodesu.calculaconta.application.ports.output.OrderOutputPort;
import dev.kinodesu.calculaconta.domain.exception.InvalidValueException;
import dev.kinodesu.calculaconta.domain.model.ClientOrder;
import dev.kinodesu.calculaconta.domain.model.Order;
import dev.kinodesu.calculaconta.infrastructure.adapters.output.jpa.data.ClientData;
import dev.kinodesu.calculaconta.infrastructure.adapters.output.jpa.data.ClientOrderData;
import dev.kinodesu.calculaconta.infrastructure.adapters.output.jpa.data.OrderClientId;
import dev.kinodesu.calculaconta.infrastructure.adapters.output.jpa.data.OrderData;
import dev.kinodesu.calculaconta.infrastructure.adapters.output.jpa.mapper.OrderDataMapper;
import dev.kinodesu.calculaconta.infrastructure.adapters.output.jpa.repository.ClientRepository;
import dev.kinodesu.calculaconta.infrastructure.adapters.output.jpa.repository.OrderRepository;
import dev.kinodesu.calculaconta.infrastructure.adapters.output.jpa.repository.TableRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class OrderAdapterImpl implements OrderOutputPort {

    private final OrderRepository orderRepository;
    private final OrderDataMapper orderDataMapper;
    private final ClientRepository clientRepository;
    private final TableRepository tableRepository;
    private final ClientOrderOutputPort clientOrderAdapter;
    private final TransactionTemplate transactionTemplate;

    @Override
    public void deleteOrder(UUID orderId) {
        orderRepository.deleteById(orderId);
    }

    @Override
    public Order findById(UUID orderId) {
        return orderRepository.findByIdWithClients(orderId)
                .map(orderDataMapper::toEntity)
                .orElseThrow(() -> new EntityNotFoundException(String.format("Pedido %s não encontrado", orderId)));
    }

    @Override
    public Order createOrUpdateTableOrder(Order order) {
        if (!tableRepository.existsById(order.getTableId())) {
            throw new EntityNotFoundException(String.format("Mesa %s não encontrada", order.getTableId()));
        }

        if (order.getOrderId() != null) {
            // O pedido precisa existir e ser desta mesa.
            OrderData existingOrder = orderRepository.findById(order.getOrderId())
                    .filter(existing -> existing.getTableData() != null
                            && order.getTableId().equals(existing.getTableData().getTableId()))
                    .orElseThrow(() -> new EntityNotFoundException(
                            String.format("Pedido %s não encontrado", order.getOrderId())));

            // Tudo é validado ANTES de apagar qualquer coisa.
            List<ClientOrderData> clientOrderList = createClientOrderList(order, existingOrder);

            // Apagar os vínculos antigos e gravar os novos acontece em uma única transação:
            // se algo falhar, o pedido continua com os clientes que tinha.
            OrderData saved = transactionTemplate.execute(status -> {
                clientOrderAdapter.deleteAllByOrderId(order.getOrderId());
                existingOrder.setClientOrderDataList(clientOrderList);
                orderDataMapper.updateData(order, existingOrder);

                return orderRepository.save(existingOrder);
            });

            return orderDataMapper.toEntity(saved);
        }

        OrderData orderData = orderDataMapper.toData(order);
        orderData.setOrderId(UUID.randomUUID());
        orderData.setClientOrderDataList(createClientOrderList(order, orderData));

        return orderDataMapper.toEntity(orderRepository.save(orderData));
    }

    private List<ClientOrderData> createClientOrderList(Order order, OrderData orderData) {
        Map<UUID, ClientOrderData> clientOrderByClientId = new LinkedHashMap<>();

        for (ClientOrder item : order.getClientOrderList()) {
            UUID clientId = item.getClientId();

            if (clientId == null) {
                throw new InvalidValueException("Cliente inválido na lista do pedido");
            }

            if (clientOrderByClientId.containsKey(clientId)) {
                continue;
            }

            ClientData clientData = clientRepository.findById(clientId)
                    .orElseThrow(() -> new EntityNotFoundException(
                            String.format("Cliente %s não encontrado", clientId)));

            // Impede misturar clientes de outra mesa no pedido.
            if (clientData.getTableData() == null
                    || !order.getTableId().equals(clientData.getTableData().getTableId())) {
                throw new InvalidValueException(
                        String.format("Cliente %s não pertence a esta mesa", clientId));
            }

            clientOrderByClientId.put(clientId, ClientOrderData.builder()
                    .orderClientId(new OrderClientId(
                            clientData.getClientId(),
                            orderData.getOrderId()
                    ))
                    .orderData(orderData)
                    .clientData(clientData)
                    .value(item.getAmount() != null ? item.getAmount() : order.getPricePerPerson())
                    .build());
        }

        return new ArrayList<>(clientOrderByClientId.values());
    }

    @Override
    public List<Order> findAllByTableId(UUID tableId) {
        return orderDataMapper.toEntity(orderRepository.findAllByTableId(tableId));
    }
}
