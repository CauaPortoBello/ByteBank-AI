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
import dio.budgeting.infrastructure.ai.assistant.SpringAiFinancialAssistant;
import dio.budgeting.infrastructure.ai.speech.OpenAiTextToSpeech;
import dio.budgeting.infrastructure.ai.tools.FinancialQueryTools;
import dio.budgeting.infrastructure.ai.transcription.OpenAiSpeechToText;
import dio.budgeting.infrastructure.config.ByteBankProperties;
import org.springframework.ai.audio.transcription.TranscriptionModel;
import org.springframework.ai.audio.tts.TextToSpeechModel;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/** Beans de IA REAL (bytebank.ai.mode=openai, padrão). Exige OPENAI_API_KEY. */
@Configuration
@ConditionalOnProperty(prefix = "bytebank.ai", name = "mode", havingValue = "openai", matchIfMissing = true)
public class OpenAiAssistantConfig {

    @Bean
    ChatClient financialChatClient(ChatClient.Builder builder) {
        return builder.build();
    }

    @Bean
    FinancialQueryTools financialQueryTools(GetBalanceUseCase balance,
                                            GetTotalsUseCase totals,
                                            GetFinancialSummaryUseCase summary,
                                            GetRecentTransactionsUseCase recent,
                                            PeriodResolver periods) {
        return new FinancialQueryTools(balance, totals, summary, recent, periods);
    }

    @Bean
    FinancialAssistant financialAssistant(ChatClient financialChatClient,
                                          FinancialQueryTools queryTools,
                                          RegisterTransactionUseCase register,
                                          ByteBankProperties props,
                                          Clock clock) {
        return new SpringAiFinancialAssistant(financialChatClient, queryTools, register,
                props.assistant().maxWritesPerRequest(), clock);
    }

    @Bean
    SpeechToText speechToText(TranscriptionModel transcriptionModel) {
        return new OpenAiSpeechToText(transcriptionModel);
    }

    @Bean
    TextToSpeech textToSpeech(TextToSpeechModel textToSpeechModel) {
        return new OpenAiTextToSpeech(textToSpeechModel);
    }
}
