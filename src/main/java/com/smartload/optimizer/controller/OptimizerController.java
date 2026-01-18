package com.smartload.optimizer.controller;

import com.smartload.optimizer.model.OptimizationRequest;
import com.smartload.optimizer.model.OptimizationResponse;
import com.smartload.optimizer.service.OptimizerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/load-optimizer")
@RequiredArgsConstructor
public class OptimizerController {

    private final OptimizerService optimizerService;

    @PostMapping("/optimize")
    public ResponseEntity<OptimizationResponse> optimize(@RequestBody @Valid OptimizationRequest request) {
        // Validation handled by @Valid annotations on Records
        OptimizationResponse response = optimizerService.optimize(request);
        return ResponseEntity.ok(response);
    }
}
