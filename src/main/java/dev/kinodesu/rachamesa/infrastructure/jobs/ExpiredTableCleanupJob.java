package dev.kinodesu.rachamesa.infrastructure.jobs;

import dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.repository.ClientOrderRepository;
import dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.repository.ClientRepository;
import dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.repository.OrderRepository;
import dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.repository.PushTokenRepository;
import dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.repository.TableRepository;
import dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.repository.TableKeyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Apaga mesas paradas com tudo o que pertence a elas (vínculos, pedidos, clientes, mesa),
 * nessa ordem, por causa das chaves estrangeiras. Cada mesa é apagada em sua própria transação.
 *
 * <p>Ligado por padrão ({@code CLEANUP_ENABLED=false} desliga). Conta o tempo desde a última
 * atividade: {@code CLEANUP_IDLE_HOURS} (padrão 24) para mesa sem pedidos e
 * {@code CLEANUP_RETENTION_HOURS} (padrão 72) para mesa com pedidos.</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.cleanup.enabled", havingValue = "true")
public class ExpiredTableCleanupJob {

    private final TableRepository tableRepository;
    private final OrderRepository orderRepository;
    private final ClientOrderRepository clientOrderRepository;
    private final ClientRepository clientRepository;
    private final PushTokenRepository pushTokenRepository;
    private final TableKeyRepository tableKeyRepository;
    private final TransactionTemplate transactionTemplate;

    @Value("${app.cleanup.idle-hours:24}")
    private long idleHours;

    @Value("${app.cleanup.retention-hours:72}")
    private long retentionHours;

    @Scheduled(cron = "${app.cleanup.cron:0 0 * * * *}")
    public void cleanExpiredTables() {
        LocalDateTime now = LocalDateTime.now();
        List<UUID> tableIds = tableRepository.findIdsInactiveSince(
                now.minusHours(idleHours), now.minusHours(retentionHours));

        int removed = 0;

        for (UUID tableId : tableIds) {
            try {
                transactionTemplate.executeWithoutResult(status -> {
                    clientOrderRepository.deleteAllByTableId(tableId);
                    orderRepository.deleteAllByTableId(tableId);
                    pushTokenRepository.deleteAllByTableId(tableId);
                    tableKeyRepository.deleteAllByTableId(tableId);
                    clientRepository.deleteAllByTableId(tableId);
                    tableRepository.deleteById(tableId);
                });
                removed++;
            } catch (RuntimeException ex) {
                log.error("Falha ao apagar a mesa expirada {}", tableId, ex);
            }
        }

        log.info("Limpeza de mesas expiradas: {} de {} removidas", removed, tableIds.size());
    }
}
