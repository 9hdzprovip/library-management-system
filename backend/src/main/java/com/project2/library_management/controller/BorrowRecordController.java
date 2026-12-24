package com.project2.library_management.controller;

import com.project2.library_management.dto.request.BorrowBookRequest;
import com.project2.library_management.dto.response.BorrowRecordResponse;
import com.project2.library_management.dto.response.MessageResponse;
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
		String username = authentication.getName();
		return ResponseEntity.ok(borrowRecordService.getMyBorrowRecords(username));
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
	public ResponseEntity<BorrowRecordResponse> getBorrowRecordById(@PathVariable Long id) {
		return ResponseEntity.ok(borrowRecordService.getBorrowRecordById(id));
	}

	@PostMapping("/borrow")
	@PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
	public ResponseEntity<BorrowRecordResponse> borrowBook(@Valid @RequestBody BorrowBookRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(borrowRecordService.borrowBook(request));
	}

	@PutMapping("/{id}/return")
	@PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
	public ResponseEntity<BorrowRecordResponse> returnBook(@PathVariable Long id) {
		return ResponseEntity.ok(borrowRecordService.returnBook(id));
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
