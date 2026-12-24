package com.project2.library_management.dto.request;

import java.time.LocalDate;

public class BorrowDecisionRequest {

    private LocalDate dueDate;
    private String notes;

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
