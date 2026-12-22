package dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.repository;

import dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.data.TableKeyData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface TableKeyRepository extends JpaRepository<TableKeyData, String> {

    @Modifying
    @Query("DELETE FROM tableKey k WHERE k.tableId = :tableId")
    void deleteAllByTableId(UUID tableId);
}
