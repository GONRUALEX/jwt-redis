package com.example.crud.security.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.redis.core.RedisHash;
import org.springframework.data.redis.core.TimeToLive;
import org.springframework.data.redis.core.index.Indexed;

import java.io.Serializable;

@RedisHash("refresh_tokens")
public class RefreshToken implements Serializable {

    // En Redis, el ID es el propio Token (String), no un Long
    @Id
    private String token;

    // Guardamos el nombre de usuario para saber de quién es
    // @Indexed nos permite buscar por username: findByUsername
    @Indexed
    private String username;

    // El tiempo de vida en SEGUNDOS
    @TimeToLive
    private long expiration;

    public RefreshToken() {
    }

    public RefreshToken(String token, String username, long expiration) {
        this.token = token;
        this.username = username;
        this.expiration = expiration;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public long getExpiration() {
        return expiration;
    }

    public void setExpiration(long expiration) {
        this.expiration = expiration;
    }
}