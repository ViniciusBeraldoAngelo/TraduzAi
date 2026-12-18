package br.com.traduzai.config;

import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;

@Configuration
@OpenAPIDefinition(info = @Info(
        title = "TraduzAi API",
        version = "0.1.0",
        description = "Prática de inglês traduzindo notícias reais, com correção por IA"))
public class OpenApiConfig {
}
