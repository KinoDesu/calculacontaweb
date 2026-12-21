package dev.kinodesu.calculaconta.infrastructure.adapters.input.rest.billcalculator.v1;

import dev.kinodesu.calculaconta.api.ClientApiDelegate;
import dev.kinodesu.calculaconta.application.usecases.ClientUseCase;
import dev.kinodesu.calculaconta.domain.entity.ClientResponseDTO;
import dev.kinodesu.calculaconta.domain.entity.PushTokenRequestDTO;
import lombok.extern.slf4j.Slf4j;
import dev.kinodesu.calculaconta.infrastructure.config.AsyncConfig;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

@Component
@Slf4j
public class ClientDelegateImpl implements ClientApiDelegate {

    private final ClientUseCase clientUseCase;
    private final Executor executor;

    public ClientDelegateImpl(ClientUseCase clientUseCase, @Qualifier(AsyncConfig.API_EXECUTOR) Executor executor) {
        this.clientUseCase = clientUseCase;
        this.executor = executor;
    }

    @Override
    public CompletableFuture<ResponseEntity<ClientResponseDTO>> getClientById(UUID clientId) {
        return CompletableFuture.supplyAsync(() -> ResponseEntity.ok(clientUseCase.getClientById(clientId)), executor);
    }

    @Override
    public CompletableFuture<ResponseEntity<Void>> updateClientPushToken(UUID clientId, PushTokenRequestDTO pushTokenRequestDTO) {
        return CompletableFuture.supplyAsync(() -> {
            clientUseCase.updatePushToken(clientId, pushTokenRequestDTO.getPushToken());
            return ResponseEntity.noContent().build();
        }, executor);
    }
}
