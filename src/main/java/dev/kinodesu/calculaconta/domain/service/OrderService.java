package dev.kinodesu.calculaconta.domain.service;

import dev.kinodesu.calculaconta.domain.entity.OrderRequestDTO;

import java.math.BigDecimal;
import java.util.List;

public interface OrderService {

    /**
     * Valida o valor unitário e o devolve com 2 casas decimais.
     */
    BigDecimal normalizeUnitPrice(Double unitPrice);

    BigDecimal calculateTotalAmount(BigDecimal unitPrice, int quantity);

    /**
     * Valor médio por pessoa (apenas informativo; os valores gravados por cliente vêm de {@link #splitAmount}).
     */
    BigDecimal calculatePricePerPerson(BigDecimal totalAmount, int clientQuantity);

    /**
     * Divide o total entre os clientes sem perder centavos: a soma das partes é igual ao total.
     */
    List<BigDecimal> splitAmount(BigDecimal totalAmount, int clientQuantity);

    void validateOrder(OrderRequestDTO order);
}
