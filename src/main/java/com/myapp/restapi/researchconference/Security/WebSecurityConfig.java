
package com.myapp.restapi.researchconference.Security;

import com.myapp.restapi.researchconference.Filter.JwtRequestFilter;
import com.myapp.restapi.researchconference.Restservice.Impl.MyUserDetails;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;
@Configuration
@EnableWebSecurity
public class WebSecurityConfig {

    MyUserDetails userRestService;
    JwtRequestFilter jwtRequestFilter;

    @Autowired
    public WebSecurityConfig(MyUserDetails userRestService, JwtRequestFilter jwtRequestFilter) {
        this.userRestService = userRestService;
        this.jwtRequestFilter = jwtRequestFilter;
    }

    private static final String[] SWAGGER_PATHS = {"/swagger-ui.html", "/v3/api-docs/**", "/swagger-ui/**", "/webjars/swagger-ui/**"};

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity httpSecurity) throws Exception {
        // Paths need a leading "/", and several roles need hasAnyAuthority(...):
        // hasAuthority("A, B") means one role literally named "A, B".
        // The @PreAuthorize annotations on controllers are NOT active (no @EnableMethodSecurity),
        // so every role rule must be here.
        httpSecurity.authorizeHttpRequests((request) ->
                        request.requestMatchers("/api/auth/**").permitAll()
                                .requestMatchers("/", "/error").permitAll()
                                .requestMatchers(SWAGGER_PATHS).permitAll()
                                // Everything in UserRest is admin-only (it was meant to be via @PreAuthorize)
                                .requestMatchers("/api/users/**", "/api/TotalUsers", "/api/reset/password").hasAuthority("ADMIN")
                                // Any logged-in user may read roles; only admins may change them
                                .requestMatchers(HttpMethod.GET, "/api/roles/**").authenticated()
                                .requestMatchers("/api/roles/**").hasAuthority("ADMIN")
                                // Only the conference chair closes bidding and accepts/rejects papers
                                .requestMatchers("/api/publish/**").hasAuthority("CONFERENCE")
                                // Specific paper rules must stay above the general "/api/papers/**" rule
                                .requestMatchers(HttpMethod.PUT, "/api/papers/**").hasAuthority("AUTHOR")
                                .requestMatchers(HttpMethod.GET, "/api/papers/*/review").hasAuthority("CONFERENCE")
                                .requestMatchers("/api/papers/**").hasAnyAuthority("AUTHOR", "REVIEWER", "CONFERENCE")
                                // Only the conference chair allocates bids
                                .requestMatchers(HttpMethod.PATCH, "/api/bids/accept/**", "/api/bids/reject/**", "/api/bids/cancel/**").hasAuthority("CONFERENCE")
                                .requestMatchers("/api/bids/**").hasAnyAuthority("REVIEWER", "CONFERENCE")
                                // Only reviewers write reviews; only the conference chair reads a paper's reviews here
                                .requestMatchers(HttpMethod.POST, "/api/reviews").hasAuthority("REVIEWER")
                                .requestMatchers(HttpMethod.PUT, "/api/reviews").hasAuthority("REVIEWER")
                                .requestMatchers("/api/reviews/ready/**").hasAuthority("CONFERENCE")
                                .requestMatchers("/api/reviews/**").hasAnyAuthority("AUTHOR", "REVIEWER", "CONFERENCE")
                                .requestMatchers("/api/blacklist/**").hasAuthority("REVIEWER")
                                .anyRequest().authenticated())
                .cors().configurationSource(corsConfigurationSource())
                .and()
                .csrf().disable()
                .sessionManagement().sessionCreationPolicy(SessionCreationPolicy.STATELESS)
        ;
        httpSecurity.addFilterBefore(jwtRequestFilter, UsernamePasswordAuthenticationFilter.class);
        return httpSecurity.build();
    }

//    @Bean
//    SecurityFilterChain securityFilterChain(HttpSecurity httpSecurity) throws Exception {
//        httpSecurity.authorizeHttpRequests((request) ->
//                        request.requestMatchers("/**").authenticated())
//                .cors().configurationSource(corsConfigurationSource())
//                .and()
//                .csrf().disable()
//                .formLogin()
//                .loginProcessingUrl("/processLogin")
//        ;
//        return httpSecurity.build();
//    }

//    @Bean
//    AuthenticationManager authenticationManager(){
//        DaoAuthenticationProvider authenticationProvider = new DaoAuthenticationProvider();
//        authenticationProvider.setUserDetailsService(userRestService);
//        authenticationProvider.setPasswordEncoder(bCryptPasswordEncoder);
//
//        return new ProviderManager(authenticationProvider);
//    }

    @Bean
    AuthenticationManager authenticationManager(AuthenticationConfiguration authenticationConfiguration) throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of("*"));
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "PATCH"));
        configuration.setAllowedHeaders(Arrays.asList("Content-Type", "Authorization", "Content-Disposition", "Access-Control-Expose-Headers"));
        configuration.setExposedHeaders(Arrays.asList("Content-Disposition"));
        configuration.addAllowedOrigin("*");

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}