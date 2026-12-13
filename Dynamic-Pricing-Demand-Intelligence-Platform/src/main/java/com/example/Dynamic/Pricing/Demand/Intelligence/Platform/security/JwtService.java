package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;

@Service
public class JwtService {

    @Value("${app.jwt.secret}")
    private String secret;

    @Value("${app.jwt.expiration-ms:3600000}")
    private Long expirationMs;

    private SecretKey getSigningKey(){
        byte[] ketBytes= Decoders.BASE64.decode(secret);
        return Keys.hmacShaKeyFor(ketBytes);
    }

    public  String generateToken(UserDetails userDetails){
        return Jwts.builder()
                .subject(userDetails.getUsername())
                .claim("role",userDetails.getAuthorities()
                .iterator()
                .next()
                .getAuthority()
                )
        .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis()+expirationMs))
                .signWith(getSigningKey())
                .compact();
    }

    public String exactEmail(String token){
        return extractClaims(token).getSubject();

    }

    public boolean isTokenValid(String token,UserDetails userDetails){
        Claims claims=extractClaims(token);

        return claims.getSubject().equals(userDetails.getUsername())
                &&claims.getExpiration().after(new Date())&&userDetails.isEnabled();
    }

    private  Claims extractClaims(String token){
        return Jwts.parser()
                .verifyWith(getSigningKey()).build()
                .parseSignedClaims(token).getPayload();
    }


}
