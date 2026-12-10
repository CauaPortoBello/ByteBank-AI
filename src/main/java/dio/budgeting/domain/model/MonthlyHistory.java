package dio.budgeting.domain.model;

import java.math.BigDecimal;
import java.time.YearMonth;

public record MonthlyHistory(YearMonth month,
                             BigDecimal income,
                             BigDecimal expense,
                             BigDecimal net,
                             int transactionCount) {
}
