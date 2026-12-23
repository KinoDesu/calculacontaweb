package dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.repository;

import dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.data.OrderData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OrderRepository extends JpaRepository<OrderData, UUID> {

    // Ordem fixa: sem ORDER BY o banco pode reordenar a lista a cada consulta (o app faz polling).
    // O segundo JOIN FETCH traz o cliente junto e evita uma consulta extra por cliente.
    @Query("""
                SELECT o
                FROM order o
                JOIN FETCH o.clientOrderDataList oc
                JOIN FETCH oc.clientData
                WHERE o.tableData.tableId = :tableId
                ORDER BY o.createdDate, o.orderId
            """)
    List<OrderData> findAllByTableId(UUID tableId);

    @Query("SELECT o.tableData.tableId FROM order o WHERE o.orderId = :orderId")
    UUID findTableIdByOrderId(UUID orderId);

    @Modifying
    @Query("DELETE FROM order o WHERE o.tableData.tableId = :tableId")
    void deleteAllByTableId(UUID tableId);

    @Query("""
                SELECT DISTINCT o
                FROM order o
                LEFT JOIN FETCH o.clientOrderDataList oc
                LEFT JOIN FETCH oc.clientData
                WHERE o.orderId = :orderId
            """)
    Optional<OrderData> findByIdWithClients(UUID orderId);
}
