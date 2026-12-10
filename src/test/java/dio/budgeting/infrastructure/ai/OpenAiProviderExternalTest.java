package dio.budgeting.infrastructure.ai;

import dio.budgeting.application.port.AssistantResult;
import dio.budgeting.application.service.AssistantCommandService;
import dio.budgeting.domain.model.DateRange;
import dio.budgeting.domain.model.TransactionFilter;
import dio.budgeting.domain.model.TransactionType;
import dio.budgeting.domain.repository.TransactionRepository;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * TESTE EXTERNO: chama a API REAL da OpenAI (custa tokens). Só roda com OPENAI_API_KEY definida e
 * pela tarefa dedicada:  OPENAI_API_KEY=sk-... ./gradlew externalTest
 * Respostas de LLM variam; os asserts verificam efeitos (banco/áudio), não a redação.
 */
@Tag("external")
@EnabledIfEnvironmentVariable(named = "OPENAI_API_KEY", matches = ".+")
@SpringBootTest(properties = {
        "bytebank.ai.mode=openai",
        "spring.ai.model.chat=openai",
        "spring.ai.model.audio.speech=openai",
        "spring.ai.model.audio.transcription=openai",
        "bytebank.rate-limit.enabled=false"})
@ActiveProfiles("test")
class OpenAiProviderExternalTest {

    @Autowired
    private AssistantCommandService service;

    @Autowired
    private TransactionRepository repository;

    @Test
    void toolCallingRegistersAnExpenseInTheDatabase() {
        long before = repository.count(DateRange.unbounded());

        AssistantResult result = service.chat("Gastei 37 reais e 50 centavos com pizza hoje.", false);

        assertThat(result.reply()).isNotBlank();
        assertThat(repository.count(DateRange.unbounded())).isEqualTo(before + 1);
        var newest = repository.search(TransactionFilter.none(), 0, 1).items().get(0);
        assertThat(newest.type()).isEqualTo(TransactionType.DESPESA);
        assertThat(newest.amount()).isEqualByComparingTo("37.50");
    }

    @Test
    void textToSpeechReturnsMp3Audio() {
        AssistantResult result = service.chat("Qual é meu saldo atual?", true);

        assertThat(result.speech()).isNotNull();
        assertThat(result.speech().contentType()).isEqualTo("audio/mpeg");
        assertThat(result.speech().content().length).isGreaterThan(1000);
    }
}
