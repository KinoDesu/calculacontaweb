package dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa;

import dev.kinodesu.rachamesa.application.ports.output.ClientOrderOutputPort;
import dev.kinodesu.rachamesa.domain.model.ClientOrder;
import dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.mapper.ClientOrderDataMapper;
import dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.repository.ClientOrderRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class ClientOrderAdapterImpl implements ClientOrderOutputPort {

    private final ClientOrderRepository clientOrderRepository;
    private final ClientOrderDataMapper clientOrderDataMapper;

    @Override
    public List<ClientOrder> findAllByOrderId(UUID orderId) {
        return clientOrderRepository.findAllByOrderClientIdOrderId(orderId)
                .stream()
                .map(clientOrderDataMapper::toEntity)
                .toList();
    }

    @Override
    @Transactional
    public void deleteAllByOrderId(UUID orderId) {
        clientOrderRepository.deleteAllByOrderId(orderId);
    }
}
