package dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageConfig;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import dev.kinodesu.rachamesa.application.ports.output.TableOutputPort;
import dev.kinodesu.rachamesa.domain.model.Table;
import dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.data.TableData;
import dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.mapper.TableDataMapper;
import dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.repository.ClientOrderRepository;
import dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.repository.OrderRepository;
import dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.repository.TableRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.security.SecureRandom;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class TableAdapterImpl implements TableOutputPort {

    // Sem 0/O, 1/I/L: o código é digitado à mão a partir do QR/tela de convite.
    private static final String CODE_ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
    private static final int CODE_LENGTH = 6;
    private static final int CODE_MAX_ATTEMPTS = 20;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final OrderRepository orderRepository;
    private final TableRepository tableRepository;
    private final TableDataMapper tableDataMapper;
    private final ClientOrderRepository clientOrderRepository;

    @Override
    @Transactional
    public void deleteAllOrdersByTableId(UUID tableId) {
        clientOrderRepository.deleteAllByTableId(tableId);
        orderRepository.deleteAllByTableId(tableId);
    }

    @Override
    public Table createOrUpdateTable(Table table, URI redirectUrl) {
        if (table.getTableId() != null) {
            TableData existingTable = tableRepository.findById(table.getTableId())
                    .orElseThrow(() -> new EntityNotFoundException(
                            String.format("Mesa %s não encontrada", table.getTableId())));
            tableDataMapper.updateDate(table, existingTable);

            return tableDataMapper.toEntity(tableRepository.save(existingTable));
        }

        String tableCode = generateUniqueTableCode();

        Table newTable = Table.builder()
                .tableId(UUID.randomUUID())
                .name(table.getName())
                .clientQuantity(table.getClientQuantity())
                .qrCode(generateQrCode(String.format("%s/table/%s", stripTrailingSlashes(redirectUrl.toString()), tableCode)))
                .code(tableCode)
                .build();

        TableData tableData = tableDataMapper.toData(newTable);
        return tableDataMapper.toEntity(tableRepository.save(tableData));
    }

    @Override
    @Transactional
    public Table updateServicePercent(UUID tableId, int servicePercent) {
        // Atualiza só a coluna, para não sobrescrever uma edição simultânea de nome ou quantidade.
        if (tableRepository.updateServicePercent(tableId, servicePercent) == 0) {
            throw new EntityNotFoundException(String.format("Mesa %s não encontrada", tableId));
        }

        return getTableById(tableId);
    }

    @Override
    public Table getTableById(UUID tableId) {
        return tableDataMapper.toEntity(tableRepository.findById(tableId).orElseThrow(() -> new EntityNotFoundException(String.format("Mesa %s não encontrada", tableId))));
    }

    @Override
    public Table getTableByIdForUpdate(UUID tableId) {
        return tableDataMapper.toEntity(tableRepository.findByIdForUpdate(tableId).orElseThrow(() -> new EntityNotFoundException(String.format("Mesa %s não encontrada", tableId))));
    }

    @Override
    public Table getTableByCode(String tableCode) {
        // Código exato primeiro; se não achar, tenta em maiúsculas (os códigos novos são todos maiúsculos).
        TableData tableData = findByExactCode(tableCode)
                .or(() -> findByExactCode(tableCode.toUpperCase()))
                .orElseThrow(() -> new EntityNotFoundException(String.format("Mesa %s não encontrada", tableCode)));

        return tableDataMapper.toEntity(tableData);
    }

    private Optional<TableData> findByExactCode(String tableCode) {
        // A comparação exata evita falso positivo em bancos com collation que ignora maiúsculas.
        return tableRepository.findByCode(tableCode)
                .filter(table -> tableCode.equals(table.getCode()));
    }

    private String generateUniqueTableCode() {
        for (int attempt = 0; attempt < CODE_MAX_ATTEMPTS; attempt++) {
            StringBuilder code = new StringBuilder(CODE_LENGTH);

            for (int i = 0; i < CODE_LENGTH; i++) {
                code.append(CODE_ALPHABET.charAt(RANDOM.nextInt(CODE_ALPHABET.length())));
            }

            if (tableRepository.countByCode(code.toString()) == 0) {
                return code.toString();
            }
        }

        throw new IllegalStateException("Não foi possível gerar um código de mesa único");
    }

    private static String stripTrailingSlashes(String url) {
        int end = url.length();

        while (end > 0 && url.charAt(end - 1) == '/') {
            end--;
        }

        return url.substring(0, end);
    }

    private byte[] generateQrCode(String redirectUrl) {
        try {
            QRCodeWriter qrCodeWriter = new QRCodeWriter();

            BitMatrix bitMatrix = qrCodeWriter.encode(redirectUrl, BarcodeFormat.QR_CODE, 250, 250);

            ByteArrayOutputStream pngOutputStream = new ByteArrayOutputStream();
            MatrixToImageConfig con = new MatrixToImageConfig(0xFF000000, 0xFFFFFFFF);

            MatrixToImageWriter.writeToStream(bitMatrix, "PNG", pngOutputStream, con);
            return pngOutputStream.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
