package com.medichannel.api.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Value("${server.port:8095}")
    private String serverPort;

    @Bean
    public OpenAPI medichannelOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("MediChannel API")
                        .description("REST API for MediChannel clinic channeling and appointment management.")
                        .version("0.0.1")
                        .contact(new Contact()
                                .name("MediChannel Team")))
                .servers(List.of(
                        new Server()
                                .url("http://localhost:" + serverPort)
                                .description("Local development server")
                ));
    }
}
