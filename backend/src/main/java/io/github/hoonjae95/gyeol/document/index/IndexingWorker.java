package io.github.hoonjae95.gyeol.document.index;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 업로드 API와 인덱싱(임베딩)을 분리하는 비동기 워커. 업로드는 즉시 PENDING으로 응답하고,
 * 이 워커가 주기적으로 대기 문서를 선점해 처리한다.
 */
@Component
@ConditionalOnProperty(name = "gyeol.indexing.enabled", havingValue = "true")
public class IndexingWorker {

	private final IndexingService indexingService;
	private final IndexingProperties properties;

	public IndexingWorker(IndexingService indexingService, IndexingProperties properties) {
		this.indexingService = indexingService;
		this.properties = properties;
	}

	@Scheduled(fixedDelayString = "${gyeol.indexing.poll-interval-ms}")
	public void poll() {
		for (int i = 0; i < properties.batchSize(); i++) {
			if (indexingService.indexNext().isEmpty()) {
				return;
			}
		}
	}
}
