package com.ne.backend.dto;

import com.ne.backend.enums.Role;
import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class RegisterRequest {

    @NotBlank(message = "Full names are required")
    private String fullNames;

    @Email(message = "Invalid email format")
    @NotBlank(message = "Email is required")
    private String email;

    /**
     * Country code – defaults to +250 (Rwanda) on the frontend.
     * Stored separately for international support.
     * Must start with + followed by 1-3 digits.
     */
    @NotBlank(message = "Country code is required")
    @Pattern(regexp = "^\\+\\d{1,3}$", message = "Country code must be in format +250")
    private String countryCode;

    /**
     * Local phone number without country code.
     * Rwanda format: 9 digits starting with 7.
     */
    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^\\d{9}$", message = "Phone number must be 9 digits (e.g. 788123456)")
    private String phoneNumber;

    /**
     * Password rules: minimum 8 characters, at least one uppercase,
     * one lowercase, one digit, and one special character.
     */
    @NotBlank(message = "Password is required")
    @Size(min = 8, message = "Password must be at least 8 characters")
    @Pattern(
        regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@#$!%*?&^()_+=\\-])[A-Za-z\\d@#$!%*?&^()_+=\\-]{8,}$",
        message = "Password must contain at least one uppercase letter, one lowercase letter, one digit, and one special character"
    )
    private String password;

    @NotNull(message = "Role is required")
    private Role role;

    /** Returns the full phone number combining country code and local number. */
    public String getFullPhone() {
        return countryCode + phoneNumber;
    }
}
