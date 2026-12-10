package dio.budgeting.application.port;

/** Porta do assistente: recebe linguagem natural e responde usando SOMENTE ferramentas autorizadas. */
public interface FinancialAssistant {

    AssistantAnswer ask(String message);

    AiMode mode();
}
