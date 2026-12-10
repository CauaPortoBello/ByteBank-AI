package dio.budgeting.infrastructure.ai.assistant;

import dio.budgeting.application.exception.AiProviderException;
import dio.budgeting.application.port.AiMode;
import dio.budgeting.application.port.AssistantAnswer;
import dio.budgeting.application.port.FinancialAssistant;
import dio.budgeting.application.usecase.RegisterTransactionUseCase;
import dio.budgeting.infrastructure.ai.tools.FinancialCommandTools;
import dio.budgeting.infrastructure.ai.tools.FinancialQueryTools;
import org.springframework.ai.chat.client.ChatClient;

import java.time.Clock;
import java.time.LocalDate;

/**
 * Assistente real: Spring AI {@link ChatClient} + Tool Calling.
 * <p>
 * Fluxo: mensagem -> modelo -> (o modelo pede uma ferramenta) -> Spring AI executa o método @Tool
 * -> caso de uso -> banco -> resultado volta ao modelo -> resposta final em linguagem natural.
 * O modelo NUNCA acessa o banco: só enxerga as ferramentas registradas nesta chamada.
 */
public class SpringAiFinancialAssistant implements FinancialAssistant {

    private final ChatClient chatClient;
    private final FinancialQueryTools queryTools;
    private final RegisterTransactionUseCase register;
    private final int maxWritesPerRequest;
    private final Clock clock;

    public SpringAiFinancialAssistant(ChatClient chatClient,
                                      FinancialQueryTools queryTools,
                                      RegisterTransactionUseCase register,
                                      int maxWritesPerRequest,
                                      Clock clock) {
        this.chatClient = chatClient;
        this.queryTools = queryTools;
        this.register = register;
        this.maxWritesPerRequest = maxWritesPerRequest;
        this.clock = clock;
    }

    @Override
    public AiMode mode() {
        return AiMode.OPENAI;
    }

    @Override
    public AssistantAnswer ask(String message) {
        String today = LocalDate.now(clock).toString();
        String timezone = clock.getZone().getId();
        // Ferramentas de escrita são criadas por requisição (limite de gravações por mensagem).
        FinancialCommandTools commandTools = new FinancialCommandTools(register, maxWritesPerRequest);

        String content;
        try {
            content = chatClient.prompt()
                    .system(s -> s.text(SystemPrompts.FINANCIAL_ASSISTANT)
                            .param("today", today)
                            .param("timezone", timezone))
                    .user(u -> u.text("{pergunta}").param("pergunta", message))
                    .tools(queryTools, commandTools)
                    .call()
                    .content();
        } catch (RuntimeException e) {
            throw new AiProviderException(
                    "Falha ao consultar o provedor de IA. Verifique a configuração (OPENAI_API_KEY) e tente novamente.", e);
        }
        if (content == null || content.isBlank()) {
            throw new AiProviderException("O provedor de IA retornou uma resposta vazia.", null);
        }
        return new AssistantAnswer(content.strip(), AiMode.OPENAI);
    }
}
