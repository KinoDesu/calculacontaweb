package dev.kinodesu.rachamesa.infrastructure.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    private final RateLimitInterceptor rateLimitInterceptor;
    private final TableKeyInterceptor tableKeyInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // O limite roda antes da autenticação: flood sem chave também é barrado.
        registry.addInterceptor(rateLimitInterceptor).order(Ordered.HIGHEST_PRECEDENCE);
        registry.addInterceptor(tableKeyInterceptor);
    }
}
