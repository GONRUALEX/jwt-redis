package com.example.crud.security.controller;

import com.example.crud.dto.Mensaje;
import com.example.crud.security.dto.JwtDto;
import com.example.crud.security.dto.LoginUsuario;
import com.example.crud.security.dto.NuevoUsuario;
import com.example.crud.security.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;

@RestController
@RequestMapping("/auth")
@CrossOrigin
public class AuthController {

    @Autowired
    AuthService authService;

    @PostMapping("/nuevo")
    public ResponseEntity<?> nuevo(@Valid @RequestBody NuevoUsuario nuevoUsuario) {
        authService.registrar(nuevoUsuario);
        return new ResponseEntity<>(new Mensaje("Usuario guardado"), HttpStatus.CREATED);
    }

    @PostMapping("/login")
    public ResponseEntity<JwtDto> login(@Valid @RequestBody LoginUsuario loginUsuario) {
        JwtDto jwtDto = authService.login(loginUsuario);
        
        // Creamos la cookie HttpOnly con el refresh token obtenido del servicio
        ResponseCookie jwtCookie = createRefreshTokenCookie(jwtDto.getRefreshToken()); // Asumiendo que añadiste getRefreshToken a JwtDto
        
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, jwtCookie.toString())
                .body(jwtDto);
    }

    @PostMapping("/refresh")
    public ResponseEntity<JwtDto> refresh(HttpServletRequest request) {
        String refreshToken = getRefreshTokenFromCookie(request);
        JwtDto jwtDto = authService.refresh(refreshToken);
        
        ResponseCookie jwtCookie = createRefreshTokenCookie(jwtDto.getRefreshToken());
        
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, jwtCookie.toString())
                .body(jwtDto);
    }
    
    @PostMapping("/logout")
    public ResponseEntity<?> logout() {
        // En Redis, idealmente borraríamos el refresh token aquí también llamando al servicio,
        // pero limpiar la cookie es el paso crítico para el cliente.
        ResponseCookie cookie = ResponseCookie.from("refreshToken", "")
                .maxAge(0)
                .path("/")
                .build();
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, cookie.toString()).body(new Mensaje("Log out exitoso"));
    }

    // Métodos auxiliares privados para mantener limpio el código
    private String getRefreshTokenFromCookie(HttpServletRequest request) {
        if (request.getCookies() == null) throw new RuntimeException("No hay cookies");
        return Arrays.stream(request.getCookies())
                .filter(c -> "refreshToken".equals(c.getName()))
                .findFirst()
                .map(jakarta.servlet.http.Cookie::getValue)
                .orElseThrow(() -> new RuntimeException("Refresh token no encontrado en cookies"));
    }

    private ResponseCookie createRefreshTokenCookie(String token) {
        return ResponseCookie.from("refreshToken", token)
                .httpOnly(true)
                .secure(false) // Poner true en producción (HTTPS)
                .path("/auth/refresh")
                .maxAge(24 * 60 * 60) // Coincide con tu configuración
                .sameSite("Strict")
                .build();
    }
}