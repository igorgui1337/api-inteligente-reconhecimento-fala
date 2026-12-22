package me.dio.voicebudget.service;

import me.dio.voicebudget.model.FinancialTransaction;
import me.dio.voicebudget.model.TransactionType;
import me.dio.voicebudget.repository.FinancialTransactionRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class TransactionService {

    private final FinancialTransactionRepository repository;

    public TransactionService(FinancialTransactionRepository repository) {
        this.repository = repository;
    }

    public FinancialTransaction create(String description, BigDecimal amount, TransactionType type,
                                       String category, LocalDate date) {
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("A descrição da transação é obrigatória.");
        }
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("O valor da transação deve ser maior que zero.");
        }
        if (type == null) {
            throw new IllegalArgumentException("O tipo da transação é obrigatório: RECEITA ou DESPESA.");
        }
        String normalizedCategory = (category == null || category.isBlank())
                ? "geral"
                : category.trim().toLowerCase();
        LocalDate transactionDate = date == null ? LocalDate.now() : date;
        return repository.save(new FinancialTransaction(
                description.trim(), amount, type, normalizedCategory, transactionDate));
    }

    public List<FinancialTransaction> listAll() {
        return repository.findAllByOrderByDateDesc();
    }

    /**
     * Evolução própria do projeto: resumo mensal com saldo e total de
     * despesas agrupado por categoria, para responder perguntas como
     * "quanto gastei com mercado este mês?" sem depender só do modelo.
     */
    public MonthlySummary monthlySummary(YearMonth month) {
        YearMonth target = month == null ? YearMonth.now() : month;
        List<FinancialTransaction> transactions = repository.findByDateBetweenOrderByDateDesc(
                target.atDay(1), target.atEndOfMonth());

        BigDecimal income = sum(transactions, TransactionType.RECEITA);
        BigDecimal expenses = sum(transactions, TransactionType.DESPESA);
        Map<String, BigDecimal> expensesByCategory = transactions.stream()
                .filter(t -> t.getType() == TransactionType.DESPESA)
                .collect(Collectors.groupingBy(FinancialTransaction::getCategory,
                        LinkedHashMap::new,
                        Collectors.reducing(BigDecimal.ZERO, FinancialTransaction::getAmount, BigDecimal::add)));

        return new MonthlySummary(target.toString(), income, expenses,
                income.subtract(expenses), expensesByCategory, transactions.size());
    }

    private BigDecimal sum(List<FinancialTransaction> transactions, TransactionType type) {
        return transactions.stream()
                .filter(t -> t.getType() == type)
                .map(FinancialTransaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public record MonthlySummary(String month, BigDecimal totalIncome, BigDecimal totalExpenses,
                                 BigDecimal balance, Map<String, BigDecimal> expensesByCategory,
                                 int transactionCount) {
    }
}
