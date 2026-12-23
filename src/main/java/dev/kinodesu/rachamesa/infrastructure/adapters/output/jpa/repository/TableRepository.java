package dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.repository;

import dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.data.TableData;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TableRepository extends JpaRepository<TableData, UUID> {

    @Query("""
                SELECT t
                FROM table t
                WHERE t.code = :tableCode
            """)
    Optional<TableData> findByCode(String tableCode);

    @Query("SELECT COUNT(t) FROM table t WHERE t.code = :tableCode")
    long countByCode(String tableCode);

    /**
     * Mesas paradas: sem pedidos desde {@code idleLimit} ou com pedidos desde {@code ordersLimit}.
     */
    @Query("""
                SELECT t.tableId
                FROM table t
                WHERE (COALESCE(t.lastModifiedDate, t.createdDate) <= :idleLimit
                       AND NOT EXISTS (SELECT o.orderId FROM order o WHERE o.tableData = t))
                   OR (COALESCE(t.lastModifiedDate, t.createdDate) <= :ordersLimit
                       AND NOT EXISTS (SELECT r.orderId FROM order r
                                       WHERE r.tableData = t AND r.lastModifiedDate > :ordersLimit))
            """)
    List<UUID> findIdsInactiveSince(LocalDateTime idleLimit, LocalDateTime ordersLimit);

    @Modifying
    @Query("UPDATE table t SET t.servicePercent = :servicePercent WHERE t.tableId = :tableId")
    int updateServicePercent(UUID tableId, int servicePercent);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM table t WHERE t.tableId = :tableId")
    Optional<TableData> findByIdForUpdate(UUID tableId);

    @Modifying
    @Query("UPDATE table t SET t.lastModifiedDate = :now WHERE t.tableId = :tableId")
    void touch(UUID tableId, LocalDateTime now);

    @Query("SELECT t.qrCode FROM table t WHERE t.tableId = :tableId")
    byte[] findQrCodeByTableId(UUID tableId);
}
