package com.example.crud.security.service;

import com.example.crud.security.entity.RefreshToken;
import com.example.crud.security.repository.RefreshTokenRepository;
import com.example.crud.security.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

@Service
public class RefreshTokenService {

    @Value("${jwt.refreshExpiration}")
    private Long refreshTokenDurationMs;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    public Optional<RefreshToken> findByToken(String token) {
        // En Redis el token es el ID, así que usamos findById
        return refreshTokenRepository.findById(token);
    }

    public RefreshToken createRefreshToken(String username) {
        // 1. Generamos el token UUID
        String tokenId = UUID.randomUUID().toString();
        
        // 2. Calculamos expiración en SEGUNDOS (Redis usa segundos, Java suele usar Milisegundos)
        long expirationInSeconds = refreshTokenDurationMs / 1000;

        // 3. Creamos la entidad
        RefreshToken refreshToken = new RefreshToken(
                tokenId,
                username,
                expirationInSeconds
        );

        // 4. Guardamos en Redis
        refreshToken = refreshTokenRepository.save(refreshToken);
        
        return refreshToken;
    }

    // Método para crear usando ID de usuario (sobrecarga por si lo necesitas)
    public RefreshToken createRefreshToken(Long userId) {
        String username = usuarioRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado")).getNombreUsuario();
        return createRefreshToken(username);
    }

    /* 
     ELIMINADO: verifyExpiration
     Razón: Redis elimina automáticamente los tokens expirados. 
     Si findByToken devuelve algo, es válido seguro.
    */

    public void deleteByToken(String token) {
        refreshTokenRepository.deleteById(token);
    }
    
    // Si necesitas borrar todas las sesiones de un usuario (ej: cambiar contraseña)
    public void deleteByUsername(String username) {
        Optional<RefreshToken> token = refreshTokenRepository.findByUsername(username);
        token.ifPresent(refreshTokenRepository::delete);
    }
}