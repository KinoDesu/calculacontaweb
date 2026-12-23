package dev.kinodesu.rachamesa.application.ports.input;

import dev.kinodesu.rachamesa.application.ports.output.TableAccessOutputPort;
import dev.kinodesu.rachamesa.application.usecases.TableAccessUseCase;
import dev.kinodesu.rachamesa.domain.exception.UnauthorizedException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class TableAccessInputPort implements TableAccessUseCase {

    private static final String INVALID_KEY = "Sua sessão não é válida. Entre na mesa novamente.";
    private static final int KEY_BYTES = 32;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final TableAccessOutputPort tableAccessOutputPort;

    @Override
    public String issueKey(UUID tableId) {
        byte[] bytes = new byte[KEY_BYTES];
        RANDOM.nextBytes(bytes);
        String key = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        tableAccessOutputPort.saveKey(hash(key), tableId);

        return key;
    }

    @Override
    public UUID authenticate(String key) {
        if (key == null || key.isBlank() || key.length() > 100) {
            throw new UnauthorizedException(INVALID_KEY);
        }

        return tableAccessOutputPort.findTableIdByKeyHash(hash(key))
                .orElseThrow(() -> new UnauthorizedException(INVALID_KEY));
    }

    @Override
    public boolean clientBelongsTo(UUID clientId, UUID tableId) {
        return tableAccessOutputPort.findTableIdByClientId(clientId).filter(tableId::equals).isPresent();
    }

    @Override
    public boolean orderBelongsTo(UUID orderId, UUID tableId) {
        return tableAccessOutputPort.findTableIdByOrderId(orderId).filter(tableId::equals).isPresent();
    }

    @Override
    public void registerActivity(UUID tableId) {
        tableAccessOutputPort.registerActivity(tableId);
    }

    static String hash(String key) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(key.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
