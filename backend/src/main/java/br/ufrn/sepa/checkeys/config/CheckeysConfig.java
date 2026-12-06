package br.ufrn.sepa.checkeys.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
public class CheckeysConfig implements WebMvcConfigurer {

    @Value("${checkeys.cors-origins}")
    private String[] corsOrigins;

    /** Relógio único do sistema (reserva ativa, atraso). Os testes podem trocar por um relógio fixo. */
    @Bean
    Clock clock(@Value("${checkeys.zone}") ZoneId zone) {
        return Clock.system(zone);
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOriginPatterns(corsOrigins)
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS");
    }
}
