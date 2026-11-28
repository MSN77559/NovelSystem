package org.example.ainovelplatform.common;


import cn.hutool.core.lang.UUID;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;

import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.List;


@Component
public class Jwt {
    // 从yml读取固定密钥字符串
    @Value("${jwt.secret-key}")
    private String secretStr;


    // 把字符串转为SecretKey对象，每次获取都基于yml里固定字符串
    private SecretKey getSecretKey(){
        return Keys.hmacShaKeyFor(secretStr.getBytes());
    }

    // 1. 生成 Token（发车票）
    public String generateToken(Long userId, String username, List<String> roles) {
        String jti = UUID.randomUUID().toString();
        return Jwts.builder()
                .setId(jti)
                .claim("userId", userId)       // 把用户ID放进票里
                .claim("username", username)   // 把用户名放进票里
                .claim("roles", roles)
                .setIssuedAt(new Date())       // 发证时间
                .setExpiration(new Date(System.currentTimeMillis() + Constant.JWT_EXPIRE*1000))
                .signWith(getSecretKey())          // 盖上防伪印章
                .compact();
    }

    // 2. 解析 Token（验证车票真伪）
    public Claims parseToken(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSecretKey()) // 用同样的印章去验票
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    public String getTokenId(String token) {
        return parseToken(token).getId();
    }

    public long getExpirationMillis(String token) {
        return parseToken(token).getExpiration().getTime();
    }
}