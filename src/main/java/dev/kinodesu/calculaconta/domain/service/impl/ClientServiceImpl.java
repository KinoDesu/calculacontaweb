package dev.kinodesu.calculaconta.domain.service.impl;

import dev.kinodesu.calculaconta.domain.entity.ClientRequestDTO;
import dev.kinodesu.calculaconta.domain.exception.InvalidValueException;
import dev.kinodesu.calculaconta.domain.service.ClientService;
import org.springframework.stereotype.Component;

@Component
public class ClientServiceImpl implements ClientService {

    static final int MAX_CLIENT_NAME_LENGTH = 50;

    @Override
    public void validateClient(ClientRequestDTO client) {
        if (client == null || client.getName() == null || client.getName().isBlank()) {
            throw new InvalidValueException("Nome de cliente inválido");
        }

        if (client.getName().trim().length() > MAX_CLIENT_NAME_LENGTH) {
            throw new InvalidValueException("Nome de cliente muito longo");
        }
    }
}
