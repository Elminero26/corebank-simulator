package com.experis.demo.lrba.service;

import com.experis.demo.lrba.exception.ErrorReportNotFoundException;
import com.experis.demo.lrba.model.ErrorReportEntry;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class ErrorReportService {

	public static final String LATEST_REPORT_FILENAME = "error_report.csv";
	private static final String CSV_HEADER =
			"jobExecutionId,phase,lineNumber,reference,accountNumber,rawInput,errorType,reason,timestamp";

	private static final Logger log = LoggerFactory.getLogger(ErrorReportService.class);

	private final Path reportDirectory;

	public ErrorReportService(
			@Value("${corebank.batch.reconciliation.error-report-dir:target/batch-reports}")
			String reportDirectory
	) {
		this.reportDirectory = Paths.get(reportDirectory).toAbsolutePath().normalize();
	}

	public Path writeReport(Long jobExecutionId, List<ErrorReportEntry> entries) {
		try {
			Files.createDirectories(reportDirectory);
			String csvContent = buildCsv(entries);

			Path executionReport = getExecutionReportPath(jobExecutionId);
			Path latestReport = getLatestReportPath();

			Files.writeString(executionReport, csvContent, StandardCharsets.UTF_8);
			Files.writeString(latestReport, csvContent, StandardCharsets.UTF_8);

			log.info("Informe de incidencias generado: jobExecutionId={} entries={} path={}",
					jobExecutionId, entries.size(), latestReport);
			return latestReport;
		}
		catch (IOException ex) {
			throw new UncheckedIOException("No se pudo escribir el archivo error_report.csv", ex);
		}
	}

	public Path getExecutionReportPath(Long jobExecutionId) {
		return reportDirectory.resolve("error_report_exec_" + jobExecutionId + ".csv");
	}

	public Path getLatestReportPath() {
		return reportDirectory.resolve(LATEST_REPORT_FILENAME);
	}

	public String readExecutionReport(Long jobExecutionId) {
		Path path = getExecutionReportPath(jobExecutionId);
		if (!Files.exists(path)) {
			throw new ErrorReportNotFoundException(jobExecutionId);
		}
		try {
			return Files.readString(path, StandardCharsets.UTF_8);
		}
		catch (IOException ex) {
			throw new UncheckedIOException("Error leyendo error_report.csv para ejecución " + jobExecutionId, ex);
		}
	}

	public boolean hasExecutionReport(Long jobExecutionId) {
		return Files.exists(getExecutionReportPath(jobExecutionId));
	}

	private String buildCsv(List<ErrorReportEntry> entries) {
		StringBuilder sb = new StringBuilder();
		sb.append(CSV_HEADER).append("\n");
		for (ErrorReportEntry entry : entries) {
			sb.append(escapeCsv(entry.jobExecutionId() == null ? "" : entry.jobExecutionId().toString())).append(',')
					.append(escapeCsv(entry.phase())).append(',')
					.append(escapeCsv(entry.lineNumber() == null ? "" : entry.lineNumber().toString())).append(',')
					.append(escapeCsv(entry.reference())).append(',')
					.append(escapeCsv(entry.accountNumber())).append(',')
					.append(escapeCsv(entry.rawInput())).append(',')
					.append(escapeCsv(entry.errorType())).append(',')
					.append(escapeCsv(entry.reason())).append(',')
					.append(escapeCsv(entry.timestamp() == null ? "" : entry.timestamp().toString()))
					.append("\n");
		}
		return sb.toString();
	}

	private String escapeCsv(String value) {
		if (value == null) {
			return "";
		}
		boolean needsQuotes = value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r");
		if (!needsQuotes) {
			return value;
		}
		return "\"" + value.replace("\"", "\"\"") + "\"";
	}

}
