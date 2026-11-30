package io.github.hoonjae95.gyeol.document;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import io.github.hoonjae95.gyeol.common.error.BusinessException;

/**
 * 약관·FAQ 문서. 상태는 전이 메서드로만 바꾼다(setter 없음) — 허용되지 않은 전이는 D002.
 */
@Entity
@Table(name = "document")
public class Document {

	private static final int MAX_REASON_LENGTH = 500;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 200)
	private String title;

	@Enumerated(EnumType.STRING)
	@Column(name = "doc_type", nullable = false, length = 20)
	private DocumentType docType;

	@Column(name = "file_name", nullable = false)
	private String fileName;

	@Column(name = "raw_text", nullable = false, columnDefinition = "text")
	private String rawText;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private DocumentStatus status;

	@Column(name = "failure_reason", length = MAX_REASON_LENGTH)
	private String failureReason;

	@Column(name = "chunk_count", nullable = false)
	private int chunkCount;

	@Version
	private long version;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected Document() {}

	public static Document upload(String title, DocumentType docType, String fileName, String rawText) {
		Document document = new Document();
		document.title = title;
		document.docType = docType;
		document.fileName = fileName;
		document.rawText = rawText;
		document.status = DocumentStatus.PENDING;
		return document;
	}

	/**
	 * PENDING → PROCESSING. 운영 경로에서는 워커가 SKIP LOCKED 선점 SQL로 같은 전이를 원자적으로 수행한다.
	 */
	public void startProcessing() {
		transitTo(DocumentStatus.PROCESSING);
	}

	public void markIndexed(int chunks) {
		transitTo(DocumentStatus.INDEXED);
		this.chunkCount = chunks;
		this.failureReason = null;
	}

	public void markFailed(String reason) {
		transitTo(DocumentStatus.FAILED);
		this.failureReason = truncate(reason);
	}

	/** 실패 재처리 또는 임베딩 모델 교체 후 재인덱싱 요청 */
	public void requestReindex() {
		transitTo(DocumentStatus.PENDING);
		this.failureReason = null;
	}

	private void transitTo(DocumentStatus next) {
		if (!status.canTransitTo(next)) {
			throw new BusinessException(DocumentErrorCode.INVALID_STATUS_TRANSITION,
				"현재 상태(" + status + ")에서 " + next + "(으)로 바꿀 수 없습니다.");
		}
		this.status = next;
	}

	private static String truncate(String reason) {
		if (reason == null || reason.length() <= MAX_REASON_LENGTH) {
			return reason;
		}
		return reason.substring(0, MAX_REASON_LENGTH);
	}

	@PrePersist
	void onCreate() {
		this.createdAt = Instant.now();
		this.updatedAt = this.createdAt;
	}

	@PreUpdate
	void onUpdate() {
		this.updatedAt = Instant.now();
	}

	public Long getId() {
		return id;
	}

	public String getTitle() {
		return title;
	}

	public DocumentType getDocType() {
		return docType;
	}

	public String getFileName() {
		return fileName;
	}

	public String getRawText() {
		return rawText;
	}

	public DocumentStatus getStatus() {
		return status;
	}

	public String getFailureReason() {
		return failureReason;
	}

	public int getChunkCount() {
		return chunkCount;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}
}
