package io.github.hoonjae95.gyeol.document.index;

import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import io.github.hoonjae95.gyeol.common.error.BusinessException;
import io.github.hoonjae95.gyeol.document.Document;
import io.github.hoonjae95.gyeol.document.DocumentErrorCode;
import io.github.hoonjae95.gyeol.document.DocumentRepository;
import io.github.hoonjae95.gyeol.document.chunk.Chunk;
import io.github.hoonjae95.gyeol.document.chunk.Chunker;
import io.github.hoonjae95.gyeol.rag.ai.AiException;
import io.github.hoonjae95.gyeol.rag.ai.EmbeddingPort;

/**
 * 문서 1건 인덱싱: 선점 → 청크 분할 → 임베딩 → 저장·상태 전이.
 * 임베딩(외부 호출, 수 초)은 트랜잭션 밖에서 하고, DB 반영만 짧은 트랜잭션으로 묶는다.
 */
@Service
public class IndexingService {

	private static final Logger LOG = LoggerFactory.getLogger(IndexingService.class);

	/**
	 * PENDING(또는 오래 멈춘 PROCESSING) 문서 1건을 PROCESSING으로 원자적으로 선점한다.
	 * FOR UPDATE SKIP LOCKED: 워커가 여러 대여도 같은 문서를 두 번 처리하지 않는다.
	 */
	private static final String CLAIM_SQL = """
			UPDATE document SET status = 'PROCESSING', updated_at = now(), version = version + 1
			WHERE id = (
			    SELECT id FROM document
			    WHERE status = 'PENDING'
			       OR (status = 'PROCESSING' AND updated_at < now() - make_interval(secs => :staleSeconds))
			    ORDER BY id
			    LIMIT 1
			    FOR UPDATE SKIP LOCKED)
			RETURNING id""";

	private final JdbcClient jdbc;
	private final DocumentRepository documentRepository;
	private final ChunkRepository chunkRepository;
	private final Chunker chunker;
	private final EmbeddingPort embeddingPort;
	private final TransactionTemplate transactionTemplate;
	private final IndexingProperties properties;

	public IndexingService(JdbcClient jdbc, DocumentRepository documentRepository, ChunkRepository chunkRepository,
			Chunker chunker, EmbeddingPort embeddingPort, TransactionTemplate transactionTemplate,
			IndexingProperties properties) {
		this.jdbc = jdbc;
		this.documentRepository = documentRepository;
		this.chunkRepository = chunkRepository;
		this.chunker = chunker;
		this.embeddingPort = embeddingPort;
		this.transactionTemplate = transactionTemplate;
		this.properties = properties;
	}

	/** @return 처리한 문서 id. 처리할 문서가 없으면 empty */
	public Optional<Long> indexNext() {
		Optional<Long> claimed = claim();
		claimed.ifPresent(this::index);
		return claimed;
	}

	Optional<Long> claim() {
		return jdbc.sql(CLAIM_SQL)
			.param("staleSeconds", properties.staleAfter().toSeconds())
			.query(Long.class)
			.optional();
	}

	/** 예상 못 한 오류도 FAILED로 남겨야 워커가 같은 문서를 붙잡고 멈추지 않으므로 RuntimeException을 잡는다. */
	@SuppressWarnings("PMD.AvoidCatchingGenericException")
	private void index(long documentId) {
		long start = System.nanoTime();
		try {
			String rawText = findDocument(documentId).getRawText();
			List<Chunk> chunks = chunker.split(rawText);
			List<float[]> embeddings = embeddingPort.embed(chunks.stream().map(Chunk::content).toList());
			transactionTemplate.executeWithoutResult(status -> {
				chunkRepository.replaceAll(documentId, chunks, embeddings);
				findDocument(documentId).markIndexed(chunks.size());
			});
			long elapsedMs = (System.nanoTime() - start) / 1_000_000;
			int chunkCount = chunks.size();
			LOG.info("document indexed id={} chunks={} elapsedMs={}", documentId, chunkCount, elapsedMs);
		} catch (AiException | BusinessException e) {
			markFailed(documentId, e.getMessage());
		} catch (RuntimeException e) {
			LOG.error("document indexing failed id={}", documentId, e);
			markFailed(documentId, "내부 오류: " + e.getClass().getSimpleName());
		}
	}

	private void markFailed(long documentId, String reason) {
		LOG.warn("document indexing failed id={} reason={}", documentId, reason);
		transactionTemplate.executeWithoutResult(status -> findDocument(documentId).markFailed(reason));
	}

	private Document findDocument(long documentId) {
		return documentRepository.findById(documentId)
			.orElseThrow(() -> new BusinessException(DocumentErrorCode.DOCUMENT_NOT_FOUND));
	}
}
