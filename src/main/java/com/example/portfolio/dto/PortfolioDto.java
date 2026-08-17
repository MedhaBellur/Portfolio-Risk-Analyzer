package com.example.portfolio.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request body for creating a Portfolio.
 * Kept separate from the entity so the API contract doesn't break if the
 * entity's internal structure changes later - a standard best practice.
 */
public record PortfolioDto(@NotBlank String name) {
}
