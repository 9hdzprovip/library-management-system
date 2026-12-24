package com.project2.library_management.controller;

import com.project2.library_management.dto.request.BorrowBookRequest;
import com.project2.library_management.dto.request.BorrowDecisionRequest;
import com.project2.library_management.dto.request.UserBorrowRequest;
import com.project2.library_management.dto.response.BorrowRecordResponse;
import com.project2.library_management.dto.response.MessageResponse;
import com.project2.library_management.dto.response.PageResponse;
import com.project2.library_management.enums.BorrowStatus;
import com.project2.library_management.service.BorrowRecordService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/borrow-records")
public class BorrowRecordController {

    private final BorrowRecordService borrowRecordService;

    public BorrowRecordController(BorrowRecordService borrowRecordService) {
        this.borrowRecordService = borrowRecordService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public ResponseEntity<List<BorrowRecordResponse>> getAllBorrowRecords() {
        return ResponseEntity.ok(borrowRecordService.getAllBorrowRecords());
    }

    @GetMapping("/paged")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public ResponseEntity<PageResponse<BorrowRecordResponse>> getBorrowRecordsPaged(
            @RequestParam(required = false) BorrowStatus status,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) Long bookId,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return ResponseEntity.ok(borrowRecordService.getBorrowRecordsPaged(status, userId, bookId, keyword, page, size));
    }

    @GetMapping("/my/paged")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<PageResponse<BorrowRecordResponse>> getMyBorrowRecordsPaged(
            Authentication authentication,
            @RequestParam(required = false) BorrowStatus status,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return ResponseEntity.ok(borrowRecordService.getMyBorrowRecordsPaged(authentication.getName(), status, keyword, page, size));
    }

    @GetMapping("/status/{status}")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public ResponseEntity<List<BorrowRecordResponse>> getBorrowRecordsByStatus(@PathVariable String status) {
        return ResponseEntity.ok(borrowRecordService.getBorrowRecordsByStatus(status));
    }

    @GetMapping("/user/{userId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public ResponseEntity<List<BorrowRecordResponse>> getBorrowRecordsByUserId(@PathVariable Long userId) {
        return ResponseEntity.ok(borrowRecordService.getBorrowRecordsByUserId(userId));
    }

    @GetMapping("/my")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<BorrowRecordResponse>> getMyBorrowRecords(Authentication authentication) {
        return ResponseEntity.ok(borrowRecordService.getMyBorrowRecords(authentication.getName()));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public ResponseEntity<BorrowRecordResponse> getBorrowRecordById(@PathVariable Long id) {
        return ResponseEntity.ok(borrowRecordService.getBorrowRecordById(id));
    }

    @PostMapping("/request")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<BorrowRecordResponse> requestBorrow(
            @Valid @RequestBody UserBorrowRequest request,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(borrowRecordService.requestBorrow(authentication.getName(), request));
    }

    @PutMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public ResponseEntity<BorrowRecordResponse> approveBorrow(
            @PathVariable Long id,
            @RequestBody(required = false) BorrowDecisionRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(borrowRecordService.approveBorrow(id, authentication.getName(), request));
    }

    @PutMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public ResponseEntity<BorrowRecordResponse> rejectBorrow(
            @PathVariable Long id,
            @RequestBody(required = false) BorrowDecisionRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(borrowRecordService.rejectBorrow(id, authentication.getName(), request));
    }

    @PutMapping("/{id}/cancel")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<BorrowRecordResponse> cancelBorrowRequest(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(borrowRecordService.cancelBorrowRequest(id, authentication.getName()));
    }

    @PostMapping("/borrow")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public ResponseEntity<BorrowRecordResponse> borrowBook(
            @Valid @RequestBody BorrowBookRequest request,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(borrowRecordService.borrowBook(request, authentication.getName()));
    }

    @PutMapping("/{id}/renew")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<BorrowRecordResponse> renewBorrow(
            @PathVariable Long id,
            Authentication authentication) {
        boolean privileged = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_LIBRARIAN"));
        return ResponseEntity.ok(borrowRecordService.renewBorrow(id, authentication.getName(), privileged));
    }

    @PutMapping("/{id}/return")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public ResponseEntity<BorrowRecordResponse> returnBook(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(borrowRecordService.returnBook(id, authentication.getName()));
    }

    @PutMapping("/{id}/lost")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public ResponseEntity<BorrowRecordResponse> markLost(
            @PathVariable Long id,
            @RequestBody(required = false) BorrowDecisionRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(borrowRecordService.markLost(id, authentication.getName(), request));
    }

    @PutMapping("/update-overdue")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public ResponseEntity<List<BorrowRecordResponse>> updateOverdueBorrowRecords() {
        return ResponseEntity.ok(borrowRecordService.updateOverdueBorrowRecords());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MessageResponse> deleteBorrowRecord(@PathVariable Long id) {
        borrowRecordService.deleteBorrowRecord(id);
        return ResponseEntity.ok(new MessageResponse("Xóa phiếu mượn thành công"));
    }
}
