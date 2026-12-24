package com.project2.library_management.dto.request;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public class UserBorrowRequest {

    @NotNull(message = "ID sách không được để trống")
    private Long bookId;

    private LocalDate dueDate;

    private String notes;

    public Long getBookId() {
        return bookId;
    }

    public void setBookId(Long bookId) {
        this.bookId = bookId;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
