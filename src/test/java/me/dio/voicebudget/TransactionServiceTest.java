package me.dio.voicebudget;

import me.dio.voicebudget.model.FinancialTransaction;
import me.dio.voicebudget.model.TransactionType;
import me.dio.voicebudget.repository.FinancialTransactionRepository;
import me.dio.voicebudget.service.TransactionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private FinancialTransactionRepository repository;

    @InjectMocks
    private TransactionService service;

    @Test
    void rejectsNonPositiveAmount() {
        assertThrows(IllegalArgumentException.class, () -> service.create(
                "mercado", BigDecimal.ZERO, TransactionType.DESPESA, "alimentação", LocalDate.now()));
    }

    @Test
    void rejectsBlankDescription() {
        assertThrows(IllegalArgumentException.class, () -> service.create(
                " ", BigDecimal.TEN, TransactionType.DESPESA, "alimentação", LocalDate.now()));
    }

    @Test
    void normalizesCategoryAndDefaultsDate() {
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        FinancialTransaction saved = service.create(
                " mercado ", new BigDecimal("150.90"), TransactionType.DESPESA, " Alimentação ", null);
        assertEquals("mercado", saved.getDescription());
        assertEquals("alimentação", saved.getCategory());
        assertEquals(LocalDate.now(), saved.getDate());
    }

    @Test
    void monthlySummaryComputesBalanceAndExpensesByCategory() {
        YearMonth month = YearMonth.of(2026, 12);
        when(repository.findByDateBetweenOrderByDateDesc(month.atDay(1), month.atEndOfMonth()))
                .thenReturn(List.of(
                        new FinancialTransaction("salário", new BigDecimal("5000"),
                                TransactionType.RECEITA, "salário", month.atDay(5)),
                        new FinancialTransaction("mercado", new BigDecimal("600"),
                                TransactionType.DESPESA, "alimentação", month.atDay(10)),
                        new FinancialTransaction("restaurante", new BigDecimal("200"),
                                TransactionType.DESPESA, "alimentação", month.atDay(12)),
                        new FinancialTransaction("aluguel", new BigDecimal("1500"),
                                TransactionType.DESPESA, "moradia", month.atDay(15))));

        TransactionService.MonthlySummary summary = service.monthlySummary(month);

        assertEquals(new BigDecimal("5000"), summary.totalIncome());
        assertEquals(new BigDecimal("2300"), summary.totalExpenses());
        assertEquals(new BigDecimal("2700"), summary.balance());
        assertEquals(new BigDecimal("800"), summary.expensesByCategory().get("alimentação"));
        assertEquals(4, summary.transactionCount());
    }
}
