package dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa;

import dev.kinodesu.rachamesa.application.ports.output.ClientOutputPort;
import dev.kinodesu.rachamesa.domain.exception.InvalidValueException;
import dev.kinodesu.rachamesa.domain.model.Client;
import dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.data.ClientData;
import dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.data.TableData;
import dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.mapper.ClientDataMapper;
import dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.repository.ClientOrderRepository;
import dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.repository.ClientRepository;
import dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.repository.PushTokenRepository;
import dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.repository.TableRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class ClientAdapterImpl implements ClientOutputPort {

    private final ClientRepository clientRepository;
    private final ClientOrderRepository clientOrderRepository;
    private final PushTokenRepository pushTokenRepository;
    private final TableRepository tableRepository;
    private final ClientDataMapper clientDataMapper;

    @Override
    public Client findClientById(UUID clientId) {
        return clientRepository.findById(clientId)
                .map(clientDataMapper::toEntity)
                .orElseThrow(() -> new EntityNotFoundException(String.format("Cliente %s não encontrado", clientId)));
    }

    @Override
    public Client createOrUpdateTableClient(Client client) {
        TableData table = tableRepository.findById(client.getTableId())
                .orElseThrow(() -> new EntityNotFoundException(
                        String.format("Mesa %s não encontrada", client.getTableId())));

        if (client.getClientId() != null) {
            // O cliente precisa existir e ser desta mesa.
            ClientData existingClient = clientRepository.findById(client.getClientId())
                    .filter(existing -> existing.getTableData() != null
                            && client.getTableId().equals(existing.getTableData().getTableId()))
                    .orElseThrow(() -> new EntityNotFoundException(
                            String.format("Cliente %s não encontrado", client.getClientId())));

            clientDataMapper.updateData(client, existingClient);

            return clientDataMapper.toEntity(clientRepository.save(existingClient));
        }

        if (clientRepository.countByTableId(client.getTableId()) >= table.getClientQuantity()) {
            throw new InvalidValueException(
                    String.format("A mesa já atingiu o limite de %d clientes", table.getClientQuantity()));
        }

        ClientData clientData = clientDataMapper.toData(client);
        clientData.setClientId(UUID.randomUUID());
        return clientDataMapper.toEntity(clientRepository.save(clientData));
    }

    @Override
    public List<Client> findAllClientsByTableId(UUID tableId) {
        return clientDataMapper.toEntity(clientRepository.findAllByTableId(tableId));
    }

    @Override
    @Transactional
    public void deleteClient(UUID clientId) {
        // 404 se o cliente não existe; os vínculos saem antes por causa das FKs.
        if (!clientRepository.existsById(clientId)) {
            throw new EntityNotFoundException(String.format("Cliente %s não encontrado", clientId));
        }

        clientOrderRepository.deleteAllByClientId(clientId);
        pushTokenRepository.deleteAllByClientId(clientId);
        clientRepository.deleteById(clientId);
    }
}
