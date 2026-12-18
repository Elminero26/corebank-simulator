package com.experis.demo.lrba.skip;

import com.experis.demo.lrba.model.ErrorReportEntry;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ReconciliationIncidentCollector {

	private final List<ErrorReportEntry> entries = Collections.synchronizedList(new ArrayList<>());

	public void add(ErrorReportEntry entry) {
		entries.add(entry);
	}

	public List<ErrorReportEntry> getEntries() {
		synchronized (entries) {
			return List.copyOf(entries);
		}
	}

}
