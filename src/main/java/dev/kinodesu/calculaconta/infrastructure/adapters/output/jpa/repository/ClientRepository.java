package dev.kinodesu.calculaconta.infrastructure.adapters.output.jpa.repository;

import dev.kinodesu.calculaconta.infrastructure.adapters.output.jpa.data.ClientData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ClientRepository extends JpaRepository<ClientData, UUID> {

    @Query("SELECT c FROM client c WHERE c.tableData.tableId = :tableId ORDER BY c.createdDate, c.clientId")
    List<ClientData> findAllByTableId(UUID tableId);

    @Query("SELECT COUNT(c) FROM client c WHERE c.tableData.tableId = :tableId")
    long countByTableId(UUID tableId);

    @Query("SELECT c.tableData.tableId FROM client c WHERE c.clientId = :clientId")
    UUID findTableIdByClientId(UUID clientId);

    @Modifying
    @Query("DELETE FROM client c WHERE c.tableData.tableId = :tableId")
    void deleteAllByTableId(UUID tableId);
}
