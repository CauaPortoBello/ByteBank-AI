package dio.budgeting.infrastructure.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI byteBankOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("ByteBank AI - Assistente Financeiro Inteligente")
                        .version("1.0.0")
                        .description("API REST de controle financeiro com assistente em linguagem natural "
                                + "(texto e voz) usando Spring AI. Projeto educacional de Cauã Porto Bello, "
                                + "evolução do desafio final de Spring AI da DIO."))
                .components(new Components().addSecuritySchemes("apiKey", new SecurityScheme()
                        .type(SecurityScheme.Type.APIKEY)
                        .in(SecurityScheme.In.HEADER)
                        .name("X-API-Key")
                        .description("Obrigatório somente quando BYTEBANK_API_KEY está definida.")))
                .addSecurityItem(new SecurityRequirement().addList("apiKey"));
    }
}
