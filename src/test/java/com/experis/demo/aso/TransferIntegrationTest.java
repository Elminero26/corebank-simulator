package com.experis.demo.aso;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.reset;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.experis.demo.apx.entity.AccountEntity;
import com.experis.demo.apx.entity.AccountStatus;
import com.experis.demo.apx.entity.MovementEntity;
import com.experis.demo.apx.repository.AccountRepository;
import com.experis.demo.apx.repository.MovementRepository;
import com.experis.demo.aso.dto.MovementType;
import com.experis.demo.aso.security.JwtService;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("POST /v1/transfers - Atomicidad y Rollback real con @Transactional")
class TransferIntegrationTest {

	private static final String SOURCE_ACC = "ES9121000418450200051332";
	private static final String DEST_ACC = "ES7921000813610123456789";
	private static final String BLOCKED_ACC = "ES1021000418450200099999";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private AccountRepository accountRepository;

	@MockitoSpyBean
	private MovementRepository movementRepository;

	@Autowired
	private JwtService jwtService;

	private String userToken;

	@BeforeEach
	void setUp() {
		reset(movementRepository);
		movementRepository.deleteAll();
		accountRepository.deleteAllById(List.of(SOURCE_ACC, DEST_ACC, BLOCKED_ACC));
		accountRepository.flush();

		OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
		accountRepository.saveAllAndFlush(List.of(
				new AccountEntity(SOURCE_ACC, "Origen", "EUR", new BigDecimal("1000.00"), AccountStatus.ACTIVE, now),
				new AccountEntity(DEST_ACC, "Destino", "EUR", new BigDecimal("50.00"), AccountStatus.ACTIVE, now),
				new AccountEntity(BLOCKED_ACC, "Bloqueada", "EUR", new BigDecimal("500.00"), AccountStatus.BLOCKED, now)
		));

		userToken = "Bearer " + jwtService.generateToken("user", List.of("ROLE_USER"));
	}

	@AfterEach
	void tearDown() {
		reset(movementRepository);
	}

	@Test
	void shouldExecuteAtomicTransferUpdatingBothBalancesAndPersistingTwoMovements() throws Exception {
		String payload = """
				{
				  "sourceAccountNumber": "%s",
				  "destinationAccountNumber": "%s",
				  "amount": 200.00,
				  "currency": "EUR",
				  "concept": "Transferencia ahorro",
				  "channel": "MOBILE",
				  "reference": "TRF-TEST-001"
				}
				""".formatted(SOURCE_ACC, DEST_ACC);

		mockMvc.perform(post("/v1/transfers")
						.header(HttpHeaders.AUTHORIZATION, userToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.transferId", startsWith("TRF-")))
				.andExpect(jsonPath("$.status").value("COMPLETED"))
				.andExpect(jsonPath("$.sourceMovement.movementType").value("DEBIT"))
				.andExpect(jsonPath("$.sourceMovement.balanceAfter").value(800.00))
				.andExpect(jsonPath("$.destinationMovement.movementType").value("CREDIT"))
				.andExpect(jsonPath("$.destinationMovement.balanceAfter").value(250.00));

		assertThat(accountRepository.findById(SOURCE_ACC).orElseThrow().getBalance()).isEqualByComparingTo("800.00");
		assertThat(accountRepository.findById(DEST_ACC).orElseThrow().getBalance()).isEqualByComparingTo("250.00");
		assertThat(movementRepository.count()).isEqualTo(2);
	}

	@Test
	void shouldRollbackEntireTransactionWhenCreditStepFailsMidTransaction() throws Exception {
		// Simulamos un fallo técnico justo al persistir el 2º movimiento (CREDIT en cuenta destino)
		doAnswer(invocation -> {
			MovementEntity entity = invocation.getArgument(0);
			if (entity.getMovementType() == MovementType.CREDIT) {
				throw new DataAccessResourceFailureException("Fallo simulado al abonar en cuenta destino");
			}
			return invocation.callRealMethod();
		}).when(movementRepository).save(any(MovementEntity.class));

		String payload = """
				{
				  "sourceAccountNumber": "%s",
				  "destinationAccountNumber": "%s",
				  "amount": 300.00,
				  "currency": "EUR",
				  "concept": "Transferencia con fallo en destino",
				  "channel": "WEB"
				}
				""".formatted(SOURCE_ACC, DEST_ACC);

		mockMvc.perform(post("/v1/transfers")
						.header(HttpHeaders.AUTHORIZATION, userToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isInternalServerError())
				.andExpect(jsonPath("$.code").value("ASO_INTERNAL_ERROR"));

		// Verificación de ROLLBACK real en BBDD: ambos saldos intactos y 0 movimientos huérfanos
		reset(movementRepository);
		assertThat(accountRepository.findById(SOURCE_ACC).orElseThrow().getBalance()).isEqualByComparingTo("1000.00");
		assertThat(accountRepository.findById(DEST_ACC).orElseThrow().getBalance()).isEqualByComparingTo("50.00");
		assertThat(movementRepository.count()).isZero();
	}

	@Test
	void shouldRejectBusinessViolationsAndKeepBalancesUnchanged() throws Exception {
		// Sin JWT -> 401
		mockMvc.perform(post("/v1/transfers")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("ASO_UNAUTHORIZED"));

		// Misma cuenta -> 422 APX_SAME_ACCOUNT_TRANSFER
		String sameAccountPayload = """
				{
				  "sourceAccountNumber": "%s",
				  "destinationAccountNumber": "%s",
				  "amount": 50.00,
				  "currency": "EUR",
				  "concept": "Auto transferencia",
				  "channel": "WEB"
				}
				""".formatted(SOURCE_ACC, SOURCE_ACC);

		mockMvc.perform(post("/v1/transfers")
						.header(HttpHeaders.AUTHORIZATION, userToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content(sameAccountPayload))
				.andExpect(status().is(422))
				.andExpect(jsonPath("$.code").value("APX_SAME_ACCOUNT_TRANSFER"));

		// Destino bloqueado -> 422 APX_ACCOUNT_INACTIVE
		String blockedDestPayload = """
				{
				  "sourceAccountNumber": "%s",
				  "destinationAccountNumber": "%s",
				  "amount": 50.00,
				  "currency": "EUR",
				  "concept": "Hacia cuenta bloqueada",
				  "channel": "WEB"
				}
				""".formatted(SOURCE_ACC, BLOCKED_ACC);

		mockMvc.perform(post("/v1/transfers")
						.header(HttpHeaders.AUTHORIZATION, userToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content(blockedDestPayload))
				.andExpect(status().is(422))
				.andExpect(jsonPath("$.code").value("APX_ACCOUNT_INACTIVE"));

		assertThat(accountRepository.findById(SOURCE_ACC).orElseThrow().getBalance()).isEqualByComparingTo("1000.00");
		assertThat(accountRepository.findById(BLOCKED_ACC).orElseThrow().getBalance()).isEqualByComparingTo("500.00");
		assertThat(movementRepository.count()).isZero();
	}

}
