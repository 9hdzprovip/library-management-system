package com.project2.library_management.controller;

import com.project2.library_management.dto.request.UserRequest;
import com.project2.library_management.dto.request.UserUpdateRequest;
import com.project2.library_management.dto.response.MessageResponse;
import com.project2.library_management.dto.response.ReaderSummaryResponse;
import com.project2.library_management.dto.response.UpdateResponse;
import com.project2.library_management.dto.response.UserResponse;
import com.project2.library_management.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/users")
public class UserController {

	private final UserService userService;

	public UserController(UserService userService) {
		this.userService = userService;
	}

	@GetMapping("/me")
	@PreAuthorize("isAuthenticated()")
	public ResponseEntity<UserResponse> getMyProfile(Authentication authentication) {
		return ResponseEntity.ok(userService.getUserByUsername(authentication.getName()));
	}

	@GetMapping("/readers")
	@PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
	public ResponseEntity<List<ReaderSummaryResponse>> getReaders(
			@RequestParam(required = false) String keyword) {
		return ResponseEntity.ok(userService.getReaders(keyword));
	}

	@GetMapping
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<List<UserResponse>> getAllUsers() {
		return ResponseEntity.ok(userService.getAllUsers());
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<UserResponse> getUserById(@PathVariable Long id) {
		return ResponseEntity.ok(userService.getUserById(id));
	}

	@PostMapping
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<UserResponse> createUser(
			@Valid @RequestBody UserRequest request,
			Authentication authentication) {
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(userService.createUser(request, authentication.getName()));
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<UpdateResponse<UserResponse>> updateUser(
			@PathVariable Long id,
			@Valid @RequestBody UserUpdateRequest request,
			Authentication authentication) {
		return ResponseEntity.ok(userService.updateUser(id, request, authentication.getName()));
	}

	@DeleteMapping("/{id}")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<MessageResponse> deleteUser(
			@PathVariable Long id,
			Authentication authentication) {
		userService.deleteUser(id, authentication.getName());
		return ResponseEntity.ok(new MessageResponse("Xóa người dùng thành công"));
	}
}
