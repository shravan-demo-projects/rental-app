//package com.rental.config;
//
//import io.swagger.v3.oas.models.Components;
//import io.swagger.v3.oas.models.OpenAPI;
//import io.swagger.v3.oas.models.info.Info;
//import io.swagger.v3.oas.models.security.SecurityRequirement;
//import io.swagger.v3.oas.models.security.SecurityScheme;
//import io.swagger.v3.oas.models.servers.Server;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//
//import java.util.List;
//
//@Configuration
//public class SwaggerConfig {
//
//    @Bean
//    OpenAPI customOpenAPI() {
//        return new OpenAPI()
//            .info(new Info()
//                .title("Rental API")
//                .version("1.0.0")
//                .description("API documentation for Rental app"))
//            .servers(List.of(
//                new Server()
//                    .url("http://localhost:8080")
//                    .description("Local Server"),
//                new Server()
//                    .url("https://rental-backend.arnsofttech.com")
//                    .description("Production Server")
//            ))
//            .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
//            .components(new Components()
//                .addSecuritySchemes("bearerAuth",
//                    new SecurityScheme()
//                        .name("Authorization")
//                        .type(SecurityScheme.Type.HTTP)
//                        .scheme("bearer")
//                        .bearerFormat("JWT")));
//    }
//}


package com.rental.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class SwaggerConfig {

    @Bean
    OpenAPI customOpenAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("Rental API")
                .version("1.0.0")
                .description("API documentation for Rental app"))
            .servers(List.of(
                new Server()
                    .url("http://localhost:8080")
                    .description("Local Server"),
                new Server()
                    .url("https://rental-backend.arnsofttech.com")
                    .description("Production Server"),
                new Server()
                    .url("https://rental-prod-backend.arnsofttech.com")
                    .description("Production Server 2")
            ))
            .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
            .components(new Components()
                .addSecuritySchemes("bearerAuth",
                    new SecurityScheme()
                        .name("Authorization")
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")));
    }
}
