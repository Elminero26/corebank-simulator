package com.experis.demo.aso;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
class MovementAsoContractIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Test
	void shouldCreateAndRetrieveMovementEndToEnd() throws Exception {
		String payload = """
				{
				  "accountNumber": "ES7921000813610123456789",
				  "movementType": "CREDIT",
				  "amount": 500.00,
				  "currency": "EUR",
				  "operationDate": "2026-12-18",
				  "concept": "Ingreso en ventanilla",
				  "channel": "BRANCH"
				}
				""";

		MvcResult createResult = mockMvc.perform(post("/api/v1/movements")
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.movementId", notNullValue()))
				.andExpect(jsonPath("$.valueDate").value("2026-12-18"))
				.andExpect(jsonPath("$.status").value("PENDING"))
				.andReturn();

		JsonNode created = objectMapper.readTree(createResult.getResponse().getContentAsString());
		String movementId = created.get("movementId").asString();

		mockMvc.perform(get("/api/v1/movements/{movementId}", movementId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.movementId").value(movementId))
				.andExpect(jsonPath("$.accountNumber").value("ES7921000813610123456789"))
				.andExpect(jsonPath("$.concept").value("Ingreso en ventanilla"));

		mockMvc.perform(get("/api/v1/movements")
						.param("accountNumber", "ES7921000813610123456789")
						.param("movementType", "CREDIT"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.total", greaterThanOrEqualTo(1)))
				.andExpect(jsonPath("$.data[0].movementId").value(movementId));
	}

	@Test
	void shouldExposeOpenApiContractWithEndpointsAndRequiredFields() throws Exception {
		mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.info.title").value("Corebank Simulator - Capa ASO (Movimientos)"))
				.andExpect(jsonPath("$.paths['/api/v1/movements'].post").exists())
				.andExpect(jsonPath("$.paths['/api/v1/movements'].get").exists())
				.andExpect(jsonPath("$.paths['/api/v1/movements/{movementId}'].get").exists())
				.andExpect(jsonPath("$.components.schemas.CreateMovementRequest.required", containsInAnyOrder(
						"accountNumber",
						"movementType",
						"amount",
						"currency",
						"operationDate",
						"concept",
						"channel"
				)))
				.andExpect(jsonPath("$.components.schemas.MovementResponse").exists())
				.andExpect(jsonPath("$.components.schemas.MovementListResponse").exists())
				.andExpect(jsonPath("$.components.schemas.ErrorResponse").exists());
	}

	@Test
	void shouldServeSwaggerUi() throws Exception {
		mockMvc.perform(get("/swagger-ui/index.html"))
				.andExpect(status().isOk());
	}

}
