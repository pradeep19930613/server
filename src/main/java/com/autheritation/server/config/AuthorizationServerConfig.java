package com.autheritation.server.config;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.authorization.JdbcOAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.client.JdbcRegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.config.annotation.web.configurers.OAuth2AuthorizationServerConfigurer;
import org.springframework.security.oauth2.server.authorization.settings.AuthorizationServerSettings;
import org.springframework.security.provisioning.JdbcUserDetailsManager;
import org.springframework.security.provisioning.UserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

import javax.sql.DataSource;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPublicKey;
import java.sql.SQLException;
import java.util.UUID;

@Configuration
public class AuthorizationServerConfig {


    // -------- Password Encoder --------
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // -------- Users (H2 JDBC) --------
    @Bean
    @DependsOn({"dataSourceInitializer", "dataSourceScriptDatabaseInitializer"})
    public UserDetailsManager users(DataSource dataSource, PasswordEncoder passwordEncoder) throws SQLException {

        System.out.println("123456789");
        JdbcUserDetailsManager users = new JdbcUserDetailsManager(dataSource);

        if (!users.userExists("user")) {
            System.out.println("123456");
            users.createUser(User.withUsername("user")
                    .password(passwordEncoder.encode("password"))
                    .roles("USER")
                    .build());
        }
        System.out.println(users.userExists("user"));
        System.out.println(dataSource.getConnection().getMetaData());
        return users;
    }

    //    @Bean
//    @DependsOn({"dataSourceInitializer","dataSourceScriptDatabaseInitializer"})
//    public RegisteredClientRepository testClients(DataSource dataSource, PasswordEncoder passwordEncoder) {
//        JdbcRegisteredClientRepository repository = new JdbcRegisteredClientRepository(new JdbcTemplate(dataSource));
//
//        // Add a demo client
//        if (repository.findByClientId("demo-client") == null) {
//            RegisteredClient client = RegisteredClient.withId(UUID.randomUUID().toString())
//                    .clientId("demo-client")
//                    .clientSecret(passwordEncoder.encode("secret"))
//                    .scope("read")
//                    .scope("write")
//                    .authorizationGrantType(org.springframework.security.oauth2.core.AuthorizationGrantType.AUTHORIZATION_CODE)
//                    .authorizationGrantType(org.springframework.security.oauth2.core.AuthorizationGrantType.REFRESH_TOKEN)
//                    .authorizationGrantType(org.springframework.security.oauth2.core.AuthorizationGrantType.CLIENT_CREDENTIALS)
//                    .redirectUri("http://127.0.0.1:8080/login/oauth2/code/demo-client")
//                    .build();
//            repository.save(client);
//        }
//
//        System.out.println("Test client 'demo-client' added");
//        return repository;
//    }
    // -------- Registered Clients --------
    @Bean
    @DependsOn("dataSourceInitializer")
    public RegisteredClientRepository registeredClientRepository(DataSource dataSource, PasswordEncoder passwordEncoder) {
        JdbcOperations jdbcOperations = new JdbcTemplate(dataSource);
        JdbcRegisteredClientRepository repository = new JdbcRegisteredClientRepository(jdbcOperations);

        if (repository.findByClientId("demo-client") == null) {
            RegisteredClient client = RegisteredClient.withId(UUID.randomUUID().toString())
                    .clientId("demo-client")
                    .clientSecret(passwordEncoder.encode("secret"))
                    .scope("read")
                    .scope("write")
                    .authorizationGrantType(org.springframework.security.oauth2.core.AuthorizationGrantType.AUTHORIZATION_CODE)
                    .authorizationGrantType(org.springframework.security.oauth2.core.AuthorizationGrantType.REFRESH_TOKEN)
                    .authorizationGrantType(org.springframework.security.oauth2.core.AuthorizationGrantType.CLIENT_CREDENTIALS)
                    .redirectUri("http://127.0.0.1:8080/login/oauth2/code/demo-client")
                    .build();
            repository.save(client);
        }
        return repository;
    }

    // -------- Authorization Service --------
    @Bean
    public OAuth2AuthorizationService authorizationService(DataSource dataSource, RegisteredClientRepository registeredClientRepository) {
        JdbcOperations jdbcOperations = new JdbcTemplate(dataSource);
        return new JdbcOAuth2AuthorizationService(jdbcOperations, registeredClientRepository);
    }

    // -------- Authorization Server Settings --------
    @Bean
    public AuthorizationServerSettings authorizationServerSettings() {
        return AuthorizationServerSettings.builder()
                .issuer("http://localhost:9000")
                .build();
    }

    // -------- JWK Source for JWT --------
    @Bean
    public JWKSource<SecurityContext> jwkSource() {
        KeyPair keyPair = generateRsaKey();
        RSAKey rsaKey = new RSAKey.Builder((RSAPublicKey) keyPair.getPublic())
                .privateKey(keyPair.getPrivate())
                .keyID(UUID.randomUUID().toString())
                .build();
        return new ImmutableJWKSet<>(new JWKSet(rsaKey));
    }

    // -------- JwtDecoder --------
    @Bean
    public JwtDecoder jwtDecoder(JWKSource<SecurityContext> jwkSource) {
        return org.springframework.security.oauth2.server.authorization.config.annotation.web.configuration.OAuth2AuthorizationServerConfiguration.jwtDecoder(jwkSource);
    }

    // -------- Authorization Server Security Filter Chain --------

    // H2 Console & general app security
    @Bean
    @Order(1)
    public SecurityFilterChain h2ConsoleSecurityFilterChain(HttpSecurity http) throws Exception {
        http
                .securityMatcher("/h2-console/**")                            // H2 console only
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll()) // allow all
                .csrf(csrf -> csrf.ignoringRequestMatchers("/h2-console/**")) // disable CSRF for H2
                .headers(headers -> headers.frameOptions(frameOptions -> frameOptions.sameOrigin())); // allow iframe

        return http.build();
    }

    // OAuth2 server endpoints
    // OAuth2 Authorization Server + Discovery endpoints

    @Bean
    @Order(2)
    public SecurityFilterChain authorizationServerSecurityFilterChain(HttpSecurity http) throws Exception {
        OAuth2AuthorizationServerConfigurer authorizationServer = new OAuth2AuthorizationServerConfigurer();

        // New way to apply the configurer (no deprecated apply())
        http.securityMatcher(authorizationServer.getEndpointsMatcher())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/.well-known/**", "/oauth2/jwks").permitAll() // Public endpoints
                        .anyRequest().authenticated()
                )
                .csrf(csrf -> csrf.ignoringRequestMatchers("/oauth2/**", "/.well-known/**"))
                .formLogin(Customizer.withDefaults())
                .with(authorizationServer, config -> {
                    config
                            .oidc(Customizer.withDefaults()); // Enables OpenID Connect discovery (.well-known)
                });

        return http.build();
    }


    // Default app security (everything else)
    @Bean
    @Order(3)
    public SecurityFilterChain applicationSecurityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/h2-console/**",
                                "/.well-known/**",
                                "/oauth2/**"
                        ).permitAll()
                        .anyRequest().authenticated()
                )
                .csrf(csrf -> csrf.ignoringRequestMatchers("/h2-console/**"))
                .formLogin(Customizer.withDefaults())
                .headers(headers -> headers.frameOptions(frameOptions -> frameOptions.sameOrigin()));

        return http.build();
    }

    // -------- Helper: Generate RSA Key --------
    private KeyPair generateRsaKey() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }
}
