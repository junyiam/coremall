package com.juny.coremall.auth.dto.reponse;


import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/13
 */
public record AdminLoginResponse(
        String token,
        String tokenType,
        long expiresIn,
        Long adminId,
        String userName,
        String realName,
        List<String> permissions
) {}
