package io.github.hoonjae95.gyeol.ops;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param defaultPageSize 목록 기본 크기
 * @param maxPageSize     목록 최대 크기(과도한 조회 방지)
 */
@ConfigurationProperties(prefix = "gyeol.ops")
public record OpsProperties(int defaultPageSize, int maxPageSize) {
}
