package io.github.hoonjae95.gyeol.common.api;

import java.util.List;

/**
 * 목록 조회 응답. page는 0부터 시작한다.
 */
public record PageResponse<T>(List<T> items, int page, int size, long total) {

	public PageResponse {
		items = List.copyOf(items);
	}
}
