package dio.budgeting.infrastructure.http.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateTransactionRequest(

        @Schema(example = "Compras no supermercado")
        @NotBlank(message = "A descrição é obrigatória.")
        @Size(max = 255, message = "A descrição deve ter no máximo 255 caracteres.")
        String description,

        @Schema(example = "85.50")
        @NotNull(message = "O valor é obrigatório.")
        @Positive(message = "O valor deve ser maior que zero.")
        @Digits(integer = 9, fraction = 2, message = "O valor deve ter até 9 dígitos inteiros e 2 casas decimais.")
        BigDecimal amount,

        @Schema(allowableValues = {"RECEITA", "DESPESA"}, example = "DESPESA")
        @NotBlank(message = "O tipo é obrigatório (RECEITA ou DESPESA).")
        String type,

        @Schema(example = "Alimentação")
        @NotBlank(message = "A categoria é obrigatória.")
        @Size(max = 60, message = "A categoria deve ter no máximo 60 caracteres.")
        String category,

        @Schema(description = "Formato yyyy-MM-dd. Omitida = hoje.", example = "2026-12-09")
        LocalDate date) {
}
