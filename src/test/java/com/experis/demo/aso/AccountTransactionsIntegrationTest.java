package com.experis.demo.aso;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.experis.demo.apx.entity.AccountEntity;
import com.experis.demo.apx.entity.AccountStatus;
import com.experis.demo.apx.entity.MovementEntity;
import com.experis.demo.apx.repository.AccountRepository;
import com.experis.demo.apx.repository.MovementRepository;
import com.experis.demo.aso.dto.MovementStatus;
import com.experis.demo.aso.dto.MovementType;
import com.experis.demo.aso.security.JwtService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("GET /v1/accounts/{id}/transactions - Filtros avanzados, paginación y CORS")
class AccountTransactionsIntegrationTest {

	private static final String ACCOUNT_ID = "ES8821000418450200077777";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private AccountRepository accountRepository;

	@Autowired
	private MovementRepository movementRepository;

	@Autowired
	private JwtService jwtService;

	private String userToken;

	@BeforeEach
	void setUpData() {
		movementRepository.deleteAll();
		accountRepository.deleteAllById(List.of(ACCOUNT_ID));
		accountRepository.flush();

		OffsetDateTime now = OffsetDateTime.of(2026, 12, 21, 10, 0, 0, 0, ZoneOffset.UTC);
		AccountEntity account = accountRepository.saveAndFlush(new AccountEntity(
				ACCOUNT_ID,
				"Titular Transacciones",
				"EUR",
				new BigDecimal("1500.00"),
				AccountStatus.ACTIVE,
				now
		));

		movementRepository.saveAllAndFlush(List.of(
				tx("MOV-TX-1", account, MovementType.CREDIT, "80.00", LocalDate.of(2026, 12, 1), now.minusDays(10)),
				tx("MOV-TX-2", account, MovementType.CREDIT, "200.00", LocalDate.of(2026, 12, 10), now.minusDays(5)),
				tx("MOV-TX-3", account, MovementType.CREDIT, "500.00", LocalDate.of(2026, 12, 15), now.minusDays(3)),
				tx("MOV-TX-4", account, MovementType.CREDIT, "350.00", LocalDate.of(2026, 12, 18), now.minusDays(2)),
				tx("MOV-TX-5", account, MovementType.DEBIT, "120.00", LocalDate.of(2026, 12, 19), now.minusDays(1)),
				tx("MOV-TX-6", account, MovementType.DEBIT, "40.00", LocalDate.of(2026, 12, 20), now)
		));

		userToken = "Bearer " + jwtService.generateToken("user", List.of("ROLE_USER"));
	}

	@Test
	void shouldFilterByDateRangeIngresoMinAmountAndPaginate() throws Exception {
		// Página 0 (size=2, sort=amount,desc): de 2026-12-05 a 2026-12-20, INGRESO, minAmount=100 -> TX-3 (500), TX-4 (350), TX-2 (200)
		mockMvc.perform(get("/v1/accounts/{id}/transactions", ACCOUNT_ID)
						.header(HttpHeaders.AUTHORIZATION, userToken)
						.param("from", "2026-12-05")
						.param("to", "2026-12-20")
						.param("type", "INGRESO")
						.param("minAmount", "100.00")
						.param("page", "0")
						.param("size", "2")
						.param("sort", "amount,desc"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data", hasSize(2)))
				.andExpect(jsonPath("$.data[0].movementId").value("MOV-TX-3"))
				.andExpect(jsonPath("$.data[1].movementId").value("MOV-TX-4"))
				.andExpect(jsonPath("$.pagination.page").value(0))
				.andExpect(jsonPath("$.pagination.size").value(2))
				.andExpect(jsonPath("$.pagination.totalElements").value(3))
				.andExpect(jsonPath("$.pagination.totalPages").value(2))
				.andExpect(jsonPath("$.pagination.first").value(true))
				.andExpect(jsonPath("$.pagination.last").value(false))
				.andExpect(jsonPath("$.pagination.hasNext").value(true))
				.andExpect(jsonPath("$.pagination.hasPrevious").value(false));

		// Página 1 -> TX-2 (200)
		mockMvc.perform(get("/v1/accounts/{id}/transactions", ACCOUNT_ID)
						.header(HttpHeaders.AUTHORIZATION, userToken)
						.param("from", "2026-12-05")
						.param("to", "2026-12-20")
						.param("type", "INGRESO")
						.param("minAmount", "100.00")
						.param("page", "1")
						.param("size", "2")
						.param("sort", "amount,desc"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data", hasSize(1)))
				.andExpect(jsonPath("$.data[0].movementId").value("MOV-TX-2"))
				.andExpect(jsonPath("$.pagination.last").value(true))
				.andExpect(jsonPath("$.pagination.hasPrevious").value(true));
	}

	@Test
	void shouldFilterByCargoType() throws Exception {
		mockMvc.perform(get("/v1/accounts/{id}/transactions", ACCOUNT_ID)
						.header(HttpHeaders.AUTHORIZATION, userToken)
						.param("type", "CARGO")
						.param("minAmount", "50.00"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data", hasSize(1)))
				.andExpect(jsonPath("$.data[0].movementId").value("MOV-TX-5"))
				.andExpect(jsonPath("$.data[0].movementType").value("DEBIT"));
	}

	@Test
	void shouldReturn401WithoutJwtAnd404ForUnknownAccountAnd400ForInvalidFilters() throws Exception {
		mockMvc.perform(get("/v1/accounts/{id}/transactions", ACCOUNT_ID))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("ASO_UNAUTHORIZED"));

		mockMvc.perform(get("/v1/accounts/{id}/transactions", "ES0000000000000000000000")
						.header(HttpHeaders.AUTHORIZATION, userToken))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("APX_ACCOUNT_NOT_FOUND"));

		mockMvc.perform(get("/v1/accounts/{id}/transactions", ACCOUNT_ID)
						.header(HttpHeaders.AUTHORIZATION, userToken)
						.param("from", "2026-12-25")
						.param("to", "2026-12-10"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("ASO_INVALID_PARAMETER"))
				.andExpect(jsonPath("$.errors[0].field").value("from"));

		mockMvc.perform(get("/v1/accounts/{id}/transactions", ACCOUNT_ID)
						.header(HttpHeaders.AUTHORIZATION, userToken)
						.param("type", "OTRO"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("ASO_INVALID_PARAMETER"))
				.andExpect(jsonPath("$.errors[0].field").value("type"));

		mockMvc.perform(get("/v1/accounts/{id}/transactions", ACCOUNT_ID)
						.header(HttpHeaders.AUTHORIZATION, userToken)
						.param("sort", "campoInventado,desc"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("ASO_INVALID_PARAMETER"))
				.andExpect(jsonPath("$.errors[0].field").value("sort"));
	}

	@Test
	void shouldAllowCorsPreflightForConfiguredFrontendOrigins() throws Exception {
		mockMvc.perform(options("/v1/accounts/{id}/transactions", ACCOUNT_ID)
						.header(HttpHeaders.ORIGIN, "http://localhost:4200")
						.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
						.header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "Authorization"))
				.andExpect(status().isOk())
				.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:4200"))
				.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS, containsString("GET")));
	}

	private MovementEntity tx(
			String id,
			AccountEntity account,
			MovementType type,
			String amount,
			LocalDate opDate,
			OffsetDateTime createdAt
	) {
		return new MovementEntity(
				id,
				account,
				type,
				new BigDecimal(amount),
				new BigDecimal("1500.00"),
				"EUR",
				opDate,
				opDate,
				"Concepto " + id,
				"WEB",
				"REF-" + id,
				MovementStatus.POSTED,
				createdAt
		);
	}

}
