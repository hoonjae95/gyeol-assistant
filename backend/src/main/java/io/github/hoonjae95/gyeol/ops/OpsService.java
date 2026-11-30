package io.github.hoonjae95.gyeol.ops;

import java.time.Instant;

import org.springframework.stereotype.Service;

import io.github.hoonjae95.gyeol.common.api.PageResponse;
import io.github.hoonjae95.gyeol.common.error.BusinessException;
import io.github.hoonjae95.gyeol.common.error.CommonErrorCode;
import io.github.hoonjae95.gyeol.ops.dto.OpsSummary;
import io.github.hoonjae95.gyeol.ops.dto.QueryLogDetail;
import io.github.hoonjae95.gyeol.ops.dto.QueryLogItem;
import io.github.hoonjae95.gyeol.rag.RagErrorCode;

@Service
public class OpsService {

	private final OpsQueryRepository repository;
	private final OpsProperties properties;

	public OpsService(OpsQueryRepository repository, OpsProperties properties) {
		this.repository = repository;
		this.properties = properties;
	}

	public PageResponse<QueryLogItem> search(QueryLogSearch search) {
		validatePage(search.page(), search.size());
		validatePeriod(search.from(), search.to());
		return new PageResponse<>(repository.search(search), search.page(), search.size(), repository.count(search));
	}

	public QueryLogDetail detail(long id) {
		return repository.findDetail(id).orElseThrow(() -> new BusinessException(RagErrorCode.QUERY_NOT_FOUND));
	}

	public OpsSummary summary(Instant from, Instant to) {
		validatePeriod(from, to);
		return repository.summarize(from, to);
	}

	private void validatePage(int page, int size) {
		if (page < 0 || size < 1 || size > properties.maxPageSize()) {
			throw new BusinessException(CommonErrorCode.INVALID_INPUT,
				"page는 0 이상, size는 1~" + properties.maxPageSize() + " 사이여야 합니다.");
		}
	}

	private static void validatePeriod(Instant from, Instant to) {
		if (from != null && to != null && !from.isBefore(to)) {
			throw new BusinessException(CommonErrorCode.INVALID_INPUT, "조회 시작 시각은 종료 시각보다 앞서야 합니다.");
		}
	}
}
