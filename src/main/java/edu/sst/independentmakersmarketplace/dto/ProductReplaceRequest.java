package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ProductReplaceRequest(
    @NotBlank(message = "Product name is required")
    @Size(max = 150, message = "Product name must be at most 150 characters")
    String name,

    @NotBlank(message = "Description is required")
    @Size(max = 1000, message = "Description must be at most 1000 characters")
    String description,

    @NotNull(message = "Tags are required")
    List<@NotBlank(message = "Tag must not be blank") @Size(max = 100, message = "Tag must be at most 100 characters") String> tags,

    @NotNull(message = "Owner ID is required")
    @Positive(message = "Owner ID must be a positive number")
    Long ownerId
) {
}
