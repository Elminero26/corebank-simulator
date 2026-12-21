package com.experis.demo.aso.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

	public static final String BEARER_SCHEME_NAME = "bearerAuth";

	@Bean
	public OpenAPI corebankAsoOpenApi() {
		return new OpenAPI()
				.info(new Info()
						.title("Corebank Simulator - Capa ASO / APX / LRBA")
						.version("1.0.0")
						.description("API Corebank segura con JWT: Contrato REST (Capa ASO), lógica de negocio y persistencia (Capa APX) y Job de conciliación por chunks (Capa LRBA Batch).")
						.contact(new Contact()
								.name("Corebank Architecture Team")
								.email("corebank-aso@experis.demo")))
				.servers(List.of(
						new Server()
								.url("http://localhost:8080")
								.description("Servidor local de desarrollo")))
				.addSecurityItem(new SecurityRequirement().addList(BEARER_SCHEME_NAME))
				.components(new Components()
						.addSecuritySchemes(BEARER_SCHEME_NAME, new SecurityScheme()
								.name(BEARER_SCHEME_NAME)
								.type(SecurityScheme.Type.HTTP)
								.scheme("bearer")
								.bearerFormat("JWT")
								.description("Introduzca el accessToken obtenido en POST /v1/auth/login")));
	}

}
