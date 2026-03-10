package com.ali.invwarn.gateway.auth;

import com.ali.invwarn.common.api.ApiResponse;
import com.ali.invwarn.common.jwt.JwtUtil;
import lombok.Data;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    // demo login: accept any username/password and issue a token
    @PostMapping("/login")
    public ApiResponse<LoginResp> login(@RequestBody LoginReq req) {
        String token = JwtUtil.generateToken(
                req.getUsername(),
                Map.of("role", "USER"),
                24L * 60 * 60 * 1000 // 24h
        );
        return ApiResponse.ok(new LoginResp(token));
    }

    @Data
    public static class LoginReq {
        private String username;
        private String password;
    }

    @Data
    public static class LoginResp {
        private final String token;
    }
}
