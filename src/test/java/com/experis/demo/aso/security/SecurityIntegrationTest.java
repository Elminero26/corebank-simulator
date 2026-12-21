package com.experis.demo.aso.security;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.experis.demo.aso.exception.GlobalExceptionHandler;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("Seguridad JWT y Control de Roles (Capa ASO)")
class SecurityIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Value("${corebank.security.jwt.secret}")
	private String jwtSecret;

	@Value("${corebank.security.jwt.issuer}")
	private String jwtIssuer;

	@Test
	void shouldRejectProtectedEndpointsWith401WhenTokenIsMissing() throws Exception {
		mockMvc.perform(get("/api/v1/accounts"))
				.andExpect(status().isUnauthorized())
				.andExpect(header().string(GlobalExceptionHandler.CORRELATION_ID_HEADER, startsWith("trc-")))
				.andExpect(jsonPath("$.code").value("ASO_UNAUTHORIZED"))
				.andExpect(jsonPath("$.status").value(401))
				.andExpect(jsonPath("$.error").value("Unauthorized"))
				.andExpect(jsonPath("$.traceId", startsWith("trc-")));

		mockMvc.perform(post("/api/v1/batch/reconciliation/run"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("ASO_UNAUTHORIZED"));
	}

	@Test
	void shouldRejectInvalidAndExpiredTokensWith401() throws Exception {
		mockMvc.perform(get("/api/v1/accounts")
						.header(HttpHeaders.AUTHORIZATION, "Bearer invalid.jwt.token"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("ASO_UNAUTHORIZED"))
				.andExpect(jsonPath("$.message", containsString("inválido")));

		JwtService expiredService = new JwtService(jwtSecret, -5, jwtIssuer);
		String expiredToken = expiredService.generateToken("user", List.of("ROLE_USER"));

		mockMvc.perform(get("/api/v1/accounts")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + expiredToken))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("ASO_UNAUTHORIZED"))
				.andExpect(jsonPath("$.message", containsString("expirado")));
	}

	@Test
	void shouldReturn401WhenLoginCredentialsAreInvalid() throws Exception {
		String badLogin = """
				{ "username": "user", "password": "wrong-password" }
				""";

		mockMvc.perform(post("/v1/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(badLogin))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("ASO_INVALID_CREDENTIALS"))
				.andExpect(jsonPath("$.status").value(401));
	}

	@Test
	void shouldAllowRoleUserOnMovementsAndAccountsButForbidBatchWith403() throws Exception {
		String userToken = loginAndExtractToken("user", "user123");

		mockMvc.perform(get("/api/v1/accounts")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.total").isNumber());

		mockMvc.perform(get("/api/v1/movements")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
				.andExpect(status().isOk());

		mockMvc.perform(post("/api/v1/batch/reconciliation/run")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
				.andExpect(status().isForbidden())
				.andExpect(header().string(GlobalExceptionHandler.CORRELATION_ID_HEADER, startsWith("trc-")))
				.andExpect(jsonPath("$.code").value("ASO_FORBIDDEN"))
				.andExpect(jsonPath("$.status").value(403))
				.andExpect(jsonPath("$.error").value("Forbidden"))
				.andExpect(jsonPath("$.traceId", startsWith("trc-")));
	}

	@Test
	void shouldAllowRoleAdminToRunBatchAndInspectResults() throws Exception {
		String adminToken = loginAndExtractToken("admin", "admin123");

		mockMvc.perform(post("/api/v1/batch/reconciliation/run")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("COMPLETED"))
				.andExpect(jsonPath("$.jobExecutionId").isNumber());
	}

	@Test
	void shouldReturnTokenMetadataOnSuccessfulLogin() throws Exception {
		String loginPayload = """
				{ "username": "admin", "password": "admin123" }
				""";

		mockMvc.perform(post("/v1/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(loginPayload))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.accessToken", notNullValue()))
				.andExpect(jsonPath("$.tokenType").value("Bearer"))
				.andExpect(jsonPath("$.expiresIn").value(3600))
				.andExpect(jsonPath("$.username").value("admin"))
				.andExpect(jsonPath("$.roles", containsInAnyOrder("ROLE_ADMIN", "ROLE_USER")));
	}

	private String loginAndExtractToken(String username, String password) throws Exception {
		String payload = """
				{ "username": "%s", "password": "%s" }
				""".formatted(username, password);

		MvcResult result = mockMvc.perform(post("/v1/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isOk())
				.andReturn();

		return objectMapper.readTree(result.getResponse().getContentAsString())
				.get("accessToken")
				.asString();
	}

}
