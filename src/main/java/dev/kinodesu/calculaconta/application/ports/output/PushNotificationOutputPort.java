package dev.kinodesu.calculaconta.application.ports.output;

import dev.kinodesu.calculaconta.domain.model.Order;

import java.util.UUID;

public interface PushNotificationOutputPort {

    void saveToken(UUID clientId, String pushToken);

    /** Avisa a mesa inteira sobre um pedido novo. Nunca lança exceção: falha de push não derruba o pedido. */
    void notifyNewOrder(UUID tableId, Order order);
}
