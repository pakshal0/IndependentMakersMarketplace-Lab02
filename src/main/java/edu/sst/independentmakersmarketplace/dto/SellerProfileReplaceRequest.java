package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record SellerProfileReplaceRequest(
        @NotBlank @Size(max = 120) String shopName,

        @NotBlank @Email @Size(max = 254) String email,

        @NotBlank @Size(max = 2000) String description,

        @NotNull List<@NotBlank @Size(max = 50) String> tags
) {
}
