package de.geckosoft.geckoshoppinglistserver.security;

import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JwtConfig {
    @Bean
    public JwtService jwtService(@Value("${GECKO_SHOPPING_LIST_JWT_SECRET}") String encodedSecret) {
        byte[] keyBytes = Decoders.BASE64.decode(encodedSecret);
        return new JwtService(Keys.hmacShaKeyFor(keyBytes));
    }
}
