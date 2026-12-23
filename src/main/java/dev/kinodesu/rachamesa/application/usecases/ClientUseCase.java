package dev.kinodesu.rachamesa.application.usecases;

import dev.kinodesu.rachamesa.domain.entity.ClientRequestDTO;
import dev.kinodesu.rachamesa.domain.entity.ClientResponseDTO;

import java.util.List;
import java.util.UUID;

public interface ClientUseCase {
    ClientResponseDTO getClientById(UUID clientId);

    ClientResponseDTO createOrUpdateTableClient(UUID tableId, ClientRequestDTO clientRequestDTO);

    List<ClientResponseDTO> getAllClientsByTableId(UUID tableId);

    void updatePushToken(UUID clientId, String pushToken);

    /** Apaga o cliente e seus dados pessoais (nome, token de push, vínculos de pedidos). */
    void deleteClient(UUID clientId);
}
