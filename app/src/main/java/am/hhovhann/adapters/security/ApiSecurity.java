package am.hhovhann.adapters.security;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;

/** Who may call what. Everything that is not allowed here is refused. */
@Configuration
@OpenAPIDefinition(
    info = @Info(title = "Hotel and payment messages", version = "1"),
    security = @SecurityRequirement(name = ApiSecurity.KEY))
@SecurityScheme(
    name = ApiSecurity.KEY,
    type = SecuritySchemeType.APIKEY,
    in = SecuritySchemeIn.HEADER,
    paramName = ApiKeyFilter.HEADER)
class ApiSecurity {

  static final String KEY = "key";

  private static final String[] API_PAGE = {
    "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs", "/v3/api-docs/**"
  };

  @Bean
  SecurityFilterChain rules(HttpSecurity http, SecurityProperties properties, AuditLog audit) {
    return http.authorizeHttpRequests(rules -> decide(rules, properties.apiPage()))
        .addFilterBefore(new ApiKeyFilter(properties, audit), AnonymousAuthenticationFilter.class)
        .exceptionHandling(refused -> refused.authenticationEntryPoint(askForAKey()))
        .sessionManagement(
            session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        // Protects cookies. We have none, and a browser never adds our header by itself.
        .csrf(csrf -> csrf.disable())
        .logout(logout -> logout.disable())
        .build();
  }

  private static void decide(
      AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry
          rules,
      boolean apiPage) {
    for (Permission one : Permission.values()) {
      rules.requestMatchers(one.matcher()).hasAuthority(one.name());
    }
    if (apiPage) {
      rules.requestMatchers(HttpMethod.GET, API_PAGE).permitAll();
    }
    rules.requestMatchers(HttpMethod.GET, "/actuator/health/**").permitAll();
    // The server writes the answer to a refused call in a second step, after the rules.
    rules.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll();
    rules.anyRequest().denyAll();
  }

  private static AuthenticationEntryPoint askForAKey() {
    return (request, response, refused) -> {
      response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "ApiKey");
      response.sendError(HttpStatus.UNAUTHORIZED.value());
    };
  }
}
