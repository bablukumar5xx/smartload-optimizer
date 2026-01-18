package com.smartload.optimizer.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record Truck(
    @NotNull
    String id,

    @JsonProperty("max_weight_lbs")
    @PositiveOrZero
    int maxWeightLbs,

    @JsonProperty("max_volume_cuft")
    @PositiveOrZero
    int maxVolumeCuft
) {}
