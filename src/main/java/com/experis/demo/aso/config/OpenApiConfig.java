package com.experis.demo.aso.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

	@Bean
	public OpenAPI corebankAsoOpenApi() {
		return new OpenAPI()
				.info(new Info()
						.title("Corebank Simulator - Capa ASO / APX / LRBA")
						.version("1.0.0")
						.description("API Corebank: Contrato REST (Capa ASO), lógica de negocio y persistencia (Capa APX) y Job de conciliación por chunks (Capa LRBA Batch).")
						.contact(new Contact()
								.name("Corebank Architecture Team")
								.email("corebank-aso@experis.demo")))
				.servers(List.of(
						new Server()
								.url("http://localhost:8080")
								.description("Servidor local de desarrollo")));
	}

}
