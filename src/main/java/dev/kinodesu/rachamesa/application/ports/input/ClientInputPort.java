package dev.kinodesu.rachamesa.application.ports.input;

import dev.kinodesu.rachamesa.application.ports.input.mapper.ClientMapper;
import dev.kinodesu.rachamesa.application.ports.output.ClientOutputPort;
import dev.kinodesu.rachamesa.application.ports.output.PushNotificationOutputPort;
import dev.kinodesu.rachamesa.application.usecases.ClientUseCase;
import dev.kinodesu.rachamesa.domain.entity.ClientRequestDTO;
import dev.kinodesu.rachamesa.domain.entity.ClientResponseDTO;
import dev.kinodesu.rachamesa.domain.service.ClientService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

@Component
@RequiredArgsConstructor
public class ClientInputPort implements ClientUseCase {

    // Só tokens do serviço de push do Expo: impede cadastrar texto arbitrário
    // (ou token de outro projeto) que derrubaria os envios da mesa.
    private static final Pattern EXPO_PUSH_TOKEN =
            Pattern.compile("^(ExponentPushToken|ExpoPushToken)\\[[A-Za-z0-9_-]{10,190}\\]$");

    private final ClientOutputPort clientOutputPort;
    private final ClientMapper clientMapper;
    private final ClientService clientService;
    private final PushNotificationOutputPort pushNotificationOutputPort;

    @Override
    public ClientResponseDTO getClientById(UUID clientId) {
        return clientMapper.toResponse(clientOutputPort.findClientById(clientId));
    }

    @Override
    public ClientResponseDTO createOrUpdateTableClient(UUID tableId, ClientRequestDTO clientRequestDTO) {
        clientService.validateClient(clientRequestDTO);
        return clientMapper.toResponse(clientOutputPort.createOrUpdateTableClient(clientMapper.toEntity(clientRequestDTO, tableId)));
    }

    @Override
    public List<ClientResponseDTO> getAllClientsByTableId(UUID tableId) {
        return clientMapper.toResponse(clientOutputPort.findAllClientsByTableId(tableId));
    }

    @Override
    public void updatePushToken(UUID clientId, String pushToken) {
        if (pushToken == null || !EXPO_PUSH_TOKEN.matcher(pushToken.trim()).matches()) {
            throw new dev.kinodesu.rachamesa.domain.exception.InvalidValueException("Token de notificação inválido");
        }
        // Garante que o cliente existe (404 caso contrário) e pertence à mesa
        // da chave usada (conferido no interceptor).
        clientOutputPort.findClientById(clientId);
        pushNotificationOutputPort.saveToken(clientId, pushToken.trim());
    }

    @Override
    public void deleteClient(UUID clientId) {
        // Apaga vínculos de pedidos e o token de push junto com o cliente.
        clientOutputPort.deleteClient(clientId);
    }
}
