package io.github.hoonjae95.gyeol.ops;

import java.time.Instant;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.github.hoonjae95.gyeol.common.api.ApiResponse;
import io.github.hoonjae95.gyeol.common.api.PageResponse;
import io.github.hoonjae95.gyeol.ops.dto.OpsSummary;
import io.github.hoonjae95.gyeol.ops.dto.QueryLogDetail;
import io.github.hoonjae95.gyeol.ops.dto.QueryLogItem;
import io.github.hoonjae95.gyeol.rag.ChatService.FeedbackRating;
import io.github.hoonjae95.gyeol.rag.engine.RagResultCode;

/**
 * 운영자용 질의 로그·통계 조회 API. 시각 파라미터는 ISO-8601(예: 2026-11-30T00:00:00Z).
 */
@RestController
@RequestMapping("/api/v1/admin")
public class OpsController {

	private final OpsService opsService;
	private final OpsProperties properties;

	public OpsController(OpsService opsService, OpsProperties properties) {
		this.opsService = opsService;
		this.properties = properties;
	}

	@GetMapping("/query-logs")
	public ApiResponse<PageResponse<QueryLogItem>> queryLogs(@RequestParam(required = false)
	Instant from, @RequestParam(required = false)
	Instant to, @RequestParam(required = false)
	RagResultCode resultCode, @RequestParam(required = false)
	FeedbackRating rating, @RequestParam(defaultValue = "0")
	int page, @RequestParam(required = false)
	Integer size) {
		int pageSize = size == null ? properties.defaultPageSize() : size;
		return ApiResponse.ok(opsService.search(new QueryLogSearch(from, to, resultCode, rating, page, pageSize)));
	}

	@GetMapping("/query-logs/{id}")
	public ApiResponse<QueryLogDetail> queryLog(@PathVariable
	long id) {
		return ApiResponse.ok(opsService.detail(id));
	}

	@GetMapping("/stats/summary")
	public ApiResponse<OpsSummary> summary(@RequestParam(required = false)
	Instant from, @RequestParam(required = false)
	Instant to) {
		return ApiResponse.ok(opsService.summary(from, to));
	}
}
