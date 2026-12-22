package me.dio.voicebudget.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import me.dio.voicebudget.model.FinancialTransaction;
import me.dio.voicebudget.model.TransactionType;
import me.dio.voicebudget.service.TransactionService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/transactions")
public class TransactionController {

    private final TransactionService service;

    public TransactionController(TransactionService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TransactionResponse create(@Valid @RequestBody CreateTransactionRequest request) {
        FinancialTransaction saved = service.create(request.description(), request.amount(),
                request.type(), request.category(), request.date());
        return TransactionResponse.from(saved);
    }

    @GetMapping
    public List<TransactionResponse> list() {
        return service.listAll().stream().map(TransactionResponse::from).toList();
    }

    @GetMapping("/summary")
    public TransactionService.MonthlySummary summary(
            @RequestParam(required = false) String month) {
        YearMonth target = (month == null || month.isBlank()) ? YearMonth.now() : YearMonth.parse(month);
        return service.monthlySummary(target);
    }

    public record CreateTransactionRequest(
            @NotBlank String description,
            @NotNull @Positive BigDecimal amount,
            @NotNull TransactionType type,
            String category,
            LocalDate date) {
    }

    public record TransactionResponse(Long id, String description, BigDecimal amount,
                                      TransactionType type, String category, LocalDate date) {
        static TransactionResponse from(FinancialTransaction transaction) {
            return new TransactionResponse(transaction.getId(), transaction.getDescription(),
                    transaction.getAmount(), transaction.getType(),
                    transaction.getCategory(), transaction.getDate());
        }
    }
}
