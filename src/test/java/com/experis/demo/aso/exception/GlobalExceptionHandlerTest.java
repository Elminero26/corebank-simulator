package com.experis.demo.aso.exception;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.experis.demo.apx.entity.AccountStatus;
import com.experis.demo.apx.exception.AccountInactiveException;
import com.experis.demo.apx.exception.CurrencyMismatchException;
import com.experis.demo.aso.controller.MovementController;
import com.experis.demo.aso.dto.CreateMovementRequest;
import com.experis.demo.aso.security.JwtService;
import com.experis.demo.aso.service.MovementService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(MovementController.class)
@AutoConfigureMockMvc(addFilters = false)
class GlobalExceptionHandlerTest {

	private static final String VALID_PAYLOAD = """
			{
			  "accountNumber": "ES9121000418450200051332",
			  "movementType": "DEBIT",
			  "amount": 50.00,
			  "currency": "EUR",
			  "operationDate": "2026-12-18",
			  "concept": "Operacion test",
			  "channel": "WEB"
			}
			""";

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private MovementService movementService;

	@MockitoBean
	private JwtService jwtService;

	@Test
	void shouldReturnDetailedEnumValuesWhenJsonEnumIsInvalid() throws Exception {
		String invalidEnumPayload = """
				{
				  "accountNumber": "ES9121000418450200051332",
				  "movementType": "TRANSFER",
				  "amount": 50.00,
				  "currency": "EUR",
				  "operationDate": "2026-12-18",
				  "concept": "Test",
				  "channel": "WEB"
				}
				""";

		mockMvc.perform(post("/api/v1/movements")
						.contentType(MediaType.APPLICATION_JSON)
						.content(invalidEnumPayload))
				.andExpect(status().isBadRequest())
				.andExpect(header().string(GlobalExceptionHandler.CORRELATION_ID_HEADER, startsWith("trc-")))
				.andExpect(jsonPath("$.code").value("ASO_MALFORMED_REQUEST"))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.error").value("Bad Request"))
				.andExpect(jsonPath("$.traceId", startsWith("trc-")))
				.andExpect(jsonPath("$.errors[0].field").value("movementType"))
				.andExpect(jsonPath("$.errors[0].message", containsString("DEBIT")))
				.andExpect(jsonPath("$.errors[0].message", containsString("CREDIT")));
	}

	@Test
	void shouldPropagateIncomingCorrelationIdHeaderAsTraceId() throws Exception {
		mockMvc.perform(post("/api/v1/movements")
						.header(GlobalExceptionHandler.CORRELATION_ID_HEADER, "req-client-12345")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(header().string(GlobalExceptionHandler.CORRELATION_ID_HEADER, "req-client-12345"))
				.andExpect(jsonPath("$.traceId").value("req-client-12345"));
	}

	@Test
	void shouldReturn405WhenHttpMethodIsNotAllowed() throws Exception {
		mockMvc.perform(delete("/api/v1/movements"))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(jsonPath("$.code").value("ASO_METHOD_NOT_ALLOWED"))
				.andExpect(jsonPath("$.status").value(405))
				.andExpect(jsonPath("$.error").value("Method Not Allowed"))
				.andExpect(jsonPath("$.message", containsString("DELETE")));
	}

	@Test
	void shouldReturn415WhenContentTypeIsUnsupported() throws Exception {
		mockMvc.perform(post("/api/v1/movements")
						.contentType(MediaType.TEXT_PLAIN)
						.content("plain text"))
				.andExpect(status().isUnsupportedMediaType())
				.andExpect(jsonPath("$.code").value("ASO_UNSUPPORTED_MEDIA_TYPE"))
				.andExpect(jsonPath("$.status").value(415))
				.andExpect(jsonPath("$.error").value("Unsupported Media Type"));
	}

	@Test
	void shouldReturn404WhenRouteDoesNotExist() throws Exception {
		mockMvc.perform(get("/api/v1/unknown-resource"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("ASO_RESOURCE_NOT_FOUND"))
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.error").value("Not Found"))
				.andExpect(jsonPath("$.path").value("/api/v1/unknown-resource"));
	}

	@Test
	void shouldReturn409WhenConcurrencyConflictOccurs() throws Exception {
		when(movementService.createMovement(any(CreateMovementRequest.class)))
				.thenThrow(new OptimisticLockingFailureException("version mismatch"));

		mockMvc.perform(post("/api/v1/movements")
						.contentType(MediaType.APPLICATION_JSON)
						.content(VALID_PAYLOAD))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("APX_CONCURRENCY_CONFLICT"))
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.error").value("Conflict"));
	}

	@Test
	void shouldReturn409WhenDataIntegrityViolationOccurs() throws Exception {
		when(movementService.createMovement(any(CreateMovementRequest.class)))
				.thenThrow(new DataIntegrityViolationException("duplicate key"));

		mockMvc.perform(post("/api/v1/movements")
						.contentType(MediaType.APPLICATION_JSON)
						.content(VALID_PAYLOAD))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("APX_DATA_INTEGRITY_ERROR"))
				.andExpect(jsonPath("$.status").value(409));
	}

	@Test
	void shouldReturn422ForApxBusinessExceptions() throws Exception {
		when(movementService.createMovement(any(CreateMovementRequest.class)))
				.thenThrow(new AccountInactiveException("ES1021000418450200099999", AccountStatus.BLOCKED));

		mockMvc.perform(post("/api/v1/movements")
						.contentType(MediaType.APPLICATION_JSON)
						.content(VALID_PAYLOAD))
				.andExpect(status().is(422))
				.andExpect(jsonPath("$.code").value("APX_ACCOUNT_INACTIVE"))
				.andExpect(jsonPath("$.status").value(422));

		when(movementService.createMovement(any(CreateMovementRequest.class)))
				.thenThrow(new CurrencyMismatchException("ES9121000418450200051332", "EUR", "USD"));

		mockMvc.perform(post("/api/v1/movements")
						.contentType(MediaType.APPLICATION_JSON)
						.content(VALID_PAYLOAD))
				.andExpect(status().is(422))
				.andExpect(jsonPath("$.code").value("APX_CURRENCY_MISMATCH"))
				.andExpect(jsonPath("$.status").value(422));
	}

	@Test
	void shouldReturn500WithoutLeakingInternalDetailsOnUnexpectedException() throws Exception {
		when(movementService.createMovement(any(CreateMovementRequest.class)))
				.thenThrow(new RuntimeException("Sensitive SQL password leaked"));

		mockMvc.perform(post("/api/v1/movements")
						.contentType(MediaType.APPLICATION_JSON)
						.content(VALID_PAYLOAD))
				.andExpect(status().isInternalServerError())
				.andExpect(jsonPath("$.code").value("ASO_INTERNAL_ERROR"))
				.andExpect(jsonPath("$.status").value(500))
				.andExpect(jsonPath("$.error").value("Internal Server Error"))
				.andExpect(jsonPath("$.traceId", startsWith("trc-")))
				.andExpect(jsonPath("$.message", not(containsString("Sensitive SQL"))));
	}

}
