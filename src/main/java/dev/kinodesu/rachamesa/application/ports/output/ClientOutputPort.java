package dev.kinodesu.rachamesa.application.ports.output;

import dev.kinodesu.rachamesa.domain.model.Client;

import java.util.List;
import java.util.UUID;

public interface ClientOutputPort {
    Client findClientById(UUID clientId);

    Client createOrUpdateTableClient(Client client);

    List<Client> findAllClientsByTableId(UUID tableId);

    void deleteClient(UUID clientId);
}
