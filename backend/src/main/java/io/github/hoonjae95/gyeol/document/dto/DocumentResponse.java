package io.github.hoonjae95.gyeol.document.dto;

import java.time.Instant;

import io.github.hoonjae95.gyeol.document.Document;
import io.github.hoonjae95.gyeol.document.DocumentStatus;
import io.github.hoonjae95.gyeol.document.DocumentType;

public record DocumentResponse(long id, String title, DocumentType docType, String fileName, DocumentStatus status,
		String failureReason, int chunkCount, Instant createdAt, Instant updatedAt) {

	public static DocumentResponse from(Document document) {
		return new DocumentResponse(document.getId(), document.getTitle(), document.getDocType(),
			document.getFileName(), document.getStatus(), document.getFailureReason(), document.getChunkCount(),
			document.getCreatedAt(), document.getUpdatedAt());
	}
}
