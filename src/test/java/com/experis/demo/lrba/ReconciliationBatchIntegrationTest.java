package com.experis.demo.lrba;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.experis.demo.apx.entity.AccountEntity;
import com.experis.demo.apx.entity.AccountStatus;
import com.experis.demo.apx.repository.AccountRepository;
import com.experis.demo.apx.repository.MovementRepository;
import com.experis.demo.lrba.repository.ReconciliationRecordRepository;
import com.experis.demo.lrba.service.ErrorReportService;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
class ReconciliationBatchIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private AccountRepository accountRepository;

	@Autowired
	private MovementRepository movementRepository;

	@Autowired
	private ReconciliationRecordRepository reconciliationRecordRepository;

	@Autowired
	private ErrorReportService errorReportService;

	@BeforeEach
	void resetDatabase() {
		reconciliationRecordRepository.deleteAll();
		movementRepository.deleteAll();
		accountRepository.deleteAll();
		accountRepository.flush();

		OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
		accountRepository.saveAllAndFlush(List.of(
				new AccountEntity("ES9121000418450200051332", "Principal", "EUR", new BigDecimal("1000.00"), AccountStatus.ACTIVE, now),
				new AccountEntity("ES7921000813610123456789", "Secundaria", "EUR", new BigDecimal("50.00"), AccountStatus.ACTIVE, now),
				new AccountEntity("ES1021000418450200099999", "Bloqueada", "EUR", new BigDecimal("500.00"), AccountStatus.BLOCKED, now),
				new AccountEntity("US64SVBKUS6S3300958879", "Cuenta USD", "USD", new BigDecimal("2500.00"), AccountStatus.ACTIVE, now)
		));
	}

	@Test
	void shouldSkipCorruptRecordsGenerateErrorReportAndBeIdempotentAcrossRuns() throws Exception {
		// 1ª ejecución: 14 líneas -> 2 corruptas saltadas (1 READ + 1 PROCESS), 7 conciliadas, 1 duplicada intra-CSV, 4 rechazos APX
		MvcResult firstRun = mockMvc.perform(post("/api/v1/batch/reconciliation/run"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("COMPLETED"))
				.andExpect(jsonPath("$.skipCount").value(2))
				.andExpect(jsonPath("$.commitCount", greaterThanOrEqualTo(3)))
				.andExpect(jsonPath("$.conciledCount").value(7))
				.andExpect(jsonPath("$.duplicateCount").value(1))
				.andExpect(jsonPath("$.rejectedCount").value(6))
				.andExpect(jsonPath("$.errorReportPath", notNullValue()))
				.andReturn();

		JsonNode firstSummary = objectMapper.readTree(firstRun.getResponse().getContentAsString());
		long firstExecutionId = firstSummary.get("jobExecutionId").asLong();

		// Verificamos saldos exactos en BBDD tras la 1ª ejecución
		assertThat(accountRepository.findById("ES9121000418450200051332").orElseThrow().getBalance())
				.isEqualByComparingTo("1099.50");
		assertThat(accountRepository.findById("ES7921000813610123456789").orElseThrow().getBalance())
				.isEqualByComparingTo("105.00");
		assertThat(accountRepository.findById("US64SVBKUS6S3300958879").orElseThrow().getBalance())
				.isEqualByComparingTo("2750.00");
		assertThat(accountRepository.findById("ES1021000418450200099999").orElseThrow().getBalance())
				.isEqualByComparingTo("500.00");

		// Verificamos que el fichero físico error_report.csv se generó en disco
		Path latestReport = errorReportService.getLatestReportPath();
		assertThat(Files.exists(latestReport)).isTrue();
		String diskCsv = Files.readString(latestReport);
		assertThat(diskCsv)
				.contains("jobExecutionId,phase,lineNumber,reference,accountNumber,rawInput,errorType,reason,timestamp")
				.contains("SKIP_READ")
				.contains("CORRUPT_LINE_MISSING_COLUMNS")
				.contains("SKIP_PROCESS")
				.contains("BATCH-20261218-CORRUPT")
				.contains("BUSINESS_REJECTED")
				.contains("APX_INSUFFICIENT_FUNDS");

		// Verificamos la descarga del CSV vía endpoint ASO
		mockMvc.perform(get("/api/v1/batch/reconciliation/{jobExecutionId}/error-report", firstExecutionId))
				.andExpect(status().isOk())
				.andExpect(content().contentType("text/csv;charset=UTF-8"))
				.andExpect(header().string("Content-Disposition", containsString("error_report.csv")))
				.andExpect(content().string(containsString("SKIP_READ")))
				.andExpect(content().string(containsString("SKIP_PROCESS")))
				.andExpect(content().string(containsString("BUSINESS_REJECTED")));

		// Consulta de detalle de auditoría (14 registros totales: 12 escritos + 2 corruptos saltados)
		mockMvc.perform(get("/api/v1/batch/reconciliation/{jobExecutionId}", firstExecutionId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.summary.jobExecutionId").value(firstExecutionId))
				.andExpect(jsonPath("$.summary.skipCount").value(2))
				.andExpect(jsonPath("$.records", hasSize(14)));

		// 2ª ejecución con el mismo CSV: idempotencia total (0 conciliadas, 8 duplicadas, 2 corruptas saltadas)
		mockMvc.perform(post("/api/v1/batch/reconciliation/run"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("COMPLETED"))
				.andExpect(jsonPath("$.skipCount").value(2))
				.andExpect(jsonPath("$.conciledCount").value(0))
				.andExpect(jsonPath("$.duplicateCount").value(8))
				.andExpect(jsonPath("$.rejectedCount").value(6));

		// Saldos sin cambios tras re-ejecución
		assertThat(accountRepository.findById("ES9121000418450200051332").orElseThrow().getBalance())
				.isEqualByComparingTo("1099.50");
		assertThat(accountRepository.findById("ES7921000813610123456789").orElseThrow().getBalance())
				.isEqualByComparingTo("105.00");
		assertThat(accountRepository.findById("US64SVBKUS6S3300958879").orElseThrow().getBalance())
				.isEqualByComparingTo("2750.00");
	}

	@Test
	void shouldFailJobWhenCorruptRecordsExceedSkipLimitAndStillGenerateErrorReport() throws Exception {
		MvcResult failedRun = mockMvc.perform(post("/api/v1/batch/reconciliation/run")
						.param("inputResource", "classpath:batch/reconciliation-exceed-skip-limit.csv"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("FAILED"))
				.andExpect(jsonPath("$.skipCount").value(10))
				.andExpect(jsonPath("$.errorReportPath", notNullValue()))
				.andReturn();

		long failedExecutionId = objectMapper.readTree(failedRun.getResponse().getContentAsString())
				.get("jobExecutionId").asLong();

		mockMvc.perform(get("/api/v1/batch/reconciliation/{jobExecutionId}/error-report", failedExecutionId))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("SKIP_READ")));
	}

	@Test
	void shouldReturn400WhenCsvResourceDoesNotExist() throws Exception {
		mockMvc.perform(post("/api/v1/batch/reconciliation/run")
						.param("inputResource", "classpath:batch/no-existe.csv"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("LRBA_INVALID_BATCH_INPUT"));
	}

	@Test
	void shouldReturn404WhenJobExecutionDoesNotExist() throws Exception {
		mockMvc.perform(get("/api/v1/batch/reconciliation/999999"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("LRBA_JOB_EXECUTION_NOT_FOUND"));

		mockMvc.perform(get("/api/v1/batch/reconciliation/999999/error-report"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("LRBA_JOB_EXECUTION_NOT_FOUND"));
	}

}
