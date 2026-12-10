package dio.budgeting.infrastructure.ai;

import dio.budgeting.application.port.AiMode;
import dio.budgeting.application.port.AssistantAnswer;
import dio.budgeting.domain.model.Transaction;
import dio.budgeting.domain.model.TransactionType;
import dio.budgeting.infrastructure.ai.assistant.SimulatedFinancialAssistant;
import dio.budgeting.support.TestClock;
import dio.budgeting.support.TestContext;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** O assistente SIMULADO é regra local, não IA: estes testes validam exatamente isso. */
class SimulatedFinancialAssistantTest {

    private final TestContext ctx = new TestContext();
    private final SimulatedFinancialAssistant assistant = new SimulatedFinancialAssistant(
            ctx.register, ctx.balance, ctx.totals, ctx.summary, ctx.recent, ctx.periods, TestClock.FIXED);

    private Transaction onlyTransaction() {
        List<Transaction> all = ctx.recent.execute(10, null, null);
        assertThat(all).hasSize(1);
        return all.get(0);
    }

    @Test
    void everyReplyIsClearlyMarkedAsSimulated() {
        AssistantAnswer answer = assistant.ask("bom dia");

        assertThat(answer.text()).startsWith(SimulatedFinancialAssistant.PREFIX);
        assertThat(answer.mode()).isEqualTo(AiMode.SIMULATED);
        assertThat(assistant.mode()).isEqualTo(AiMode.SIMULATED);
    }

    @Test
    void registersExpenseFromNaturalLanguage() {
        AssistantAnswer answer = assistant.ask("Gastei 50 reais com alimentação.");

        Transaction t = onlyTransaction();
        assertThat(t.type()).isEqualTo(TransactionType.DESPESA);
        assertThat(t.amount()).isEqualByComparingTo("50.00");
        assertThat(t.category().name()).isEqualTo("Alimentação");
        assertThat(t.date()).isEqualTo(TestClock.TODAY);
        assertThat(answer.text()).contains("R$ 50,00").contains("despesa");
    }

    @Test
    void registersIncomeFromNaturalLanguage() {
        assistant.ask("Recebi 2500 reais de salário.");

        Transaction t = onlyTransaction();
        assertThat(t.type()).isEqualTo(TransactionType.RECEITA);
        assertThat(t.amount()).isEqualByComparingTo("2500.00");
        assertThat(t.category().name()).isEqualTo("Salário");
    }

    @Test
    void registersTheExampleSentenceFromTheChallenge() {
        assistant.ask("Registrei um gasto de 85 reais no supermercado hoje.");

        Transaction t = onlyTransaction();
        assertThat(t.type()).isEqualTo(TransactionType.DESPESA);
        assertThat(t.amount()).isEqualByComparingTo("85.00");
        assertThat(t.category().name()).isEqualTo("Supermercado");
        assertThat(t.date()).isEqualTo(TestClock.TODAY);
    }

    @Test
    void understandsBrazilianNumberFormatAndRelativeDates() {
        assistant.ask("Gastei 1.500,50 reais com aluguel ontem");

        Transaction t = onlyTransaction();
        assertThat(t.amount()).isEqualByComparingTo("1500.50");
        assertThat(t.date()).isEqualTo(TestClock.TODAY.minusDays(1));
        assertThat(t.category().name()).isEqualTo("Aluguel");
    }

    @Test
    void understandsExplicitDates() {
        assistant.ask("Paguei 120 de luz em 05/12");

        Transaction t = onlyTransaction();
        assertThat(t.amount()).isEqualByComparingTo("120.00");
        assertThat(t.date()).isEqualTo(LocalDate.of(2026, 12, 5));
        assertThat(t.category().name()).isEqualTo("Luz");
    }

    @Test
    void answersQuestionsUsingDatabaseValuesOnly() {
        ctx.withSampleData();

        assertThat(assistant.ask("Quanto gastei este mês?").text()).contains("R$ 135,00").contains("neste mês");
        assertThat(assistant.ask("Quanto gastei com transporte?").text()).contains("R$ 30,00").contains("Transporte");
        assertThat(assistant.ask("Quanto recebi?").text()).contains("Você recebeu R$ 2.600,00");
        assertThat(assistant.ask("Quanto recebi de salário?").text()).contains("R$ 2.500,00").contains("Salário");
        assertThat(assistant.ask("Qual é meu saldo atual?").text()).contains("R$ 2.435,00");
        assertThat(assistant.ask("Resumo deste mês").text()).contains("saldo R$ 2.365,00");

        String recent = assistant.ask("Mostre minhas últimas movimentações.").text();
        assertThat(recent).contains("09/12/2026").contains("Alimentação").contains("R$ 85,00");
    }

    @Test
    void doesNotConfusePartOfAWordWithAPeriod() {
        ctx.withSampleData();
        ctx.add(TransactionType.DESPESA, "200.00", "Plano de saúde", "2026-12-02");

        // "plano" contém "ano", mas não deve ser lido como "este ano"
        String reply = assistant.ask("Quanto gastei com plano de saúde?").text();
        assertThat(reply).contains("R$ 200,00").contains("Plano de saúde").contains("em todo o histórico");
    }

    @Test
    void keepsMultiWordCategoriesIntactWhenRegistering() {
        assistant.ask("Paguei 200 reais de plano de saúde");

        assertThat(onlyTransaction().category().name()).isEqualTo("Plano de saúde");
    }

    @Test
    void periodWordsAreNotPartOfTheCategory() {
        ctx.withSampleData();

        assertThat(assistant.ask("Quanto gastei com transporte no mês passado?").text())
                .contains("R$ 30,00").contains("Transporte").contains("no mês passado");
    }

    @Test
    void validationErrorsBecomeFriendlyMessagesAndNothingIsSaved() {
        AssistantAnswer answer = assistant.ask("Gastei 0 reais com nada");

        assertThat(answer.text()).contains("Não consegui concluir");
        assertThat(ctx.repository.size()).isZero();
    }

    @Test
    void unknownCommandsGetHelpAndDoNotChangeData() {
        AssistantAnswer answer = assistant.ask("Qual a capital da França?");

        assertThat(answer.text()).contains("Não entendi");
        assertThat(ctx.repository.size()).isZero();
    }

    @Test
    void queriesOnEmptyDatabaseDoNotInventData() {
        assertThat(assistant.ask("Qual é meu saldo atual?").text()).contains("R$ 0,00");
        assertThat(assistant.ask("Mostre minhas últimas movimentações").text()).contains("ainda não tem movimentações");
    }
}
