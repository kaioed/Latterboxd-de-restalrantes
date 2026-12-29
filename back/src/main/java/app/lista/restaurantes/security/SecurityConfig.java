package app.lista.restaurantes.security;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Regras de acesso da API.
 * O OAuth2 Resource Server lê o cabeçalho "Authorization: Bearer <token>",
 * confere a assinatura e a validade com o JwtDecoder, e identifica o usuário.
 */
@Configuration
@RequiredArgsConstructor
public class SecurityConfig {

    private final JsonAuthErrorHandler authErrorHandler;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // API sem sessão nem cookies: o CSRF não se aplica (o token vai no cabeçalho)
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // Públicas: login/registro, leitura de restaurantes e perfis, documentação
                        .requestMatchers(HttpMethod.POST, "/auth/registro", "/auth/login",
                                "/auth/esqueci-senha", "/auth/redefinir-senha").permitAll()
                        // A lista de todas as pessoas só para quem está logado (vem antes da regra pública abaixo)
                        .requestMatchers(HttpMethod.GET, "/usuarios/todos").authenticated()
                        .requestMatchers(HttpMethod.GET, "/restaurantes/**", "/usuarios/**", "/avaliacoes/fotos/**").permitAll()
                        // Só o administrador
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/restaurantes/**").hasRole("ADMIN")
                        // Cadastrar restaurante: só o admin (usuários adicionam os existentes à lista)
                        .requestMatchers(HttpMethod.POST, "/restaurantes").hasRole("ADMIN")
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**", "/error").permitAll()
                        // Usado pelo Render para saber se a API está de pé (responde só {"status":"UP"})
                        .requestMatchers(HttpMethod.GET, "/actuator/health").permitAll()
                        // Todo o resto exige token válido
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(papelDoToken()))
                        .authenticationEntryPoint(authErrorHandler))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(authErrorHandler)
                        .accessDeniedHandler(authErrorHandler));
        return http.build();
    }

    /**
     * Lê a claim "papel" do token ("ADMIN") e vira a permissão ROLE_ADMIN,
     * que é o que o hasRole("ADMIN") acima confere.
     */
    private JwtAuthenticationConverter papelDoToken() {
        JwtGrantedAuthoritiesConverter papeis = new JwtGrantedAuthoritiesConverter();
        papeis.setAuthoritiesClaimName("papel");
        papeis.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter conversor = new JwtAuthenticationConverter();
        conversor.setJwtGrantedAuthoritiesConverter(papeis);
        return conversor;
    }

    /** BCrypt: hash lento de propósito e com "sal" aleatório, o que dificulta quebrar senhas vazadas. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
