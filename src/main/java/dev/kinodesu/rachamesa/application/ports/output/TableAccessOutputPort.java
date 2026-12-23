package dev.kinodesu.rachamesa.application.ports.output;

import java.util.Optional;
import java.util.UUID;

public interface TableAccessOutputPort {
    void saveKey(String keyHash, UUID tableId);

    Optional<UUID> findTableIdByKeyHash(String keyHash);

    Optional<UUID> findTableIdByClientId(UUID clientId);

    Optional<UUID> findTableIdByOrderId(UUID orderId);

    /** Marca atividade na mesa, para ela não expirar. */
    void registerActivity(UUID tableId);
}
