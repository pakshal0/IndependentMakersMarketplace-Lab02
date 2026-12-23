package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

// A null or missing field means "leave this value unchanged"
public record ProductPatchRequest(
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Size(max = 120) String name,

        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Size(max = 2000) String description,

        List<@NotBlank @Size(max = 50) String> tags,

        Long ownerId
) {
}
