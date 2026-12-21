package dev.kinodesu.rachamesa.application.ports.output;

import dev.kinodesu.rachamesa.domain.model.ClientOrder;

import java.util.List;
import java.util.UUID;

public interface ClientOrderOutputPort {
    List<ClientOrder> findAllByOrderId(UUID orderId);

    void deleteAllByOrderId(UUID orderId);
}
