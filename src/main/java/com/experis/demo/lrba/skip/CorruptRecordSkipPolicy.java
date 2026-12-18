package com.experis.demo.lrba.skip;

import com.experis.demo.lrba.exception.CorruptRecordException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.step.skip.SkipLimitExceededException;
import org.springframework.batch.core.step.skip.SkipPolicy;
import org.springframework.batch.infrastructure.item.file.FlatFileParseException;

public class CorruptRecordSkipPolicy implements SkipPolicy {

	private static final Logger log = LoggerFactory.getLogger(CorruptRecordSkipPolicy.class);

	private final long skipLimit;

	public CorruptRecordSkipPolicy(long skipLimit) {
		this.skipLimit = skipLimit;
	}

	@Override
	public boolean shouldSkip(Throwable t, long skipCount) throws SkipLimitExceededException {
		if (!isSkippable(t)) {
			return false;
		}
		if (skipCount >= skipLimit) {
			log.error("Límite de registros corruptos alcanzado ({}/{}). Se aborta el Job.", skipCount, skipLimit);
			return false;
		}
		return true;
	}

	private boolean isSkippable(Throwable throwable) {
		Throwable current = throwable;
		while (current != null) {
			if (current instanceof FlatFileParseException || current instanceof CorruptRecordException) {
				return true;
			}
			current = current.getCause();
		}
		return false;
	}

	public long getSkipLimit() {
		return skipLimit;
	}

}
