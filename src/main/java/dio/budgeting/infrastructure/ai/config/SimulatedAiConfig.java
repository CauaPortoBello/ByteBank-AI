package dio.budgeting.infrastructure.ai.config;

import dio.budgeting.application.port.FinancialAssistant;
import dio.budgeting.application.port.SpeechToText;
import dio.budgeting.application.port.TextToSpeech;
import dio.budgeting.application.service.PeriodResolver;
import dio.budgeting.application.usecase.GetBalanceUseCase;
import dio.budgeting.application.usecase.GetFinancialSummaryUseCase;
import dio.budgeting.application.usecase.GetRecentTransactionsUseCase;
import dio.budgeting.application.usecase.GetTotalsUseCase;
import dio.budgeting.application.usecase.RegisterTransactionUseCase;
import dio.budgeting.infrastructure.ai.assistant.SimulatedFinancialAssistant;
import dio.budgeting.infrastructure.ai.speech.SimulatedTextToSpeech;
import dio.budgeting.infrastructure.ai.transcription.SimulatedSpeechToText;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/** Serviços SIMULADOS (bytebank.ai.mode=simulated; perfis dev e test). Nenhuma IA real é executada. */
@Configuration
@ConditionalOnProperty(prefix = "bytebank.ai", name = "mode", havingValue = "simulated")
public class SimulatedAiConfig {

    @Bean
    FinancialAssistant financialAssistant(RegisterTransactionUseCase register,
                                          GetBalanceUseCase balance,
                                          GetTotalsUseCase totals,
                                          GetFinancialSummaryUseCase summary,
                                          GetRecentTransactionsUseCase recent,
                                          PeriodResolver periods,
                                          Clock clock) {
        return new SimulatedFinancialAssistant(register, balance, totals, summary, recent, periods, clock);
    }

    @Bean
    SpeechToText speechToText() {
        return new SimulatedSpeechToText();
    }

    @Bean
    TextToSpeech textToSpeech() {
        return new SimulatedTextToSpeech();
    }
}
