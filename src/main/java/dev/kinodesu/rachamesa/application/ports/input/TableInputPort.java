package dev.kinodesu.rachamesa.application.ports.input;

import dev.kinodesu.rachamesa.application.ports.input.mapper.TableMapper;
import dev.kinodesu.rachamesa.application.ports.input.mapper.TableQrCodeMapper;
import dev.kinodesu.rachamesa.application.ports.output.TableOutputPort;
import dev.kinodesu.rachamesa.application.usecases.TableUseCase;
import dev.kinodesu.rachamesa.domain.entity.TableQrCodeResponseDTO;
import dev.kinodesu.rachamesa.domain.entity.TableRequestDTO;
import dev.kinodesu.rachamesa.domain.entity.TableResponseDTO;
import dev.kinodesu.rachamesa.domain.service.TableService;
import dev.kinodesu.rachamesa.application.ports.output.ClientOutputPort;
import dev.kinodesu.rachamesa.application.usecases.TableAccessUseCase;
import dev.kinodesu.rachamesa.domain.model.Client;
import dev.kinodesu.rachamesa.domain.model.Table;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class TableInputPort implements TableUseCase {

    private final TableOutputPort tableOutputPort;
    private final TableMapper tableMapper;
    private final TableQrCodeMapper tableQrCodeMapper;
    private final TableService tableService;
    private final ClientOutputPort clientOutputPort;
    private final TableAccessUseCase tableAccessUseCase;

    /**
     * Endereço público do site, usado no link/QR de convite. Quando configurado,
     * o {@code redirectUrl} enviado pelo app é ignorado: o link do convite é
     * sempre o oficial, nunca um endereço arbitrário.
     */
    @Value("${app.public-url:}")
    private String publicUrl;

    @Override
    public void clearTableOrders(UUID tableId) {
        tableOutputPort.deleteAllOrdersByTableId(tableId);
    }

    /** Mesa, participantes e chave do criador são gravados juntos ou nada é gravado. */
    @Override
    @Transactional
    public TableResponseDTO createOrUpdateTable(TableRequestDTO tableRequestDTO) {
        tableService.validateTable(tableRequestDTO);

        boolean isNewTable = tableRequestDTO.getTableId() == null;
        List<String> names = tableRequestDTO.getClientNames() == null
                ? List.of()
                : tableRequestDTO.getClientNames();

        if (!isNewTable) {
            // Trava a mesa: dois aparelhos aumentando ao mesmo tempo não duplicam pessoas.
            Table current = tableOutputPort.getTableByIdForUpdate(tableRequestDTO.getTableId());
            int registered = clientOutputPort.findAllClientsByTableId(current.getTableId()).size();

            tableService.validateNewClients(
                    current.getClientQuantity(), tableRequestDTO.getClientQuantity(), registered, names);
        }

        Table saved = tableOutputPort.createOrUpdateTable(
                tableMapper.toEntity(tableRequestDTO), inviteBaseUrl(tableRequestDTO));

        List<Client> created = new ArrayList<>(names.size());
        for (String name : names) {
            created.add(clientOutputPort.createOrUpdateTableClient(
                    Client.builder().name(name.trim()).tableId(saved.getTableId()).build()));
        }

        TableResponseDTO response = tableMapper.toResponse(saved);

        if (isNewTable) {
            response.setCreatorClientId(created.get(0).getClientId());
            response.setTableKey(tableAccessUseCase.issueKey(saved.getTableId()));
        }

        return response;
    }

    @Override
    @Transactional
    public TableResponseDTO createTableKey(String tableCode) {
        TableResponseDTO response = getTableByCode(tableCode);
        response.setTableKey(tableAccessUseCase.issueKey(response.getTableId()));
        // Alguém entrando conta como atividade.
        tableAccessUseCase.registerActivity(response.getTableId());
        return response;
    }

    @Override
    public TableResponseDTO updateServicePercent(UUID tableId, Integer servicePercent) {
        tableService.validateServicePercent(servicePercent);
        return tableMapper.toResponse(tableOutputPort.updateServicePercent(tableId, servicePercent));
    }

    @Override
    public TableResponseDTO getTableById(UUID tableId) {
        return tableMapper.toResponse(tableOutputPort.getTableById(tableId));
    }

    @Override
    public TableQrCodeResponseDTO getTableQrCode(UUID tableId) {
        return tableQrCodeMapper.toResponse(tableOutputPort.getTableById(tableId));
    }

    @Override
    public TableResponseDTO getTableByCode(String tableCode) {
        tableService.validateTableCode(tableCode);
        return tableMapper.toResponse(tableOutputPort.getTableByCode(tableCode.trim()));
    }

    private URI inviteBaseUrl(TableRequestDTO request) {
        String base = publicUrl != null && !publicUrl.isBlank()
                ? publicUrl
                : request.getRedirectUrl() == null ? null : request.getRedirectUrl().toString();

        return base == null ? null : URI.create(base);
    }
}
