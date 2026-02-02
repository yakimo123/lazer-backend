package com.laserorder.backend.service;

import com.laserorder.backend.dto.*;
import com.laserorder.backend.entity.Transaction;
import com.laserorder.backend.entity.TransactionType;
import com.laserorder.backend.entity.User;
import com.laserorder.backend.repository.TransactionRepository;
import com.laserorder.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class WalletService {
    
    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    
    public BalanceResponse getBalance(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        return new BalanceResponse(user.getBalance(), user.getEmail());
    }
    
    @Transactional
    public TransactionResponse topup(String email, TopupRequest request) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        BigDecimal balanceBefore = user.getBalance();
        BigDecimal balanceAfter = balanceBefore.add(request.getAmount());
        
        // Update user balance
        user.setBalance(balanceAfter);
        userRepository.save(user);
        
        // Create transaction record
        Transaction transaction = new Transaction();
        transaction.setUser(user);
        transaction.setType(TransactionType.TOPUP);
        transaction.setAmount(request.getAmount());
        transaction.setBalanceBefore(balanceBefore);
        transaction.setBalanceAfter(balanceAfter);
        transaction.setDescription(request.getDescription() != null ? 
            request.getDescription() : "Wallet topup");
        
        Transaction savedTransaction = transactionRepository.save(transaction);
        
        return convertToResponse(savedTransaction);
    }
    
    @Transactional
    public TransactionResponse pay(String email, PaymentRequest request) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        BigDecimal balanceBefore = user.getBalance();
        
        // Validate insufficient balance
        if (balanceBefore.compareTo(request.getAmount()) < 0) {
            throw new RuntimeException("Insufficient balance. Current balance: " + 
                balanceBefore + ", Required: " + request.getAmount());
        }
        
        BigDecimal balanceAfter = balanceBefore.subtract(request.getAmount());
        
        // Update user balance
        user.setBalance(balanceAfter);
        userRepository.save(user);
        
        // Create transaction record
        Transaction transaction = new Transaction();
        transaction.setUser(user);
        transaction.setType(TransactionType.PAYMENT);
        transaction.setAmount(request.getAmount());
        transaction.setBalanceBefore(balanceBefore);
        transaction.setBalanceAfter(balanceAfter);
        transaction.setDescription(request.getDescription() != null ? 
            request.getDescription() : "Payment");
        
        Transaction savedTransaction = transactionRepository.save(transaction);
        
        return convertToResponse(savedTransaction);
    }
    
    public List<TransactionResponse> getTransactionHistory(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        List<Transaction> transactions = transactionRepository.findByUserOrderByCreatedAtDesc(user);
        
        return transactions.stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }
    
    private TransactionResponse convertToResponse(Transaction transaction) {
        return new TransactionResponse(
            transaction.getId(),
            transaction.getType(),
            transaction.getAmount(),
            transaction.getBalanceBefore(),
            transaction.getBalanceAfter(),
            transaction.getDescription(),
            transaction.getCreatedAt()
        );
    }
}
