package com.project2.library_management.dto.response;

import com.project2.library_management.enums.FineStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class FineResponse {

    private Long id;
    private Long borrowRecordId;
    private Long userId;
    private String username;
    private String fullName;
    private Long bookId;
    private String bookTitle;
    private BigDecimal amount;
    private Integer overdueDays;
    private String reason;
    private FineStatus status;
    private LocalDateTime paidAt;
    private String processedBy;
    private LocalDateTime createdAt;

    public FineResponse() {
    }

    public FineResponse(
            Long id, Long borrowRecordId, Long userId, String username, String fullName,
            Long bookId, String bookTitle, BigDecimal amount, Integer overdueDays,
            String reason, FineStatus status, LocalDateTime paidAt, String processedBy,
            LocalDateTime createdAt) {
        this.id = id;
        this.borrowRecordId = borrowRecordId;
        this.userId = userId;
        this.username = username;
        this.fullName = fullName;
        this.bookId = bookId;
        this.bookTitle = bookTitle;
        this.amount = amount;
        this.overdueDays = overdueDays;
        this.reason = reason;
        this.status = status;
        this.paidAt = paidAt;
        this.processedBy = processedBy;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getBorrowRecordId() {
        return borrowRecordId;
    }

    public void setBorrowRecordId(Long borrowRecordId) {
        this.borrowRecordId = borrowRecordId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public Long getBookId() {
        return bookId;
    }

    public void setBookId(Long bookId) {
        this.bookId = bookId;
    }

    public String getBookTitle() {
        return bookTitle;
    }

    public void setBookTitle(String bookTitle) {
        this.bookTitle = bookTitle;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public Integer getOverdueDays() {
        return overdueDays;
    }

    public void setOverdueDays(Integer overdueDays) {
        this.overdueDays = overdueDays;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public FineStatus getStatus() {
        return status;
    }

    public void setStatus(FineStatus status) {
        this.status = status;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public void setPaidAt(LocalDateTime paidAt) {
        this.paidAt = paidAt;
    }

    public String getProcessedBy() {
        return processedBy;
    }

    public void setProcessedBy(String processedBy) {
        this.processedBy = processedBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
