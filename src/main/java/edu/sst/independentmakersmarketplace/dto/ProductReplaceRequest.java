package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record ProductReplaceRequest(
        @NotBlank @Size(max = 120) String name,

        @NotBlank @Size(max = 2000) String description,

        @NotNull List<@NotBlank @Size(max = 50) String> tags,

        @NotNull Long ownerId
) {
}
