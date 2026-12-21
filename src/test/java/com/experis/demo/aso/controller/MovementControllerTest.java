package com.experis.demo.aso.controller;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.experis.demo.apx.exception.AccountNotFoundException;
import com.experis.demo.apx.exception.InsufficientFundsException;
import com.experis.demo.aso.dto.CreateMovementRequest;
import com.experis.demo.aso.dto.MovementListResponse;
import com.experis.demo.aso.dto.MovementResponse;
import com.experis.demo.aso.dto.MovementStatus;
import com.experis.demo.aso.dto.MovementType;
import com.experis.demo.aso.exception.MovementNotFoundException;
import com.experis.demo.aso.security.JwtService;
import com.experis.demo.aso.service.MovementService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(MovementController.class)
@AutoConfigureMockMvc(addFilters = false)
class MovementControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private MovementService movementService;

	@MockitoBean
	private JwtService jwtService;

	@Test
	void createMovementShouldReturnCreatedWhenPayloadIsValid() throws Exception {
		MovementResponse expected = new MovementResponse(
				"MOV-0001",
				"ES9121000418450200051332",
				MovementType.DEBIT,
				new BigDecimal("150.75"),
				new BigDecimal("849.25"),
				"EUR",
				LocalDate.of(2026, 12, 18),
				LocalDate.of(2026, 12, 18),
				"Pago recibo suministro eléctrico",
				"MOBILE",
				"REF-20261218-0001",
				MovementStatus.POSTED,
				OffsetDateTime.of(2026, 12, 18, 10, 15, 0, 0, ZoneOffset.UTC)
		);
		when(movementService.createMovement(any(CreateMovementRequest.class))).thenReturn(expected);

		String payload = """
				{
				  "accountNumber": "ES9121000418450200051332",
				  "movementType": "DEBIT",
				  "amount": 150.75,
				  "currency": "EUR",
				  "operationDate": "2026-12-18",
				  "concept": "Pago recibo suministro eléctrico",
				  "channel": "MOBILE",
				  "reference": "REF-20261218-0001"
				}
				""";

		mockMvc.perform(post("/api/v1/movements")
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", endsWith("/api/v1/movements/MOV-0001")))
				.andExpect(jsonPath("$.movementId").value("MOV-0001"))
				.andExpect(jsonPath("$.accountNumber").value("ES9121000418450200051332"))
				.andExpect(jsonPath("$.movementType").value("DEBIT"))
				.andExpect(jsonPath("$.amount").value(150.75))
				.andExpect(jsonPath("$.balanceAfter").value(849.25))
				.andExpect(jsonPath("$.currency").value("EUR"))
				.andExpect(jsonPath("$.status").value("POSTED"));
	}

	@Test
	void createMovementShouldReturnUnprocessableWhenInsufficientFunds() throws Exception {
		when(movementService.createMovement(any(CreateMovementRequest.class)))
				.thenThrow(new InsufficientFundsException(
						"ES7921000813610123456789",
						new BigDecimal("50.00"),
						new BigDecimal("200.00"),
						"EUR"
				));

		String payload = """
				{
				  "accountNumber": "ES7921000813610123456789",
				  "movementType": "DEBIT",
				  "amount": 200.00,
				  "currency": "EUR",
				  "operationDate": "2026-12-18",
				  "concept": "Pago superior al saldo",
				  "channel": "MOBILE"
				}
				""";

		mockMvc.perform(post("/api/v1/movements")
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().is(422))
				.andExpect(jsonPath("$.code").value("APX_INSUFFICIENT_FUNDS"))
				.andExpect(jsonPath("$.status").value(422));
	}

	@Test
	void createMovementShouldReturnNotFoundWhenAccountDoesNotExist() throws Exception {
		when(movementService.createMovement(any(CreateMovementRequest.class)))
				.thenThrow(new AccountNotFoundException("ES0000000000000000000000"));

		String payload = """
				{
				  "accountNumber": "ES0000000000000000000000",
				  "movementType": "CREDIT",
				  "amount": 100.00,
				  "currency": "EUR",
				  "operationDate": "2026-12-18",
				  "concept": "Abono cuenta inexistente",
				  "channel": "WEB"
				}
				""";

		mockMvc.perform(post("/api/v1/movements")
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("APX_ACCOUNT_NOT_FOUND"))
				.andExpect(jsonPath("$.status").value(404));
	}

	@Test
	void createMovementShouldReturnBadRequestListingAllMissingRequiredFields() throws Exception {
		mockMvc.perform(post("/api/v1/movements")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("ASO_VALIDATION_ERROR"))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.path").value("/api/v1/movements"))
				.andExpect(jsonPath("$.errors", hasSize(7)))
				.andExpect(jsonPath("$.errors[*].field", containsInAnyOrder(
						"accountNumber",
						"movementType",
						"amount",
						"currency",
						"operationDate",
						"concept",
						"channel"
				)));
	}

	@Test
	void createMovementShouldReturnBadRequestWhenFieldFormatsAreInvalid() throws Exception {
		String payload = """
				{
				  "accountNumber": "123",
				  "movementType": "CREDIT",
				  "amount": 0.00,
				  "currency": "euro",
				  "operationDate": "2026-12-18",
				  "concept": "Abono nómina",
				  "channel": "WEB"
				}
				""";

		mockMvc.perform(post("/api/v1/movements")
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("ASO_VALIDATION_ERROR"))
				.andExpect(jsonPath("$.errors[*].field", containsInAnyOrder(
						"accountNumber",
						"amount",
						"currency"
				)));
	}

	@Test
	void createMovementShouldReturnBadRequestWhenJsonIsMalformed() throws Exception {
		String payload = """
				{
				  "accountNumber": "ES9121000418450200051332",
				  "movementType": "INVALID_TYPE",
				  "amount": 50.00,
				  "currency": "EUR",
				  "operationDate": "2026-12-18",
				  "concept": "Test",
				  "channel": "WEB"
				}
				""";

		mockMvc.perform(post("/api/v1/movements")
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("ASO_MALFORMED_REQUEST"))
				.andExpect(jsonPath("$.status").value(400));
	}

	@Test
	void listMovementsShouldReturnOkWithFilteredResults() throws Exception {
		MovementResponse item = new MovementResponse(
				"MOV-0002",
				"ES9121000418450200051332",
				MovementType.CREDIT,
				new BigDecimal("1200.00"),
				new BigDecimal("2200.00"),
				"EUR",
				LocalDate.of(2026, 12, 18),
				LocalDate.of(2026, 12, 18),
				"Transferencia recibida",
				"WEB",
				null,
				MovementStatus.POSTED,
				OffsetDateTime.of(2026, 12, 18, 10, 30, 0, 0, ZoneOffset.UTC)
		);
		when(movementService.listMovements("ES9121000418450200051332", MovementType.CREDIT, MovementStatus.POSTED))
				.thenReturn(MovementListResponse.of(List.of(item)));

		mockMvc.perform(get("/api/v1/movements")
						.param("accountNumber", "ES9121000418450200051332")
						.param("movementType", "CREDIT")
						.param("status", "POSTED"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.total").value(1))
				.andExpect(jsonPath("$.data[0].movementId").value("MOV-0002"))
				.andExpect(jsonPath("$.data[0].balanceAfter").value(2200.00))
				.andExpect(jsonPath("$.data[0].movementType").value("CREDIT"));
	}

	@Test
	void listMovementsShouldReturnBadRequestWhenQueryParamIsInvalid() throws Exception {
		mockMvc.perform(get("/api/v1/movements")
						.param("movementType", "NOT_A_TYPE"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("ASO_INVALID_PARAMETER"))
				.andExpect(jsonPath("$.errors[0].field").value("movementType"));
	}

	@Test
	void listMovementsShouldReturnBadRequestWhenAccountNumberFilterViolatesPattern() throws Exception {
		mockMvc.perform(get("/api/v1/movements")
						.param("accountNumber", "bad-acc"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("ASO_VALIDATION_ERROR"))
				.andExpect(jsonPath("$.errors[0].field").value("accountNumber"));
	}

	@Test
	void getMovementByIdShouldReturnOkWhenFound() throws Exception {
		MovementResponse item = new MovementResponse(
				"MOV-0003",
				"ES9121000418450200051332",
				MovementType.DEBIT,
				new BigDecimal("25.50"),
				new BigDecimal("974.50"),
				"EUR",
				LocalDate.of(2026, 12, 18),
				LocalDate.of(2026, 12, 19),
				"Compra tarjeta",
				"ATM",
				"REF-99",
				MovementStatus.POSTED,
				OffsetDateTime.of(2026, 12, 18, 11, 0, 0, 0, ZoneOffset.UTC)
		);
		when(movementService.getMovementById("MOV-0003")).thenReturn(item);

		mockMvc.perform(get("/api/v1/movements/MOV-0003"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.movementId").value("MOV-0003"))
				.andExpect(jsonPath("$.balanceAfter").value(974.50))
				.andExpect(jsonPath("$.status").value("POSTED"));
	}

	@Test
	void getMovementByIdShouldReturnNotFoundWhenMovementDoesNotExist() throws Exception {
		when(movementService.getMovementById("MOV-UNKNOWN"))
				.thenThrow(new MovementNotFoundException("MOV-UNKNOWN"));

		mockMvc.perform(get("/api/v1/movements/MOV-UNKNOWN"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("ASO_MOVEMENT_NOT_FOUND"))
				.andExpect(jsonPath("$.status").value(404));
	}

}
