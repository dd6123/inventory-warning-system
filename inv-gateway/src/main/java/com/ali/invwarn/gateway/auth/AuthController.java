package com.ali.invwarn.gateway.auth;

import com.ali.invwarn.common.api.ApiResponse;
import com.ali.invwarn.gateway.util.JwtUtils;
import lombok.Data;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final JwtUtils jwtUtils;

    public AuthController(JwtUtils jwtUtils) {
        this.jwtUtils = jwtUtils;
    }

    @PostMapping("/login")
    public ApiResponse<LoginResp> login(@RequestBody LoginReq req) {
        if (req.getUsername() == null || req.getUsername().isBlank()
                || req.getPassword() == null || req.getPassword().isBlank()) {
            return ApiResponse.fail(1, "用户名或密码不能为空");
        }

        String token = jwtUtils.generateToken(req.getUsername());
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