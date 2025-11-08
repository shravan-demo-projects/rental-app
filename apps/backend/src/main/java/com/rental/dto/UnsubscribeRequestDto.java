package com.rental.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class UnsubscribeRequestDto {
    @NotBlank(message = "Token can't be blank")
    private String token;
}
