package com.example.crud.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.example.crud.security.jwt.JwtEntryPoint;
import com.example.crud.security.jwt.JwtTokenFilter;
import com.example.crud.security.service.UserDetailsServiceImpl;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class MainSecurity {

	@Autowired
	UserDetailsServiceImpl userDetailsService;
	
	@Autowired
	JwtEntryPoint jwtEntryPoint;
	
	@Bean
	public JwtTokenFilter jwtTokenFilter() {
		return new JwtTokenFilter();
	}
	
	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}
	
	 @Bean
	    public AuthenticationManager authenticationManager(AuthenticationConfiguration authenticationConfiguration) throws Exception {
	        return authenticationConfiguration.getAuthenticationManager();
	    }
	 @Bean
	    public DaoAuthenticationProvider authenticationProvider() {
		 DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider(userDetailsService);
	        authProvider.setPasswordEncoder(passwordEncoder());
	        return authProvider;
	    }
	 
	 @Bean
	    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
	        http
	            .csrf(csrf -> csrf.disable()) // Deshabilitar CSRF (común en APIs REST)
	            .cors(Customizer.withDefaults()) // Configuración CORS por defecto
	            
	            // Gestión de sesiones STATELESS (Sin estado)
	            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
	            
	            // Manejo de excepciones (401 Unauthorized)
	            .exceptionHandling(exception -> exception.authenticationEntryPoint(jwtEntryPoint))
	            
	            // Configuración de rutas
	            .authorizeHttpRequests(auth -> auth
	                .requestMatchers("/auth/**").permitAll() // 'antMatchers' ahora es 'requestMatchers'
	                .anyRequest().authenticated()
	            );

	        // Conectar el proveedor de autenticación
	        http.authenticationProvider(authenticationProvider());

	        // Añadir tu filtro JWT antes del filtro de autenticación estándar
	        http.addFilterBefore(jwtTokenFilter(), UsernamePasswordAuthenticationFilter.class);

	        return http.build();
	    }
	 
	 
	 
	 
	 
}
