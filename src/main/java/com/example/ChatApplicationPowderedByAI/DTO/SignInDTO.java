package com.example.ChatApplicationPowderedByAI.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SignInDTO {

    @NotBlank(message = "Username is required")
    @Pattern(
            regexp = "^[a-zA-Z0-9_]{3,10}$",
            message = "Invalid username"
    )
    private String username;

    @NotBlank(message = "Password is required")
    @Size(
            max = 64,
            message = "Password cannot exceed 64 characters"
    )
    private String password;
}
