package dio.budgeting.infrastructure.ai.assistant;

import dio.budgeting.application.port.AiMode;
import dio.budgeting.application.port.AssistantAnswer;
import dio.budgeting.application.port.FinancialAssistant;
import dio.budgeting.application.service.PeriodPreset;
import dio.budgeting.application.service.PeriodResolver;
import dio.budgeting.application.usecase.GetBalanceUseCase;
import dio.budgeting.application.usecase.GetFinancialSummaryUseCase;
import dio.budgeting.application.usecase.GetRecentTransactionsUseCase;
import dio.budgeting.application.usecase.GetTotalsUseCase;
import dio.budgeting.application.usecase.RegisterTransactionUseCase;
import dio.budgeting.domain.exception.DomainValidationException;
import dio.budgeting.domain.model.Balance;
import dio.budgeting.domain.model.DateRange;
import dio.budgeting.domain.model.FinancialSummary;
import dio.budgeting.domain.model.Totals;
import dio.budgeting.domain.model.Transaction;
import dio.budgeting.domain.model.TransactionType;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * ASSISTENTE SIMULADO (perfil dev/test). NÃO usa IA: interpreta alguns comandos em português com
 * regras simples e chama os mesmos casos de uso das ferramentas reais. Toda resposta é prefixada
 * com {@value #PREFIX}, para que ninguém confunda com a resposta de um modelo de linguagem.
 */
public class SimulatedFinancialAssistant implements FinancialAssistant {

    public static final String PREFIX = "[MODO SIMULADO — sem IA real] ";

    private static final Pattern DATE_PATTERN = Pattern.compile("\\b(\\d{1,2})/(\\d{1,2})(?:/(\\d{2,4}))?\\b");
    private static final Pattern AMOUNT_PATTERN = Pattern.compile(
            "(?:r\\$\\s*)?(\\d{1,3}(?:\\.\\d{3})+(?:,\\d{1,2})?|\\d+(?:[.,]\\d{1,2})?)");
    private static final Pattern PERIOD_PHRASES = Pattern.compile(
            "[uú]ltimos 7 dias|m[eê]s passado|[uú]ltimo m[eê]s|m[eê]s anterior");
    private static final Pattern THOUSANDS = Pattern.compile("\\d{1,3}(\\.\\d{3})+");

    private static final List<String> EXPENSE_WORDS = List.of("gastei", "gasto", "paguei", "comprei", "despesa", "debitei");
    private static final List<String> INCOME_WORDS = List.of("recebi", "ganhei", "receita", "salario", "recebimento", "entrou");

    private static final Set<String> STOP_WORDS = Set.of(
            "registrei", "registrar", "recebi", "ganhei", "gastei", "paguei", "comprei", "gasto", "gastos",
            "despesa", "despesas", "receita", "receitas", "um", "uma", "o", "a", "os", "as", "de", "do", "da", "dos",
            "das", "com", "no", "na", "nos", "nas", "em", "para", "pra", "eu", "hoje", "ontem", "anteontem", "r$",
            "reais", "real", "quanto", "qual", "foi", "foram", "meu", "minha", "meus", "minhas", "total", "valor",
            "este", "esse", "esta", "essa", "neste", "nesse", "mes", "mês", "passado", "ultimo", "último", "semana",
            "ano", "atual", "que", "e", "ja", "já", "tenho", "num", "numa", "por", "ao", "geral", "todo", "toda");

    private final RegisterTransactionUseCase register;
    private final GetBalanceUseCase balance;
    private final GetTotalsUseCase totals;
    private final GetFinancialSummaryUseCase summary;
    private final GetRecentTransactionsUseCase recent;
    private final PeriodResolver periods;
    private final Clock clock;

    public SimulatedFinancialAssistant(RegisterTransactionUseCase register,
                                       GetBalanceUseCase balance,
                                       GetTotalsUseCase totals,
                                       GetFinancialSummaryUseCase summary,
                                       GetRecentTransactionsUseCase recent,
                                       PeriodResolver periods,
                                       Clock clock) {
        this.register = register;
        this.balance = balance;
        this.totals = totals;
        this.summary = summary;
        this.recent = recent;
        this.periods = periods;
        this.clock = clock;
    }

    @Override
    public AiMode mode() {
        return AiMode.SIMULATED;
    }

    @Override
    public AssistantAnswer ask(String message) {
        String reply;
        try {
            reply = interpret(message);
        } catch (DomainValidationException e) {
            reply = "Não consegui concluir a operação: " + e.getMessage();
        }
        return new AssistantAnswer(PREFIX + reply, AiMode.SIMULATED);
    }

    // ------------------------------------------------------------------ interpretação

    private String interpret(String message) {
        String lower = message.toLowerCase(Locale.ROOT).strip();
        String plain = stripAccents(lower);

        boolean isQuestion = plain.contains("quanto") || plain.endsWith("?");
        boolean expenseVerb = containsAny(plain, EXPENSE_WORDS);
        boolean incomeVerb = containsAny(plain, INCOME_WORDS);
        boolean hasAmount = extractAmount(removeDates(lower)).isPresent();

        if (hasAmount && (expenseVerb || incomeVerb) && !isQuestion) {
            TransactionType type = expenseVerb ? TransactionType.DESPESA : TransactionType.RECEITA;
            return handleRegister(message, lower, type);
        }
        if (plain.contains("quanto") && (plain.contains("gast") || plain.contains("pag") || plain.contains("compr")
                || plain.contains("despes"))) {
            return handleTotals(lower, plain, TransactionType.DESPESA);
        }
        if (plain.contains("quanto") && (plain.contains("receb") || plain.contains("ganh") || plain.contains("receit")
                || plain.contains("entr"))) {
            return handleTotals(lower, plain, TransactionType.RECEITA);
        }
        if (plain.contains("saldo")) {
            return handleBalance(plain);
        }
        if (plain.contains("resumo")) {
            return handleSummary(plain);
        }
        if (containsAny(plain, List.of("ultimas", "ultimos", "recentes", "extrato", "historico", "movimentac",
                "transac", "mostre", "liste"))) {
            return handleRecent(lower);
        }
        return "Não entendi o comando. Exemplos: \"Gastei 50 reais com alimentação\", "
                + "\"Recebi 2500 reais de salário\", \"Quanto gastei este mês?\", \"Qual é meu saldo atual?\", "
                + "\"Mostre minhas últimas movimentações\".";
    }

    private String handleRegister(String original, String lower, TransactionType type) {
        LocalDate today = LocalDate.now(clock);
        LocalDate date = detectDate(lower, today);
        String text = removeDates(lower);
        Matcher amountMatcher = firstAmount(text);
        BigDecimal amount = toDecimal(amountMatcher.group(1));

        String category = categoryTokens(text.substring(amountMatcher.end()));
        if (category.isEmpty()) {
            category = categoryTokens(text.substring(0, amountMatcher.start()));
        }
        if (category.isEmpty()) {
            category = "Outros";
        }
        String description = original.strip().replaceAll("[.!?]+$", "");
        if (description.length() > 200) {
            description = description.substring(0, 200);
        }

        Transaction saved = register.execute(
                new RegisterTransactionUseCase.Command(description, amount, type, category, date));
        String label = type == TransactionType.RECEITA ? "receita" : "despesa";
        return "Registrei a " + label + " de " + BrlFormat.money(saved.amount()) + " na categoria "
                + saved.category().name() + " em " + BrlFormat.date(saved.date()) + ". (id " + saved.id() + ")";
    }

    private String handleTotals(String lower, String plain, TransactionType type) {
        PeriodPreset preset = detectPeriod(plain);
        DateRange range = periods.forPreset(preset == null ? PeriodPreset.ALL_TIME : preset);
        String category = categoryTokens(PERIOD_PHRASES.matcher(lower).replaceAll(" "));
        Totals result = totals.execute(type, category.isEmpty() ? null : category, range);

        String verb = type == TransactionType.DESPESA ? "gastou" : "recebeu";
        StringBuilder sb = new StringBuilder("Você ").append(verb).append(' ')
                .append(BrlFormat.money(result.total()));
        if (result.category() != null) {
            sb.append(" em ").append(result.category().name());
        }
        sb.append(' ').append(periodLabel(preset)).append('.');
        if (result.category() == null && !result.byCategory().isEmpty()) {
            sb.append(" Por categoria: ").append(formatMap(result.byCategory())).append('.');
        }
        return sb.toString();
    }

    private String handleBalance(String plain) {
        PeriodPreset preset = detectPeriod(plain);
        DateRange range = periods.forPreset(preset == null ? PeriodPreset.ALL_TIME : preset);
        Balance result = balance.execute(range);
        return "Seu saldo " + periodLabel(preset) + " é " + BrlFormat.money(result.balance())
                + " (receitas " + BrlFormat.money(result.totalIncome())
                + " − despesas " + BrlFormat.money(result.totalExpense()) + ").";
    }

    private String handleSummary(String plain) {
        PeriodPreset preset = detectPeriod(plain);
        DateRange range = periods.forPreset(preset == null ? PeriodPreset.THIS_MONTH : preset);
        FinancialSummary result = summary.execute(range);
        String label = periodLabel(preset == null ? PeriodPreset.THIS_MONTH : preset);
        return "Resumo " + label + ": receitas " + BrlFormat.money(result.totalIncome())
                + ", despesas " + BrlFormat.money(result.totalExpense())
                + ", saldo " + BrlFormat.money(result.balance())
                + ", " + result.transactionCount() + " transação(ões)."
                + (result.expensesByCategory().isEmpty() ? ""
                : " Despesas por categoria: " + formatMap(result.expensesByCategory()) + ".");
    }

    private String handleRecent(String lower) {
        Integer limit = extractAmount(removeDates(lower)).map(BigDecimal::intValue).orElse(5);
        List<Transaction> list = recent.execute(limit, null, null);
        if (list.isEmpty()) {
            return "Você ainda não tem movimentações registradas.";
        }
        StringBuilder sb = new StringBuilder("Suas últimas ").append(list.size()).append(" movimentações:");
        for (Transaction t : list) {
            sb.append("\n- ").append(BrlFormat.date(t.date())).append(" · ")
                    .append(t.type() == TransactionType.RECEITA ? "Receita" : "Despesa").append(" · ")
                    .append(BrlFormat.money(t.amount())).append(" · ").append(t.category().name());
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------ utilidades de texto

    private static LocalDate detectDate(String lower, LocalDate today) {
        Matcher m = DATE_PATTERN.matcher(lower);
        if (m.find()) {
            int day = Integer.parseInt(m.group(1));
            int month = Integer.parseInt(m.group(2));
            int year = today.getYear();
            if (m.group(3) != null) {
                year = Integer.parseInt(m.group(3));
                if (year < 100) {
                    year += 2000;
                }
            }
            try {
                return LocalDate.of(year, month, day);
            } catch (java.time.DateTimeException e) {
                throw new DomainValidationException("Data inválida: " + m.group());
            }
        }
        String plain = stripAccents(lower);
        if (plain.contains("anteontem")) {
            return today.minusDays(2);
        }
        if (plain.contains("ontem")) {
            return today.minusDays(1);
        }
        return today;
    }

    static PeriodPreset detectPeriod(String plain) {
        if (plain.contains("ultimos 7 dias")) {
            return PeriodPreset.LAST_7_DAYS;
        }
        if (hasWord(plain, "mes passado") || hasWord(plain, "ultimo mes") || hasWord(plain, "mes anterior")) {
            return PeriodPreset.LAST_MONTH;
        }
        if (hasWord(plain, "hoje")) {
            return PeriodPreset.TODAY;
        }
        if (hasWord(plain, "ontem")) {
            return PeriodPreset.YESTERDAY;
        }
        if (hasWord(plain, "semana")) {
            return PeriodPreset.THIS_WEEK;
        }
        if (hasWord(plain, "mes")) {
            return PeriodPreset.THIS_MONTH;
        }
        if (hasWord(plain, "ano")) {
            return PeriodPreset.THIS_YEAR;
        }
        return null;
    }

    /** Busca por palavra inteira (evita que "plano" seja confundido com "ano"). */
    private static boolean hasWord(String text, String phrase) {
        return Pattern.compile("\\b" + Pattern.quote(phrase) + "\\b").matcher(text).find();
    }

    private static String periodLabel(PeriodPreset preset) {
        if (preset == null) {
            return "em todo o histórico";
        }
        return switch (preset) {
            case TODAY -> "hoje";
            case YESTERDAY -> "ontem";
            case THIS_WEEK -> "nesta semana";
            case LAST_7_DAYS -> "nos últimos 7 dias";
            case THIS_MONTH -> "neste mês";
            case LAST_MONTH -> "no mês passado";
            case THIS_YEAR -> "neste ano";
            case ALL_TIME -> "em todo o histórico";
        };
    }

    private static String removeDates(String text) {
        return DATE_PATTERN.matcher(text).replaceAll(" ");
    }

    private static Matcher firstAmount(String text) {
        Matcher m = AMOUNT_PATTERN.matcher(text);
        if (!m.find()) {
            throw new DomainValidationException("Não encontrei o valor na mensagem.");
        }
        return m;
    }

    private static java.util.Optional<BigDecimal> extractAmount(String text) {
        Matcher m = AMOUNT_PATTERN.matcher(text);
        return m.find() ? java.util.Optional.of(toDecimal(m.group(1))) : java.util.Optional.empty();
    }

    static BigDecimal toDecimal(String raw) {
        String value = raw.strip();
        if (value.contains(",")) {
            value = value.replace(".", "").replace(',', '.');
        } else if (THOUSANDS.matcher(value).matches()) {
            value = value.replace(".", "");
        }
        return new BigDecimal(value);
    }

    /**
     * Extrai a categoria descartando verbos/preposições/datas apenas nas PONTAS do trecho
     * (assim "plano de saúde" continua inteiro). No máximo 4 palavras.
     */
    private static String categoryTokens(String text) {
        List<String> tokens = new ArrayList<>();
        for (String token : text.split("[\\s,;:!?]+")) {
            String clean = token.replaceAll("^[^\\p{L}\\d]+|[^\\p{L}\\d]+$", "");
            if (!clean.isEmpty()) {
                tokens.add(clean);
            }
        }
        int start = 0;
        int end = tokens.size();
        while (start < end && isFiller(tokens.get(start))) {
            start++;
        }
        while (end > start && isFiller(tokens.get(end - 1))) {
            end--;
        }
        return String.join(" ", tokens.subList(start, Math.min(end, start + 4)));
    }

    private static boolean isFiller(String token) {
        return STOP_WORDS.contains(token) || STOP_WORDS.contains(stripAccents(token))
                || AMOUNT_PATTERN.matcher(token).matches();
    }

    private static String formatMap(Map<String, BigDecimal> map) {
        return map.entrySet().stream().limit(5)
                .map(e -> e.getKey() + " " + BrlFormat.money(e.getValue()))
                .collect(Collectors.joining(", "));
    }

    private static boolean containsAny(String text, List<String> words) {
        for (String w : words) {
            if (text.contains(w)) {
                return true;
            }
        }
        return false;
    }

    private static String stripAccents(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }
}
