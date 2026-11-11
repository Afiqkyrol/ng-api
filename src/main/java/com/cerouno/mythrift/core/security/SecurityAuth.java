package com.cerouno.mythrift.core.security;

import jakarta.servlet.http.HttpServletRequest;

public class SecurityAuth {

    public static boolean AuthorizeToken(HttpServletRequest request){

        String authorizationHeader = request.getHeader("Authorization");
        if (authorizationHeader != null && authorizationHeader.startsWith("Bearer ")) {

            String token = authorizationHeader.substring(7);

            return JwtSecurity.validateToken(token);

        } else {
            return false;
        }
    }

    public static Long ExtractUserId(HttpServletRequest request){
        return JwtSecurity.extractUserId(request.getHeader("Authorization").substring(7));
    }

    public static Long ExtractRoleId(HttpServletRequest request){
        return JwtSecurity.extractUserRole(request.getHeader("Authorization").substring(7));
    }
}
