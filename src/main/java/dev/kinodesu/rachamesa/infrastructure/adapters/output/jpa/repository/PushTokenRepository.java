package dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.repository;

import dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.data.PushTokenData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface PushTokenRepository extends JpaRepository<PushTokenData, UUID> {

    @Query("SELECT p FROM clientPushToken p WHERE p.tableId = :tableId")
    List<PushTokenData> findAllByTableId(UUID tableId);

    @Modifying
    @Query("DELETE FROM clientPushToken p WHERE p.tableId = :tableId")
    void deleteAllByTableId(UUID tableId);

    @Modifying
    @Query("DELETE FROM clientPushToken p WHERE p.pushToken IN :tokens")
    void deleteAllByPushTokenIn(List<String> tokens);

    @Modifying
    @Query("DELETE FROM clientPushToken p WHERE p.clientId = :clientId")
    void deleteAllByClientId(UUID clientId);
}
