package dio.budgeting;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * ByteBank AI - Assistente Financeiro Inteligente.
 * Autor: Cauã Porto Bello.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class ByteBankAiApplication {

    public static void main(String[] args) {
        SpringApplication.run(ByteBankAiApplication.class, args);
    }
}
