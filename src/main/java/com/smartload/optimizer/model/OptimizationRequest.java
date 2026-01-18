package com.smartload.optimizer.model;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record OptimizationRequest(
    @NotNull
    @Valid
    Truck truck,

    @NotEmpty
    @Valid
    List<Order> orders
) {}
