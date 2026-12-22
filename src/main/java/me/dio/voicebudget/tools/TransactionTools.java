package me.dio.voicebudget.tools;

import me.dio.voicebudget.model.FinancialTransaction;
import me.dio.voicebudget.model.TransactionType;
import me.dio.voicebudget.service.TransactionService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * Ferramentas que o modelo pode chamar via Tool Calling. O modelo nunca
 * acessa o banco diretamente: ele pede, e a aplicação executa a regra real.
 */
@Component
public class TransactionTools {

    private final TransactionService service;

    public TransactionTools(TransactionService service) {
        this.service = service;
    }

    @Tool(description = "Registra uma nova transação financeira (receita ou despesa) no orçamento do usuário")
    public String createTransaction(
            @ToolParam(description = "Descrição curta da transação, ex.: mercado, salário, aluguel") String description,
            @ToolParam(description = "Valor positivo da transação em reais, ex.: 150.90") BigDecimal amount,
            @ToolParam(description = "Tipo da transação: RECEITA ou DESPESA") TransactionType type,
            @ToolParam(description = "Categoria da transação, ex.: alimentação, moradia, transporte, salário") String category) {
        FinancialTransaction saved = service.create(description, amount, type, category, LocalDate.now());
        return "Transação registrada: " + saved.getType() + " de R$ " + saved.getAmount()
                + " em " + saved.getDescription() + " (categoria " + saved.getCategory() + ").";
    }

    @Tool(description = "Lista as transações financeiras mais recentes do usuário")
    public List<String> listRecentTransactions() {
        return service.listAll().stream()
                .limit(10)
                .map(t -> t.getDate() + " - " + t.getType() + " - R$ " + t.getAmount()
                        + " - " + t.getDescription() + " (" + t.getCategory() + ")")
                .toList();
    }

    @Tool(description = "Retorna o resumo financeiro de um mês: receitas, despesas, saldo e despesas por categoria")
    public TransactionService.MonthlySummary monthlySummary(
            @ToolParam(description = "Mês no formato AAAA-MM, ex.: 2026-12. Se o usuário falar 'este mês', use o mês atual.") String month) {
        YearMonth target = (month == null || month.isBlank()) ? YearMonth.now() : YearMonth.parse(month);
        return service.monthlySummary(target);
    }
}
