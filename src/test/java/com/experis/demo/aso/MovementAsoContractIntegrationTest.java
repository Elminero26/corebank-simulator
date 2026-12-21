package com.experis.demo.aso;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.experis.demo.apx.entity.AccountEntity;
import com.experis.demo.apx.entity.AccountStatus;
import com.experis.demo.apx.repository.AccountRepository;
import com.experis.demo.apx.repository.MovementRepository;
import com.experis.demo.aso.security.JwtService;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
class MovementAsoContractIntegrationTest {

	private static final String TEST_ACCOUNT_EUR = "ES5521000418450200011111";
	private static final String BLOCKED_ACCOUNT = "ES5521000418450200022222";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private AccountRepository accountRepository;

	@Autowired
	private MovementRepository movementRepository;

	@Autowired
	private JwtService jwtService;

	private String userBearerToken;

	@BeforeEach
	void setUpAccounts() {
		movementRepository.deleteAll();
		accountRepository.deleteAllById(List.of(TEST_ACCOUNT_EUR, BLOCKED_ACCOUNT));
		accountRepository.flush();

		OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
		accountRepository.save(new AccountEntity(
				TEST_ACCOUNT_EUR,
				"Cuenta Test Integracion",
				"EUR",
				new BigDecimal("1000.00"),
				AccountStatus.ACTIVE,
				now
		));
		accountRepository.save(new AccountEntity(
				BLOCKED_ACCOUNT,
				"Cuenta Bloqueada Integracion",
				"EUR",
				new BigDecimal("500.00"),
				AccountStatus.BLOCKED,
				now
		));
		userBearerToken = "Bearer " + jwtService.generateToken("user", List.of("ROLE_USER"));
	}

