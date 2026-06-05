package com.ne.backend.dto;

import com.ne.backend.enums.Role;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class LoginResponse {
    private String token;
    private Long userId;
    private String fullNames;
    private String email;
    private Role role;
}
