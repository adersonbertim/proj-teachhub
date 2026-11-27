package teachhub.com.TeachHub.core;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import teachhub.com.TeachHub.config.SecurityFilter;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;

import java.util.Arrays;


@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Autowired
    private SecurityFilter securityFilter;

    @Bean
    public CorsConfigurationSource cors() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(Arrays.asList("http://localhost:4200"));
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(Arrays.asList("Authorization", "Content-Type"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        return http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> cors.configurationSource(cors()))
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
                .accessDeniedHandler((request, response, erro) -> {
                            response.setStatus(HttpStatus.FORBIDDEN.value());
                            response.setContentType("application/json;charset=UTF-8");
                            response.getWriter().write("{\"status\":\"error\",\"message\":\"Você não tem permissão para fazer isso.\",\"data\":null}");}))
                    .authorizeHttpRequests(req -> {
                    req.requestMatchers(HttpMethod.POST, "/auth/login").permitAll();
                    req.requestMatchers(HttpMethod.POST, "/auth/register").permitAll();
                    req.requestMatchers(HttpMethod.POST, "/auth/google").permitAll();
                    req.requestMatchers(HttpMethod.POST, "/auth/esqueci-senha").permitAll();
                    req.requestMatchers(HttpMethod.POST, "/auth/redefinir-senha").permitAll();
                    req.requestMatchers("/error").permitAll();
                    req.requestMatchers("/admin/**", "/usuarios", "/usuarios/**").hasRole("ADMINISTRADOR");
                    req.requestMatchers("/curso/meus", "/curso/meus/**").authenticated();
                    req.requestMatchers("/curso/admin/**").hasRole("ADMINISTRADOR");
                    req.requestMatchers(HttpMethod.POST, "/curso/**").hasRole("ADMINISTRADOR");
                    req.requestMatchers(HttpMethod.DELETE, "/curso/**").hasRole("ADMINISTRADOR");
                    req.requestMatchers(HttpMethod.GET, "/curso/**").permitAll();

                    req.requestMatchers("/ia/**").authenticated();

                    req.requestMatchers(HttpMethod.GET, "/feed/listar-feed").permitAll();
                    req.requestMatchers(HttpMethod.GET, "/feed/postagens/*").permitAll();
                    req.requestMatchers(HttpMethod.GET, "/feed/minhas").authenticated();
                    req.requestMatchers(HttpMethod.POST, "/feed/criar").authenticated();
                    req.requestMatchers(HttpMethod.DELETE, "/feed/postagens/*").authenticated();
                    req.requestMatchers(HttpMethod.PUT, "/feed/postagens/*").authenticated();
                    req.requestMatchers(HttpMethod.GET, "/feed/em-alta").permitAll();
                    req.requestMatchers(HttpMethod.GET, "/feed/buscar").permitAll();
                    req.requestMatchers(HttpMethod.GET, "/feed/postagens/*/relacionadas").permitAll();
                    req.requestMatchers(HttpMethod.GET, "/comentarios/postagem/*").permitAll();
                    req.requestMatchers(HttpMethod.GET, "/likes/postagem/*").permitAll();
                    req.requestMatchers(HttpMethod.GET, "/perfil/me").authenticated();
                    req.requestMatchers(HttpMethod.GET, "/perfil/*").permitAll();
                    req.requestMatchers("/favoritos/**").authenticated();

                    req.requestMatchers(HttpMethod.GET, "/uploads/**").permitAll();

                    req.anyRequest().authenticated();
                })
                .addFilterBefore(securityFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuracao) throws Exception {
        return configuracao.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
