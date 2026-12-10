package dio.budgeting.infrastructure.ai.tools;

import dio.budgeting.application.service.PeriodResolver;
import dio.budgeting.application.usecase.RegisterTransactionUseCase;
import dio.budgeting.domain.exception.DomainValidationException;
import dio.budgeting.domain.model.Transaction;
import dio.budgeting.domain.model.TransactionType;
import dio.budgeting.infrastructure.ai.tools.ToolViews.TransactionView;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Ferramentas que ALTERAM dados (registrar receita/despesa). Uma instância nova é criada a cada
 * requisição, o que permite impor limites por requisição:
 * <ul>
 *   <li>no máximo {@code maxWrites} registros por mensagem do usuário;</li>
 *   <li>registros idênticos repetidos na mesma requisição são recusados.</li>
 * </ul>
 * Toda validação financeira continua centralizada no caso de uso.
 */
public class FinancialCommandTools {

    private static final Logger log = LoggerFactory.getLogger(FinancialCommandTools.class);

    private final RegisterTransactionUseCase register;
    private final int maxWrites;
    private final AtomicInteger writes = new AtomicInteger();
    private final Set<String> signatures = new HashSet<>();

    public FinancialCommandTools(RegisterTransactionUseCase register, int maxWrites) {
        this.register = register;
        this.maxWrites = maxWrites;
    }

    @Tool(name = "register_income",
            description = "Registra uma RECEITA (dinheiro recebido: salário, venda, reembolso...). "
                    + "Só chame quando o usuário informar claramente o valor.")
    public ToolResult registerIncome(
            @ToolParam(description = "Descrição curta da receita, ex.: 'Salário de dezembro'.") String description,
            @ToolParam(description = "Valor em reais, positivo, até 2 casas decimais. Ex.: 2500 ou 85.50.") BigDecimal amount,
            @ToolParam(description = "Categoria, ex.: Salário, Freelance, Investimentos.") String category,
            @ToolParam(description = "Data no formato yyyy-MM-dd. Omitido = hoje.", required = false) String date) {
        return write("register_income", TransactionType.RECEITA, description, amount, category, date);
    }

    @Tool(name = "register_expense",
            description = "Registra uma DESPESA (dinheiro gasto). "
                    + "Só chame quando o usuário informar claramente o valor.")
    public ToolResult registerExpense(
            @ToolParam(description = "Descrição curta da despesa, ex.: 'Compras no supermercado'.") String description,
            @ToolParam(description = "Valor em reais, positivo, até 2 casas decimais. Ex.: 50 ou 85.50.") BigDecimal amount,
            @ToolParam(description = "Categoria, ex.: Alimentação, Transporte, Moradia, Lazer.") String category,
            @ToolParam(description = "Data no formato yyyy-MM-dd. Omitido = hoje.", required = false) String date) {
        return write("register_expense", TransactionType.DESPESA, description, amount, category, date);
    }

    private ToolResult write(String tool, TransactionType type, String description, BigDecimal amount,
                             String category, String date) {
        if (writes.get() >= maxWrites) {
            return ToolResult.error("Limite de " + maxWrites + " registros por solicitação atingido.");
        }
        String signature = type + "|" + description + "|" + amount + "|" + category + "|" + date;
        if (!signatures.add(signature)) {
            return ToolResult.error("Registro duplicado na mesma solicitação foi ignorado.");
        }
        try {
            LocalDate parsedDate = date == null || date.isBlank() ? null : PeriodResolver.parseDate(date);
            Transaction saved = register.execute(
                    new RegisterTransactionUseCase.Command(description, amount, type, category, parsedDate));
            writes.incrementAndGet();
            String label = type == TransactionType.RECEITA ? "Receita" : "Despesa";
            return ToolResult.ok(label + " registrada com sucesso.", TransactionView.from(saved));
        } catch (DomainValidationException e) {
            signatures.remove(signature);
            return ToolResult.error(e.getMessage());
        } catch (RuntimeException e) {
            signatures.remove(signature);
            log.warn("Falha inesperada na ferramenta {}: {}", tool, e.getClass().getSimpleName());
            return ToolResult.error("Falha ao registrar a transação.");
        }
    }
}
