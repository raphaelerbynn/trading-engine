package org.example.config;

import org.example.security.AuthenticationFilter;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayRoutesConfig {

    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder, 
                                          AuthenticationFilter authFilter) {
        return builder.routes()
            .route("auth-service", r -> r
                .path("/auth/**")
                .uri("no://op"))  
            
            .route("health-check", r -> r
                .path("/health")
                .uri("no://op")) 
            
            .route("user-service-protected", r -> r
                .path("/users/**", "/holdings/**", "/portfolios/**")
                .filters(f -> f.filter(authFilter.apply(new AuthenticationFilter.Config())))
                .uri("http://user-service:8080"))

            .route("exchange-public", r -> r
                .path("/exchanges/*")             
                .and()
                .predicate(p -> !p.getRequest().getURI().getPath().equals("/exchanges"))
                .uri("http://user-service:8080"))

             .route("market-data-service-protected", r -> r
                .path("/exchanges", "/exchange-products/**", "/orderbook/**")
                .filters(f -> f.filter(authFilter.apply(new AuthenticationFilter.Config())))
                .uri("http://market-data-service:8080"))

             .route("market-data-service-protected", r -> r
                .path("/orders/**")
                .filters(f -> f.filter(authFilter.apply(new AuthenticationFilter.Config())))
                .uri("http://order-processing-service:8080"))
            .build();
    }
}
