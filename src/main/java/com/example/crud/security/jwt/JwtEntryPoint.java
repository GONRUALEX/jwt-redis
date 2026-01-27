	package com.example.crud.security.jwt;
	
	import java.io.IOException;
	
	import org.slf4j.Logger;
	import org.slf4j.LoggerFactory;
	import org.springframework.security.core.AuthenticationException;
	import org.springframework.security.web.AuthenticationEntryPoint;
	import org.springframework.stereotype.Component;
	
	import jakarta.servlet.ServletException;
	import jakarta.servlet.http.HttpServletRequest;
	import jakarta.servlet.http.HttpServletResponse;
	
	@Component
	public class JwtEntryPoint implements AuthenticationEntryPoint {
	
		private final static Logger loggerInfo =  LoggerFactory.getLogger(JwtEntryPoint.class);
		@Override
		public void commence(HttpServletRequest request, HttpServletResponse response,
				AuthenticationException authException) throws IOException, ServletException {
			loggerInfo.error("Falló la autenticación. Error: {}", authException.getMessage());  
			response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "NO AUTORIZADO");
		}
	
	}
