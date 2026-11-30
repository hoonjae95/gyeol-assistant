package io.github.hoonjae95.gyeol.document;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.hoonjae95.gyeol.common.error.BusinessException;
import io.github.hoonjae95.gyeol.document.dto.DocumentResponse;
import io.github.hoonjae95.gyeol.document.extract.TextExtractorRegistry;

@Service
public class DocumentService {

	private static final Logger LOG = LoggerFactory.getLogger(DocumentService.class);

	private final DocumentRepository documentRepository;
	private final TextExtractorRegistry extractorRegistry;

	public DocumentService(DocumentRepository documentRepository, TextExtractorRegistry extractorRegistry) {
		this.documentRepository = documentRepository;
		this.extractorRegistry = extractorRegistry;
	}

	/** 텍스트를 즉시 추출해 PENDING으로 저장한다. 임베딩은 IndexingWorker가 비동기로 처리한다. */
	@Transactional
	public DocumentResponse upload(String title, DocumentType docType, String fileName, byte[] content) {
		String rawText = extractorRegistry.extract(fileName, content);
		Document saved = documentRepository.save(Document.upload(title, docType, fileName, rawText));
		Long id = saved.getId();
		int length = rawText.length();
		LOG.info("document uploaded id={} type={} chars={}", id, docType, length);
		return DocumentResponse.from(saved);
	}

	@Transactional(readOnly = true)
	public List<DocumentResponse> list() {
		return documentRepository.findAllByOrderByIdDesc().stream().map(DocumentResponse::from).toList();
	}

	@Transactional
	public DocumentResponse reindex(long id) {
		Document document = documentRepository.findById(id)
			.orElseThrow(() -> new BusinessException(DocumentErrorCode.DOCUMENT_NOT_FOUND));
		document.requestReindex();
		return DocumentResponse.from(document);
	}
}