	@Test
	void shouldUpdateAccountBalanceAndPersistMovementsEndToEnd() throws Exception {
		String creditPayload = """
				{
				  "accountNumber": "%s",
				  "movementType": "CREDIT",
				  "amount": 250.50,
				  "currency": "EUR",
				  "operationDate": "2026-12-18",
				  "concept": "Ingreso en ventanilla",
				  "channel": "BRANCH"
				}
				""".formatted(TEST_ACCOUNT_EUR);

		MvcResult creditResult = mockMvc.perform(post("/api/v1/movements")
						.header(HttpHeaders.AUTHORIZATION, userBearerToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content(creditPayload))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.movementId", notNullValue()))
				.andExpect(jsonPath("$.valueDate").value("2026-12-18"))
				.andExpect(jsonPath("$.balanceAfter").value(1250.50))
				.andExpect(jsonPath("$.status").value("POSTED"))
				.andReturn();

		JsonNode created = objectMapper.readTree(creditResult.getResponse().getContentAsString());
		String creditId = created.get("movementId").asString();

		String debitPayload = """
				{
				  "accountNumber": "%s",
				  "movementType": "DEBIT",
				  "amount": 200.50,
				  "currency": "EUR",
				  "operationDate": "2026-12-18",
				  "concept": "Recibo luz",
				  "channel": "MOBILE"
				}
				""".formatted(TEST_ACCOUNT_EUR);

		mockMvc.perform(post("/api/v1/movements")
						.header(HttpHeaders.AUTHORIZATION, userBearerToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content(debitPayload))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.balanceAfter").value(1050.00))
				.andExpect(jsonPath("$.status").value("POSTED"));

		mockMvc.perform(get("/api/v1/accounts/{accountNumber}", TEST_ACCOUNT_EUR)
						.header(HttpHeaders.AUTHORIZATION, userBearerToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.balance").value(1050.00))
				.andExpect(jsonPath("$.currency").value("EUR"));

		mockMvc.perform(get("/api/v1/movements/{movementId}", creditId)
						.header(HttpHeaders.AUTHORIZATION, userBearerToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.movementId").value(creditId))
				.andExpect(jsonPath("$.balanceAfter").value(1250.50));

		mockMvc.perform(get("/api/v1/movements")
						.header(HttpHeaders.AUTHORIZATION, userBearerToken)
						.param("accountNumber", TEST_ACCOUNT_EUR)
						.param("movementType", "CREDIT")
						.param("status", "POSTED"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.total", greaterThanOrEqualTo(1)))
				.andExpect(jsonPath("$.data[0].movementId").value(creditId));
	}

	@Test
	void shouldRejectDebitWhenInsufficientFundsAndKeepBalanceUnchanged() throws Exception {
		String debitPayload = """
				{
				  "accountNumber": "%s",
				  "movementType": "DEBIT",
				  "amount": 1500.00,
				  "currency": "EUR",
				  "operationDate": "2026-12-18",
				  "concept": "Cargo excesivo",
				  "channel": "MOBILE"
				}
				""".formatted(TEST_ACCOUNT_EUR);

		mockMvc.perform(post("/api/v1/movements")
						.header(HttpHeaders.AUTHORIZATION, userBearerToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content(debitPayload))
				.andExpect(status().is(422))
				.andExpect(jsonPath("$.code").value("APX_INSUFFICIENT_FUNDS"))
				.andExpect(jsonPath("$.status").value(422));

		mockMvc.perform(get("/api/v1/accounts/{accountNumber}", TEST_ACCOUNT_EUR)
						.header(HttpHeaders.AUTHORIZATION, userBearerToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.balance").value(1000.00));

		mockMvc.perform(get("/api/v1/movements")
						.header(HttpHeaders.AUTHORIZATION, userBearerToken)
						.param("accountNumber", TEST_ACCOUNT_EUR))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.total").value(0));
	}

	@Test
	void shouldRejectMovementOnBlockedAccountOrWrongCurrency() throws Exception {
		String blockedPayload = """
				{
				  "accountNumber": "%s",
				  "movementType": "CREDIT",
				  "amount": 100.00,
				  "currency": "EUR",
				  "operationDate": "2026-12-18",
				  "concept": "Intento en cuenta bloqueada",
				  "channel": "WEB"
				}
				""".formatted(BLOCKED_ACCOUNT);

		mockMvc.perform(post("/api/v1/movements")
						.header(HttpHeaders.AUTHORIZATION, userBearerToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content(blockedPayload))
				.andExpect(status().is(422))
				.andExpect(jsonPath("$.code").value("APX_ACCOUNT_INACTIVE"));

		String currencyMismatchPayload = """
				{
				  "accountNumber": "%s",
				  "movementType": "CREDIT",
				  "amount": 100.00,
				  "currency": "USD",
				  "operationDate": "2026-12-18",
				  "concept": "Divisa incorrecta",
				  "channel": "WEB"
				}
				""".formatted(TEST_ACCOUNT_EUR);

		mockMvc.perform(post("/api/v1/movements")
						.header(HttpHeaders.AUTHORIZATION, userBearerToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content(currencyMismatchPayload))
				.andExpect(status().is(422))
				.andExpect(jsonPath("$.code").value("APX_CURRENCY_MISMATCH"));
	}

	@Test
	void shouldExposeOpenApiContractWithAuthMovementsAccountsAndBatchEndpoints() throws Exception {
		mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.info.title").value("Corebank Simulator - Capa ASO / APX / LRBA"))
				.andExpect(jsonPath("$.paths['/v1/auth/login'].post").exists())
				.andExpect(jsonPath("$.paths['/api/v1/movements'].post").exists())
				.andExpect(jsonPath("$.paths['/api/v1/movements'].get").exists())
				.andExpect(jsonPath("$.paths['/api/v1/movements/{movementId}'].get").exists())
				.andExpect(jsonPath("$.paths['/api/v1/accounts'].get").exists())
				.andExpect(jsonPath("$.paths['/api/v1/accounts/{accountNumber}'].get").exists())
				.andExpect(jsonPath("$.paths['/v1/accounts/{id}/transactions'].get").exists())
				.andExpect(jsonPath("$.paths['/v1/transfers'].post").exists())
				.andExpect(jsonPath("$.paths['/api/v1/batch/reconciliation/run'].post").exists())
				.andExpect(jsonPath("$.paths['/api/v1/batch/reconciliation/{jobExecutionId}'].get").exists())
				.andExpect(jsonPath("$.paths['/api/v1/batch/reconciliation/{jobExecutionId}/error-report'].get").exists())
				.andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
				.andExpect(jsonPath("$.components.schemas.CreateMovementRequest.required", containsInAnyOrder(
						"accountNumber",
						"movementType",
						"amount",
						"currency",
						"operationDate",
						"concept",
						"channel"
				)))
				.andExpect(jsonPath("$.components.schemas.MovementResponse.properties.balanceAfter").exists())
				.andExpect(jsonPath("$.components.schemas.AccountResponse").exists())
				.andExpect(jsonPath("$.components.schemas.ErrorResponse").exists());
	}

	@Test
	void shouldServeSwaggerUi() throws Exception {
		mockMvc.perform(get("/swagger-ui/index.html"))
				.andExpect(status().isOk());
	}

}
