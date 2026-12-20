package dev.kinodesu.calculaconta.domain.service.impl;

import dev.kinodesu.calculaconta.domain.entity.OrderRequestDTO;
import dev.kinodesu.calculaconta.domain.exception.InvalidValueException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OrderServiceImplTest {

    private final OrderServiceImpl service = new OrderServiceImpl();

    private static OrderRequestDTO validOrder() {
        OrderRequestDTO order = new OrderRequestDTO();
        order.setName("Coca-Cola");
        order.setUnitPrice(7.5);
        order.setQuantity(2);
        order.setClientList(new ArrayList<>(List.of(UUID.randomUUID())));
        return order;
    }

    @Test
    void acceptsValidOrder() {
        assertDoesNotThrow(() -> service.validateOrder(validOrder()));
    }

    @Test
    void rejectsOrderWithoutClients() {
        OrderRequestDTO empty = validOrder();
        empty.setClientList(new ArrayList<>());
        assertThrows(InvalidValueException.class, () -> service.validateOrder(empty));

        OrderRequestDTO nullList = validOrder();
        nullList.setClientList(null);
        assertThrows(InvalidValueException.class, () -> service.validateOrder(nullList));
    }

    @Test
    void rejectsNullClientId() {
        OrderRequestDTO order = validOrder();
        order.setClientList(Arrays.asList(UUID.randomUUID(), null));
        assertThrows(InvalidValueException.class, () -> service.validateOrder(order));
    }

    @Test
    void rejectsInvalidNameQuantityAndPrice() {
        OrderRequestDTO blankName = validOrder();
        blankName.setName("  ");
        assertThrows(InvalidValueException.class, () -> service.validateOrder(blankName));

        OrderRequestDTO zeroQuantity = validOrder();
        zeroQuantity.setQuantity(0);
        assertThrows(InvalidValueException.class, () -> service.validateOrder(zeroQuantity));

        OrderRequestDTO hugeQuantity = validOrder();
        hugeQuantity.setQuantity(OrderServiceImpl.MAX_QUANTITY + 1);
        assertThrows(InvalidValueException.class, () -> service.validateOrder(hugeQuantity));

        OrderRequestDTO zeroPrice = validOrder();
        zeroPrice.setUnitPrice(0.0);
        assertThrows(InvalidValueException.class, () -> service.validateOrder(zeroPrice));

        OrderRequestDTO tinyPrice = validOrder();
        tinyPrice.setUnitPrice(0.004);
        assertThrows(InvalidValueException.class, () -> service.validateOrder(tinyPrice));
    }

    @Test
    void normalizesUnitPriceToTwoDecimals() {
        assertEquals(new BigDecimal("19.90"), service.normalizeUnitPrice(19.9));
        assertEquals(new BigDecimal("0.01"), service.normalizeUnitPrice(0.005));
    }

    @Test
    void rejectsUnitPriceAboveColumnLimit() {
        assertThrows(InvalidValueException.class, () -> service.normalizeUnitPrice(100_000_000.0));
        assertThrows(InvalidValueException.class, () -> service.normalizeUnitPrice(Double.NaN));
        assertThrows(InvalidValueException.class, () -> service.normalizeUnitPrice(null));
    }

    @Test
    void totalHasNoFloatingPointNoise() {
        // 19.9 * 3 em double dá 59.699999999999996
        assertEquals(new BigDecimal("59.70"), service.calculateTotalAmount(new BigDecimal("19.90"), 3));
    }

    @Test
    void rejectsTotalAboveColumnLimit() {
        assertThrows(InvalidValueException.class,
                () -> service.calculateTotalAmount(new BigDecimal("99999999.99"), 2));
    }

    @Test
    void splitAmountKeepsTheTotal() {
        List<BigDecimal> shares = service.splitAmount(new BigDecimal("10.00"), 3);

        assertEquals(new BigDecimal("10.00"), shares.stream().reduce(BigDecimal.ZERO, BigDecimal::add));
        assertEquals(new BigDecimal("3.33"), service.calculatePricePerPerson(new BigDecimal("10.00"), 3));
    }
}
