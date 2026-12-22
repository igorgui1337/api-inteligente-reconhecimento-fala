package me.dio.voicebudget.repository;

import me.dio.voicebudget.model.FinancialTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface FinancialTransactionRepository extends JpaRepository<FinancialTransaction, Long> {

    List<FinancialTransaction> findByDateBetweenOrderByDateDesc(LocalDate start, LocalDate end);

    List<FinancialTransaction> findAllByOrderByDateDesc();
}
