package dev.kinodesu.rachamesa.infrastructure.config;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;

/**
 * Limita a vazão por chave de aparelho ({@code X-Table-Key}); sem chave, por IP.
 * A busca de chave por código de mesa ({@code createTableKey}) tem um limite
 * próprio e mais rígido por IP, para dificultar força bruta de códigos.
 *
 * <p>Ao estourar, responde 429 com {@code Retry-After} no formato padrão de erros.</p>
 */
@Component
@RequiredArgsConstructor
public class RateLimitInterceptor implements HandlerInterceptor {

    private static final String API_PACKAGE = "dev.kinodesu.rachamesa.api";
    private static final String ISSUE_KEY = "createTableKey";

    private static final String TOO_MANY_REQUESTS_BODY = """
            {"errors":[{"code":"RATE_LIMITED","message":"Muitas requisições.","level":"WARNING","description":"Muitas tentativas seguidas. Aguarde alguns instantes e tente novamente."}]}
            """;

    private final RateLimiter rateLimiter;

    @Value("${app.ratelimit.requests-per-second:2}")
    private double requestsPerSecond;

    @Value("${app.ratelimit.burst:10}")
    private int burst;

    @Value("${app.ratelimit.key-search-per-minute:10}")
    private double keySearchPerMinute;

    @Value("${app.ratelimit.key-search-burst:10}")
    private int keySearchBurst;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (request.getDispatcherType() != DispatcherType.REQUEST
                || "OPTIONS".equalsIgnoreCase(request.getMethod())
                || !(handler instanceof HandlerMethod method)
                || !method.getBeanType().getPackageName().equals(API_PACKAGE)) {
            return true;
        }

        String operation = method.getMethod().getName();
        String id;
        double rate;
        int capacity;

        if (ISSUE_KEY.equals(operation)) {
            // Força bruta mira o código da mesa: conta por IP, não por chave.
            id = "key-search:" + clientIp(request);
            rate = keySearchPerMinute / 60.0;
            capacity = keySearchBurst;
        } else {
            String key = request.getHeader(TableKeyInterceptor.HEADER);
            id = "requests:" + (key != null ? key : clientIp(request));
            rate = requestsPerSecond;
            capacity = burst;
        }

        if (rateLimiter.tryAcquire(id, rate, capacity)) {
            return true;
        }

        long retryAfter = rateLimiter.retryAfterSeconds(id, rate, capacity);
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(retryAfter));
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());

        try {
            response.getWriter().write(TOO_MANY_REQUESTS_BODY);
        } catch (java.io.IOException ignored) {
            // Sem corpo a resposta ainda vale: o app trata 429 pelo status.
        }

        return false;
    }

    private static String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
