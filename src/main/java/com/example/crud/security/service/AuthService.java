package com.example.crud.security.service;

import com.example.crud.security.dto.*;
import com.example.crud.security.entity.*;
import com.example.crud.security.enums.RolNombre;
import com.example.crud.security.jwt.JwtProvider;
import com.example.crud.security.repository.RefreshTokenRepository;
import com.example.crud.security.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Service
public class AuthService {

    @Autowired
    UsuarioRepository usuarioRepository;
    @Autowired
    RolService rolService;
    @Autowired
    PasswordEncoder passwordEncoder;
    @Autowired
    AuthenticationManager authenticationManager;
    @Autowired
    JwtProvider jwtProvider;
    @Autowired
    RefreshTokenRepository refreshTokenRepository;

    @Value("${jwt.refreshExpiration}")
    private Long refreshTokenDurationMs;

    public void registrar(NuevoUsuario nuevoUsuario) {
        if (usuarioRepository.existsByNombreUsuario(nuevoUsuario.getNombreUsuario()))
            throw new IllegalArgumentException("El nombre de usuario ya existe");
        if (usuarioRepository.existsByEmail(nuevoUsuario.getEmail()))
            throw new IllegalArgumentException("El email ya existe");

        Usuario usuario = new Usuario(
                nuevoUsuario.getNombre(),
                nuevoUsuario.getNombreUsuario(),
                nuevoUsuario.getEmail(),
                passwordEncoder.encode(nuevoUsuario.getPassword())
        );

        Set<Rol> roles = new HashSet<>();
        roles.add(rolService.getByRolNombre(RolNombre.ROLE_USER)
                .orElseThrow(() -> new RuntimeException("Error: Rol no encontrado.")));
        
        if (nuevoUsuario.getRoles().contains("admin"))
            roles.add(rolService.getByRolNombre(RolNombre.ROLE_ADMIN)
                    .orElseThrow(() -> new RuntimeException("Error: Rol no encontrado.")));

        usuario.setRoles(roles);
        usuarioRepository.save(usuario);
    }

    public JwtDto login(LoginUsuario loginUsuario) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(loginUsuario.getNombreUsuario(), loginUsuario.getPassword()));
        
        SecurityContextHolder.getContext().setAuthentication(authentication);
        String jwt = jwtProvider.generateToken(authentication);
        
        UsuarioPrincipal userDetails = (UsuarioPrincipal) authentication.getPrincipal();
        
        RefreshToken refreshToken = createRefreshToken(userDetails.getUsername());

        // CAMBIO AQUÍ: Usamos .getToken() en lugar de .getId()
        return new JwtDto(jwt, refreshToken.getToken(), userDetails.getUsername(), userDetails.getAuthorities());
    }

    public JwtDto refresh(String requestRefreshToken) {
        // Buscar en Redis por ID (que es el token mismo)
        RefreshToken token = refreshTokenRepository.findById(requestRefreshToken)
                .orElseThrow(() -> new RuntimeException("Refresh Token no encontrado o expirado"));

        // Eliminar el token usado
        refreshTokenRepository.delete(token);
        Usuario usuario = usuarioRepository.findByNombreUsuario(token.getUsername())
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado en base de datos"));
        // Generar nuevos tokens
        String tokenJwt = jwtProvider.generateTokenFromUsername(usuario.getNombreUsuario());

        RefreshToken newRefreshToken = createRefreshToken(usuario.getNombreUsuario());
        UsuarioPrincipal principal = UsuarioPrincipal.build(usuario);
        return new JwtDto(
                tokenJwt, 
                newRefreshToken.getToken(), 
                usuario.getNombreUsuario(), 
                principal.getAuthorities() // <--- AQUI YA VAN LOS ROLES
            );
    }

    private RefreshToken createRefreshToken(String username) {
        String tokenId = UUID.randomUUID().toString();
        // Conversión a segundos para Redis
        RefreshToken refreshToken = new RefreshToken(tokenId, username, refreshTokenDurationMs / 1000);
        return refreshTokenRepository.save(refreshToken);
    }
}