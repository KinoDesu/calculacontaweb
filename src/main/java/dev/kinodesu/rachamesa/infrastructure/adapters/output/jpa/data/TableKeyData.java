package dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.data;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;

import java.sql.Types;
import java.time.LocalDateTime;
import java.util.UUID;

/** Chave de acesso de um aparelho a uma mesa. Só o hash é guardado. */
@Table(name = "tb_table_key")
@Entity(name = "tableKey")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class TableKeyData {

    @Id
    @Column(name = "key_hash", nullable = false, length = 64)
    private String keyHash;

    @JdbcTypeCode(Types.VARCHAR)
    @Column(name = "table_id", nullable = false, length = 36)
    private UUID tableId;

    @Column(name = "created_date", nullable = false)
    private LocalDateTime createdDate;
}
