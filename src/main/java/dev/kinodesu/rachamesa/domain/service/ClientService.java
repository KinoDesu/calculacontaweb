package dev.kinodesu.rachamesa.domain.service;

import dev.kinodesu.rachamesa.domain.entity.ClientRequestDTO;

public interface ClientService {
    void validateClient(ClientRequestDTO client);
}
