package com.talent.bridge.controller;
import com.talent.bridge.dto.ImportHistoryView;
import com.talent.bridge.service.ImportHistoryService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/imports")
public class ImportHistoryController {

    private final ImportHistoryService history;

    public ImportHistoryController(ImportHistoryService history) { this.history = history; }

    @GetMapping
    public PagedModel<ImportHistoryView> list(
            @RequestParam(required = false) @Pattern(regexp = "STARTED|COMPLETED|FAILED") String status,
            @RequestParam(defaultValue = "0") @Min(0) @Max(1_000_000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return new PagedModel<>(history.list(status, page, size));
    }

    // Which import brought in this application? 404 if none did.
    @GetMapping("/for-application")
    public ResponseEntity<ImportHistoryView> forApplication(@RequestParam String jobRef) {
        return ResponseEntity.of(history.findImportOf(jobRef));
    }
}
