package com.smartload.optimizer.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.time.LocalDate;

public record Order(
    @NotNull
    String id,

    @JsonProperty("payout_cents")
    @Positive
    long payoutCents,

    @JsonProperty("weight_lbs")
    @Positive
    int weightLbs,

    @JsonProperty("volume_cuft")
    @Positive
    int volumeCuft,

    @NotNull
    String origin,

    @NotNull
    String destination,

    @JsonProperty("pickup_date")
    @NotNull
    LocalDate pickupDate,

    @JsonProperty("delivery_date")
    @NotNull
    LocalDate deliveryDate,

    @JsonProperty("is_hazmat")
    boolean isHazmat
) {
}
