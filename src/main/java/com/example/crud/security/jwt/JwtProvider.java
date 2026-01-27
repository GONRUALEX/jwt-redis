package com.example.crud.security.jwt;


import java.nio.charset.StandardCharsets;
import java.security.SignatureException;
import java.util.Date;

import javax.crypto.SecretKey;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import com.example.crud.security.entity.UsuarioPrincipal;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.UnsupportedJwtException;
import io.jsonwebtoken.security.Keys;

@Component
public class JwtProvider {

	private final static Logger loggerInfo = LoggerFactory.getLogger(JwtProvider.class);
	
	@Value("${jwt.secret}")
	private String secret;
	
	@Value("${jwt.expiration}")
	private int expiration;
	
	public String generateToken(Authentication authentication) {
		UsuarioPrincipal usuarioPrincipal = (UsuarioPrincipal) authentication.getPrincipal();
		SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
		return Jwts.builder().subject(usuarioPrincipal.getUsername()).expiration(new Date(new Date().getTime() + expiration*1000L)).issuedAt(new Date())
				.signWith(key)
				.compact();
	}
	
	public String getNombreUsuarioFromToken(String token) {
		SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
		return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload().getSubject();
	}
	
	public boolean validateToken(String token) {
		try {
			SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
			Jwts.parser().verifyWith(key).build().parseSignedClaims(token);
			return true;
		}catch(MalformedJwtException e) {
			loggerInfo.error("token mal formado");
		}catch(UnsupportedJwtException e) {
			loggerInfo.error("TOKEN NO SOPORTADO");
		}catch(ExpiredJwtException e) {
			loggerInfo.error("token expirado");
		}catch(IllegalArgumentException e) {
			loggerInfo.error("token vacio");
		}catch(io.jsonwebtoken.security.SignatureException e) {
			loggerInfo.error("fail en la firma");
		}
		return false;
	}
	
	public String generateTokenFromUsername(String username) {
		SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
	    return Jwts.builder()
	            .subject(username)
	            .issuedAt(new Date())
	            .expiration(new Date(new Date().getTime() + expiration * 1000))
	            .signWith(key)
	            .compact();
	}
	
	
}
