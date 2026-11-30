package io.github.hoonjae95.gyeol.document.index;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param enabled    스케줄 워커 사용 여부 (테스트에서는 끄고 직접 호출)
 * @param batchSize  폴링 1회에 처리할 최대 문서 수
 * @param staleAfter PROCESSING에 이 시간 이상 머문 문서는 워커 중단으로 보고 다시 선점한다
 */
@ConfigurationProperties("gyeol.indexing")
public record IndexingProperties(boolean enabled, long pollIntervalMs, int batchSize, Duration staleAfter) {
}
