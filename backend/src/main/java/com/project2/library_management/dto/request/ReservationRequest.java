package com.project2.library_management.dto.request;

import jakarta.validation.constraints.NotNull;

public class ReservationRequest {

    @NotNull(message = "ID sách không được để trống")
    private Long bookId;

    public Long getBookId() {
        return bookId;
    }

    public void setBookId(Long bookId) {
        this.bookId = bookId;
    }
}
