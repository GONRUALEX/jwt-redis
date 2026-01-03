package com.example.crud.security.repository;

import com.example.crud.security.entity.RefreshToken;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RefreshTokenRepository extends CrudRepository<RefreshToken, String> {
    // Gracias a @Indexed en la entidad, esto funciona en Redis
    Optional<RefreshToken> findByUsername(String username);
}