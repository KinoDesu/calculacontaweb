package dev.kinodesu.calculaconta.infrastructure.adapters.output.jpa.data;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;

import java.sql.Types;
import java.util.UUID;

/** Token de push do aparelho de um cliente. Uma linha por cliente. */
@Table(name = "tb_client_push_token")
@Entity(name = "clientPushToken")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PushTokenData {

    @Id
    @JdbcTypeCode(Types.VARCHAR)
    @Column(name = "client_id", nullable = false, length = 36)
    private UUID clientId;

    @JdbcTypeCode(Types.VARCHAR)
    @Column(name = "table_id", nullable = false, length = 36)
    private UUID tableId;

    @Column(name = "push_token", nullable = false, length = 200)
    private String pushToken;
}
