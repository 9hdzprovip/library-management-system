package com.project2.library_management.controller;

import com.project2.library_management.dto.response.FineResponse;
import com.project2.library_management.enums.FineStatus;
import com.project2.library_management.service.FineService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/fines")
public class FineController {

    private final FineService fineService;

    public FineController(FineService fineService) {
        this.fineService = fineService;
    }

    @GetMapping("/my")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<FineResponse>> getMyFines(Authentication authentication) {
        return ResponseEntity.ok(fineService.getMyFines(authentication.getName()));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public ResponseEntity<List<FineResponse>> getAllFines(@RequestParam(required = false) FineStatus status) {
        return ResponseEntity.ok(fineService.getAllFines(status));
    }

    @PutMapping("/{id}/pay")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public ResponseEntity<FineResponse> payFine(@PathVariable Long id, Authentication authentication) {
        return ResponseEntity.ok(fineService.payFine(id, authentication.getName()));
    }

    @PutMapping("/{id}/waive")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public ResponseEntity<FineResponse> waiveFine(@PathVariable Long id, Authentication authentication) {
        return ResponseEntity.ok(fineService.waiveFine(id, authentication.getName()));
    }
}
