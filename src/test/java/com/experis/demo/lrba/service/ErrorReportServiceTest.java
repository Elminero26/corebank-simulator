package com.experis.demo.lrba.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.experis.demo.lrba.exception.ErrorReportNotFoundException;
import com.experis.demo.lrba.model.ErrorReportEntry;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@DisplayName("ErrorReportService - Pruebas unitarias de generación y escape RFC 4180")
class ErrorReportServiceTest {

	@TempDir
	Path tempDir;

	@Test
	void shouldWriteExecutionAndLatestCsvEscapingSpecialCharacters() throws Exception {
		ErrorReportService service = new ErrorReportService(tempDir.toString());
		OffsetDateTime timestamp = OffsetDateTime.of(2026, 12, 18, 14, 0, 0, 0, ZoneOffset.UTC);

		List<ErrorReportEntry> entries = List.of(
				new ErrorReportEntry(
						1L,
						"SKIP_READ",
						14,
						null,
						null,
						"CORRUPT,\"quoted\",value",
						"FlatFileParseException",
						"Motivo con coma, y \"comillas\"",
						timestamp
				),
				new ErrorReportEntry(
						1L,
						"BUSINESS_REJECTED",
						null,
						"REF-1",
						"ES9121000418450200051332",
						"simple_raw",
						"APX_INSUFFICIENT_FUNDS",
						"Fondos insuficientes",
						timestamp
				)
		);

		Path latest = service.writeReport(1L, entries);

		assertThat(latest).isEqualTo(tempDir.resolve("error_report.csv").toAbsolutePath().normalize());
		assertThat(Files.exists(latest)).isTrue();
		assertThat(service.hasExecutionReport(1L)).isTrue();

		String content = service.readExecutionReport(1L);
		assertThat(content)
				.startsWith("jobExecutionId,phase,lineNumber,reference,accountNumber,rawInput,errorType,reason,timestamp\n")
				.contains("\"CORRUPT,\"\"quoted\"\",value\"")
				.contains("\"Motivo con coma, y \"\"comillas\"\"\"")
				.contains("1,BUSINESS_REJECTED,,REF-1,ES9121000418450200051332,simple_raw,APX_INSUFFICIENT_FUNDS,Fondos insuficientes,2026-12-18T14:00Z");
	}

	@Test
	void shouldThrowErrorReportNotFoundWhenFileDoesNotExist() {
		ErrorReportService service = new ErrorReportService(tempDir.toString());

		assertThat(service.hasExecutionReport(99L)).isFalse();
		assertThatThrownBy(() -> service.readExecutionReport(99L))
				.isInstanceOf(ErrorReportNotFoundException.class)
				.hasMessageContaining("99");
	}

}
