package dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa;

import dev.kinodesu.rachamesa.application.ports.output.TableAccessOutputPort;
import dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.data.TableKeyData;
import dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.repository.ClientRepository;
import dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.repository.OrderRepository;
import dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.repository.TableKeyRepository;
import dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.repository.TableRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class TableAccessAdapterImpl implements TableAccessOutputPort {

    private final TableKeyRepository tableKeyRepository;
    private final TableRepository tableRepository;
    private final ClientRepository clientRepository;
    private final OrderRepository orderRepository;

    @Override
    public void saveKey(String keyHash, UUID tableId) {
        tableKeyRepository.save(new TableKeyData(keyHash, tableId, LocalDateTime.now()));
    }

    @Override
    public Optional<UUID> findTableIdByKeyHash(String keyHash) {
        return tableKeyRepository.findById(keyHash).map(TableKeyData::getTableId);
    }

    @Override
    public Optional<UUID> findTableIdByClientId(UUID clientId) {
        return Optional.ofNullable(clientRepository.findTableIdByClientId(clientId));
    }

    @Override
    public Optional<UUID> findTableIdByOrderId(UUID orderId) {
        return Optional.ofNullable(orderRepository.findTableIdByOrderId(orderId));
    }

    @Override
    @Transactional
    public void registerActivity(UUID tableId) {
        tableRepository.touch(tableId, LocalDateTime.now());
    }
}
