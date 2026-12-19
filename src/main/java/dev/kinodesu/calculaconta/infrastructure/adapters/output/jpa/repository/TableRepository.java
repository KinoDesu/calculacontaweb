package dev.kinodesu.calculaconta.infrastructure.adapters.output.jpa.repository;

import dev.kinodesu.calculaconta.infrastructure.adapters.output.jpa.data.TableData;
import org.springframework.data.jpa.repository.JpaRepository;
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

    @Query("SELECT t.tableId FROM table t WHERE t.createdDate <= :expirationDate")
    List<UUID> findIdsCreatedBefore(LocalDateTime expirationDate);

    @Query("SELECT t.qrCode FROM table t WHERE t.tableId = :tableId")
    byte[] findQrCodeByTableId(UUID tableId);
}
