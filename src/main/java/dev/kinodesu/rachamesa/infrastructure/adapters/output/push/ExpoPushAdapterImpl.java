package dev.kinodesu.rachamesa.infrastructure.adapters.output.push;

import dev.kinodesu.rachamesa.application.ports.output.PushNotificationOutputPort;
import dev.kinodesu.rachamesa.domain.model.ClientOrder;
import dev.kinodesu.rachamesa.domain.model.Order;
import dev.kinodesu.rachamesa.domain.service.NewOrderMessages;
import dev.kinodesu.rachamesa.domain.service.NewOrderMessages.Message;
import dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.data.PushTokenData;
import dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.data.TableData;
import dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.repository.ClientRepository;
import dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.repository.PushTokenRepository;
import dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.repository.TableRepository;
import dev.kinodesu.rachamesa.infrastructure.config.AsyncConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executor;

/** Envia as notificações pelo serviço de push do Expo. Falhas são só registradas em log. */
@Slf4j
@Component
public class ExpoPushAdapterImpl implements PushNotificationOutputPort {

    private static final int MAX_BATCH = 100;

    private final PushTokenRepository pushTokenRepository;
    private final TableRepository tableRepository;
    private final ClientRepository clientRepository;
    private final Executor executor;
    private final RestClient restClient;
    private final boolean enabled;

    public ExpoPushAdapterImpl(PushTokenRepository pushTokenRepository,
                               TableRepository tableRepository,
                               ClientRepository clientRepository,
                               @Qualifier(AsyncConfig.PUSH_EXECUTOR) Executor executor,
                               @Value("${app.push.enabled:true}") boolean enabled,
                               @Value("${app.push.url:https://exp.host/--/api/v2/push/send}") String url,
                               @Value("${app.push.connect-timeout-ms:3000}") int connectTimeoutMs,
                               @Value("${app.push.read-timeout-ms:10000}") int readTimeoutMs) {
        this.pushTokenRepository = pushTokenRepository;
        this.tableRepository = tableRepository;
        this.clientRepository = clientRepository;
        this.executor = executor;
        this.enabled = enabled;

        // Timeouts explícitos: uma chamada travada ao Expo não pode segurar
        // a thread de push por tempo indeterminado.
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(connectTimeoutMs);
        requestFactory.setReadTimeout(readTimeoutMs);
        this.restClient = RestClient.builder().baseUrl(url).requestFactory(requestFactory).build();
    }

    @Override
    @Transactional
    public void saveToken(UUID clientId, String pushToken) {
        UUID tableId = clientRepository.findTableIdByClientId(clientId);

        // O mesmo aparelho pode ter outro cliente salvo (mudou de mesa): fica só com o mais recente.
        pushTokenRepository.deleteAllByPushTokenIn(List.of(pushToken));
        pushTokenRepository.save(PushTokenData.builder()
                .clientId(clientId)
                .tableId(tableId)
                .pushToken(pushToken)
                .build());
    }

    @Override
    public void notifyNewOrder(UUID tableId, Order order) {
        if (!enabled) {
            return;
        }

        try {
            executor.execute(() -> send(tableId, order));
        } catch (RuntimeException ex) {
            log.warn("Não foi possível enfileirar a notificação do pedido {}", order.getOrderId(), ex);
        }
    }

    private void send(UUID tableId, Order order) {
        try {
            List<PushTokenData> tokens = pushTokenRepository.findAllByTableId(tableId);
            if (tokens.isEmpty()) {
                return;
            }

            String tableName = tableRepository.findById(tableId).map(TableData::getName).orElse("Mesa");

            List<ClientOrder> participants = order.getClientOrderList();
            Map<UUID, BigDecimal> shares = new HashMap<>();
            participants.forEach(co -> shares.put(co.getClientId(), co.getAmount()));

            List<Map<String, Object>> messages = new ArrayList<>();
            for (PushTokenData token : tokens) {
                BigDecimal share = shares.get(token.getClientId());
                Message message = share != null
                        ? NewOrderMessages.forParticipant(tableName, order.getName(), order.getTotalPrice(), participants.size(), share)
                        : NewOrderMessages.forOthers(tableName, order.getName(), order.getTotalPrice(), participants.size());

                Map<String, Object> payload = new HashMap<>();
                payload.put("to", token.getPushToken());
                payload.put("title", message.title());
                payload.put("body", message.body());
                payload.put("sound", "default");
                payload.put("channelId", "orders");
                payload.put("data", Map.of("orderId", String.valueOf(order.getOrderId())));
                messages.add(payload);
            }

            for (int from = 0; from < messages.size(); from += MAX_BATCH) {
                List<Map<String, Object>> batch = messages.subList(from, Math.min(from + MAX_BATCH, messages.size()));
                deliver(batch);
            }
        } catch (RuntimeException ex) {
            log.warn("Falha ao enviar notificações do pedido {}", order.getOrderId(), ex);
        }
    }

    private void deliver(List<Map<String, Object>> batch) {
        JsonNode response = restClient.post()
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(batch)
                .retrieve()
                .body(JsonNode.class);

        JsonNode data = response == null ? null : response.get("data");
        if (data == null || !data.isArray()) {
            return;
        }

        // A resposta vem na mesma ordem do envio; remove tokens de aparelhos que não existem mais.
        List<String> invalid = new ArrayList<>();
        for (int i = 0; i < data.size() && i < batch.size(); i++) {
            JsonNode item = data.get(i);
            if ("error".equals(item.path("status").asString(""))
                    && "DeviceNotRegistered".equals(item.path("details").path("error").asString(""))) {
                invalid.add(String.valueOf(batch.get(i).get("to")));
            }
        }

        if (!invalid.isEmpty()) {
            pushTokenRepository.deleteAllByPushTokenIn(invalid);
        }
    }
}
