package io.github.hoonjae95.gyeol.document;

import java.util.EnumSet;
import java.util.Set;

/**
 * 문서 인덱싱 상태와 허용 전이(State Machine).
 *
 * <pre>
 * PENDING ──▶ PROCESSING ──▶ INDEXED
 *    ▲             │            │
 *    │             ▼            │ (재인덱싱)
 *    └──────── FAILED ◀─────────┘ → PENDING
 * </pre>
 */
public enum DocumentStatus {

	PENDING, PROCESSING, INDEXED, FAILED;

	public Set<DocumentStatus> allowedNext() {
		return switch (this) {
			case PENDING -> EnumSet.of(PROCESSING);
			case PROCESSING -> EnumSet.of(INDEXED, FAILED);
			case INDEXED, FAILED -> EnumSet.of(PENDING);
		};
	}

	public boolean canTransitTo(DocumentStatus next) {
		return allowedNext().contains(next);
	}
}
