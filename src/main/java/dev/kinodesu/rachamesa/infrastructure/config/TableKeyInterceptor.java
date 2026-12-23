package dev.kinodesu.rachamesa.infrastructure.config;

import dev.kinodesu.rachamesa.application.usecases.TableAccessUseCase;
import dev.kinodesu.rachamesa.application.usecases.TableUseCase;
import dev.kinodesu.rachamesa.domain.exception.UnauthorizedException;
import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

import java.util.Map;
import java.util.UUID;

/**
 * Toda rota da API exige a chave da mesa (cabeçalho {@value #HEADER}), e o recurso pedido
 * precisa ser daquela mesa. Exceções: criar a mesa e pedir a chave pelo código.
 */
@Component
@RequiredArgsConstructor
public class TableKeyInterceptor implements HandlerInterceptor {

    public static final String HEADER = "X-Table-Key";
    public static final String TABLE_ID_ATTRIBUTE = "rachamesa.authenticatedTableId";

    private static final String API_PACKAGE = "dev.kinodesu.rachamesa.api";
    private static final String ISSUE_KEY = "createTableKey";
    // Serve para criar (aberto) e para atualizar (exige chave, conferida no delegate).
    private static final String CREATE_OR_UPDATE_TABLE = "createOrUpdateTable";

    private final TableAccessUseCase tableAccessUseCase;
    private final TableUseCase tableUseCase;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // As respostas são assíncronas: o segundo despacho não deve validar de novo
        // (um pedido recém-excluído já não seria encontrado).
        if (request.getDispatcherType() != DispatcherType.REQUEST
                || "OPTIONS".equalsIgnoreCase(request.getMethod())
                || !(handler instanceof HandlerMethod method)
                || !method.getBeanType().getPackageName().equals(API_PACKAGE)) {
            return true;
        }

        String operation = method.getMethod().getName();

        if (ISSUE_KEY.equals(operation)) {
            return true;
        }

        String key = request.getHeader(HEADER);

        if (CREATE_OR_UPDATE_TABLE.equals(operation)) {
            if (key != null) {
                try {
                    UUID tableId = tableAccessUseCase.authenticate(key);
                    request.setAttribute(TABLE_ID_ATTRIBUTE, tableId);
                    tableAccessUseCase.registerActivity(tableId);
                } catch (UnauthorizedException ignored) {
                    // Criar uma mesa não depende de chave; a atualização é barrada no delegate.
                }
            }
            return true;
        }

        UUID tableId = tableAccessUseCase.authenticate(key);
        requireResourcesOfTable(request, tableId);
        request.setAttribute(TABLE_ID_ATTRIBUTE, tableId);

        if (!"GET".equalsIgnoreCase(request.getMethod())) {
            tableAccessUseCase.registerActivity(tableId);
        }

        return true;
    }

    private void requireResourcesOfTable(HttpServletRequest request, UUID tableId) {
        Map<?, ?> variables = (Map<?, ?>) request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);

        if (variables == null) {
            return;
        }

        // Responde 404 para não confirmar que o recurso de outra mesa existe.
        if (variables.get("tableId") instanceof String value && !tableId.equals(toUuid(value))) {
            throw new EntityNotFoundException("Mesa não encontrada");
        }

        if (variables.get("clientId") instanceof String value
                && !tableAccessUseCase.clientBelongsTo(toUuid(value), tableId)) {
            throw new EntityNotFoundException("Cliente não encontrado");
        }

        if (variables.get("orderId") instanceof String value
                && !tableAccessUseCase.orderBelongsTo(toUuid(value), tableId)) {
            throw new EntityNotFoundException("Pedido não encontrado");
        }

        if (variables.get("tableCode") instanceof String value
                && !tableUseCase.getTableByCode(value).getTableId().equals(tableId)) {
            throw new EntityNotFoundException("Mesa não encontrada");
        }
    }

    private static UUID toUuid(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            throw new EntityNotFoundException("Recurso não encontrado");
        }
    }
}
