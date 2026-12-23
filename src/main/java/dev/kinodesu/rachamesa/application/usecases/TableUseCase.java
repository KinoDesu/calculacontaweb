package dev.kinodesu.rachamesa.application.usecases;

import dev.kinodesu.rachamesa.domain.entity.TableQrCodeResponseDTO;
import dev.kinodesu.rachamesa.domain.entity.TableRequestDTO;
import dev.kinodesu.rachamesa.domain.entity.TableResponseDTO;

import java.util.UUID;

public interface TableUseCase {
    void clearTableOrders(UUID tableId);

    TableResponseDTO createOrUpdateTable(TableRequestDTO tableRequestDTO);

    TableResponseDTO getTableById(UUID tableId);

    TableQrCodeResponseDTO getTableQrCode(UUID tableId);

    TableResponseDTO getTableByCode(String tableCode);

    TableResponseDTO createTableKey(String tableCode);

    TableResponseDTO updateServicePercent(UUID tableId, Integer servicePercent);
}
