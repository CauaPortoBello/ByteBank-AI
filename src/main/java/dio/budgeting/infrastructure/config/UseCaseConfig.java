package dio.budgeting.infrastructure.config;

import dio.budgeting.application.port.FinancialAssistant;
import dio.budgeting.application.port.SpeechToText;
import dio.budgeting.application.port.TextToSpeech;
import dio.budgeting.application.service.AssistantCommandService;
import dio.budgeting.application.service.AudioValidator;
import dio.budgeting.application.service.PeriodResolver;
import dio.budgeting.application.usecase.GetBalanceUseCase;
import dio.budgeting.application.usecase.GetFinancialSummaryUseCase;
import dio.budgeting.application.usecase.GetRecentTransactionsUseCase;
import dio.budgeting.application.usecase.GetTotalsUseCase;
import dio.budgeting.application.usecase.GetTransactionHistoryUseCase;
import dio.budgeting.application.usecase.GetTransactionUseCase;
import dio.budgeting.application.usecase.ListTransactionsUseCase;
import dio.budgeting.application.usecase.RegisterTransactionUseCase;
import dio.budgeting.domain.repository.TransactionRepository;
import dio.budgeting.domain.service.TransactionFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/**
 * Liga o núcleo (domínio + aplicação), que não conhece o Spring, ao contêiner de injeção.
 * Os MESMOS beans de casos de uso servem os controllers REST e as ferramentas de IA.
 */
@Configuration
public class UseCaseConfig {

    @Bean
    Clock clock(ByteBankProperties props) {
        return Clock.system(ZoneId.of(props.timezone()));
    }

    @Bean
    TransactionFactory transactionFactory() {
        return new TransactionFactory();
    }

    @Bean
    PeriodResolver periodResolver(Clock clock) {
        return new PeriodResolver(clock);
    }

    @Bean
    RegisterTransactionUseCase registerTransactionUseCase(TransactionRepository repository,
                                                          TransactionFactory factory, Clock clock) {
        return new RegisterTransactionUseCase(repository, factory, clock);
    }

    @Bean
    GetTransactionUseCase getTransactionUseCase(TransactionRepository repository) {
        return new GetTransactionUseCase(repository);
    }

    @Bean
    ListTransactionsUseCase listTransactionsUseCase(TransactionRepository repository) {
        return new ListTransactionsUseCase(repository);
    }

    @Bean
    GetRecentTransactionsUseCase getRecentTransactionsUseCase(TransactionRepository repository) {
        return new GetRecentTransactionsUseCase(repository);
    }

    @Bean
    GetBalanceUseCase getBalanceUseCase(TransactionRepository repository) {
        return new GetBalanceUseCase(repository);
    }

    @Bean
    GetTotalsUseCase getTotalsUseCase(TransactionRepository repository) {
        return new GetTotalsUseCase(repository);
    }

    @Bean
    GetFinancialSummaryUseCase getFinancialSummaryUseCase(TransactionRepository repository) {
        return new GetFinancialSummaryUseCase(repository);
    }

    @Bean
    GetTransactionHistoryUseCase getTransactionHistoryUseCase(TransactionRepository repository) {
        return new GetTransactionHistoryUseCase(repository);
    }

    @Bean
    AudioValidator audioValidator(ByteBankProperties props) {
        return new AudioValidator(props.audio().maxSize().toBytes(), AudioValidator.DEFAULT_EXTENSIONS);
    }

    @Bean
    AssistantCommandService assistantCommandService(FinancialAssistant assistant,
                                                    SpeechToText speechToText,
                                                    TextToSpeech textToSpeech,
                                                    AudioValidator audioValidator,
                                                    ByteBankProperties props) {
        return new AssistantCommandService(assistant, speechToText, textToSpeech, audioValidator,
                props.assistant().maxMessageLength());
    }
}
