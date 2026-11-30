package io.github.hoonjae95.gyeol.document.index;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

import io.github.hoonjae95.gyeol.document.DocumentRepository;
import io.github.hoonjae95.gyeol.document.DocumentService;
import io.github.hoonjae95.gyeol.document.DocumentStatus;
import io.github.hoonjae95.gyeol.document.DocumentType;
import io.github.hoonjae95.gyeol.document.dto.DocumentResponse;
import io.github.hoonjae95.gyeol.support.AbstractIntegrationTest;
import io.github.hoonjae95.gyeol.support.FakeEmbeddingPort;

class IndexingIntegrationTest extends AbstractIntegrationTest {

	private static final String TERMS = """
			한결 든든 상해보험 약관
			제1조(목적) 이 약관은 한결생명과 계약자 사이의 권리와 의무를 정합니다.
			제5조(보험금의 청구) 보험금을 청구할 때에는 보험금 청구서와 진단서를 제출하여야 합니다.
			제6조(보험금의 지급절차) 회사는 청구 서류를 접수한 날부터 3영업일 이내에 보험금을 지급합니다.
			제12조(계약의 해지) 계약자는 계약이 소멸하기 전에 언제든지 계약을 해지할 수 있습니다.
			""";

	@Autowired
	private DocumentService documentService;
	@Autowired
	private IndexingService indexingService;
	@Autowired
	private ChunkRepository chunkRepository;
	@Autowired
	private DocumentRepository documentRepository;
	@Autowired
	private FakeEmbeddingPort embeddingPort;
	@Autowired
	private JdbcClient jdbc;

	@BeforeEach
	void clean() {
		jdbc.sql("DELETE FROM document").update();
	}

	@AfterEach
	void reset() {
		embeddingPort.setFailing(false);
	}

	@Test
	void 업로드한_문서를_워커가_처리하면_INDEXED가_되고_조항별_청크가_저장된다() {
		DocumentResponse uploaded = upload("든든 상해보험 약관");
		assertThat(uploaded.status()).isEqualTo(DocumentStatus.PENDING);

		assertThat(indexingService.indexNext()).contains(uploaded.id());

		var document = documentRepository.findById(uploaded.id()).orElseThrow();
		assertThat(document.getStatus()).isEqualTo(DocumentStatus.INDEXED);
		assertThat(document.getChunkCount()).isEqualTo(5);
		assertThat(chunkRepository.countByDocumentId(uploaded.id())).isEqualTo(5);
		assertThat(indexingService.indexNext()).isEmpty();
	}

	@Test
	void 임베딩이_실패하면_FAILED와_사유를_남기고_재처리하면_다시_INDEXED() {
		DocumentResponse uploaded = upload("실패 문서");
		embeddingPort.setFailing(true);

		indexingService.indexNext();

		var failed = documentRepository.findById(uploaded.id()).orElseThrow();
		assertThat(failed.getStatus()).isEqualTo(DocumentStatus.FAILED);
		assertThat(failed.getFailureReason()).isEqualTo("fake embedding failure");

		embeddingPort.setFailing(false);
		documentService.reindex(uploaded.id());
		indexingService.indexNext();

		assertThat(documentRepository.findById(uploaded.id()).orElseThrow().getStatus())
			.isEqualTo(DocumentStatus.INDEXED);
	}

	@Test
	void 벡터_검색과_키워드_검색은_INDEXED_문서의_관련_조항을_상위로_돌려준다() {
		upload("든든 상해보험 약관");
		indexingService.indexNext();
		String question = "보험금 청구할 때 필요한 서류";

		List<ChunkHit> byVector = chunkRepository.searchByVector(embeddingPort.embed(List.of(question)).get(0), 3);
		List<ChunkHit> byKeyword = chunkRepository.searchByKeyword(question, 0.2, 3);

		assertThat(byVector.get(0).sectionLabel()).isEqualTo("제5조(보험금의 청구)");
		assertThat(byVector.get(0).documentTitle()).isEqualTo("든든 상해보험 약관");
		assertThat(byKeyword).isNotEmpty();
		assertThat(byKeyword.get(0).sectionLabel()).isEqualTo("제5조(보험금의 청구)");
	}

	@Test
	void 동시에_선점해도_같은_문서를_두_번_잡지_않는다() throws Exception {
		upload("A");
		upload("B");
		CountDownLatch ready = new CountDownLatch(1);
		Callable<Optional<Long>> claim = () -> {
			ready.await();
			return indexingService.claim();
		};
		try (ExecutorService pool = Executors.newFixedThreadPool(4)) {
			List<Future<Optional<Long>>> futures = List.of(pool.submit(claim), pool.submit(claim),
				pool.submit(claim), pool.submit(claim));
			ready.countDown();
			List<Long> claimed = futures.stream().map(IndexingIntegrationTest::get).flatMap(Optional::stream).toList();

			assertThat(claimed).hasSize(2).doesNotHaveDuplicates();
		}
	}

	private DocumentResponse upload(String title) {
		return documentService.upload(title, DocumentType.TERMS, "terms.md", TERMS.getBytes(StandardCharsets.UTF_8));
	}

	private static Optional<Long> get(Future<Optional<Long>> future) {
		try {
			return future.get();
		} catch (Exception e) {
			throw new IllegalStateException(e);
		}
	}
}
