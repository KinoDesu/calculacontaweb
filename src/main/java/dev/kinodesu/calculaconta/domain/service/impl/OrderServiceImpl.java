package dev.kinodesu.calculaconta.domain.service.impl;

import dev.kinodesu.calculaconta.domain.entity.OrderRequestDTO;
import dev.kinodesu.calculaconta.domain.exception.InvalidValueException;
import dev.kinodesu.calculaconta.domain.service.MoneySplitter;
import dev.kinodesu.calculaconta.domain.service.OrderService;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Component
public class OrderServiceImpl implements OrderService {

    /**
     * Maior valor que cabe nas colunas numeric(10,2).
     */
    static final BigDecimal MAX_AMOUNT = new BigDecimal("99999999.99");
    static final int MAX_QUANTITY = 1000;
    static final int MAX_ITEM_NAME_LENGTH = 100;

    @Override
    public BigDecimal normalizeUnitPrice(Double unitPrice) {
        if (unitPrice == null || !Double.isFinite(unitPrice)) {
            throw new InvalidValueException("Valor inválido para pedido. Valor deve ser maior que 0 (zero)");
        }

        BigDecimal price = BigDecimal.valueOf(unitPrice).setScale(2, RoundingMode.HALF_UP);

        if (price.signum() <= 0) {
            throw new InvalidValueException("Valor inválido para pedido. Valor deve ser maior que 0 (zero)");
        }

        if (price.compareTo(MAX_AMOUNT) > 0) {
            throw new InvalidValueException("Valor do item acima do limite permitido");
        }

        return price;
    }

    @Override
    public BigDecimal calculateTotalAmount(BigDecimal unitPrice, int quantity) {
        BigDecimal total = unitPrice
                .multiply(BigDecimal.valueOf(quantity))
                .setScale(2, RoundingMode.HALF_UP);

        if (total.compareTo(MAX_AMOUNT) > 0) {
            throw new InvalidValueException("Valor total do pedido acima do limite permitido");
        }

        return total;
    }

    @Override
    public BigDecimal calculatePricePerPerson(BigDecimal totalAmount, int clientQuantity) {
        return totalAmount.divide(BigDecimal.valueOf(clientQuantity), 2, RoundingMode.HALF_UP);
    }

    @Override
    public List<BigDecimal> splitAmount(BigDecimal totalAmount, int clientQuantity) {
        return MoneySplitter.split(totalAmount, clientQuantity);
    }

    @Override
    public void validateOrder(OrderRequestDTO order) {
        if (order == null) {
            throw new InvalidValueException("Pedido inválido");
        }

        if (order.getQuantity() == null || order.getQuantity() <= 0) {
            throw new InvalidValueException("Valor inválido para quantidade de itens");
        }

        if (order.getQuantity() > MAX_QUANTITY) {
            throw new InvalidValueException("Quantidade de itens acima do limite permitido");
        }

        normalizeUnitPrice(order.getUnitPrice());

        if (order.getName() == null || order.getName().isBlank()) {
            throw new InvalidValueException("Nome do item inválido");
        }

        if (order.getName().trim().length() > MAX_ITEM_NAME_LENGTH) {
            throw new InvalidValueException("Nome do item muito longo");
        }

        if (order.getClientList() == null || order.getClientList().isEmpty()) {
            throw new InvalidValueException("Quantidade de clientes inválida");
        }

        if (order.getClientList().stream().anyMatch(java.util.Objects::isNull)) {
            throw new InvalidValueException("Cliente inválido na lista do pedido");
        }
    }
}
