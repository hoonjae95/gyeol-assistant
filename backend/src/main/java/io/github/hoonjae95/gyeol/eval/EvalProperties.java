package io.github.hoonjae95.gyeol.eval;

import java.nio.file.Path;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 검색 평가 설정 (eval 프로파일에서만 사용).
 *
 * @param questionsPath 평가셋 YAML 경로
 * @param resultsDir    결과 마크다운을 쓸 폴더
 * @param ks            Hit@k를 낼 k 목록
 */
@ConfigurationProperties(prefix = "gyeol.eval")
public record EvalProperties(Path questionsPath, Path resultsDir, List<Integer> ks) {

	public EvalProperties {
		ks = ks == null ? List.of() : List.copyOf(ks);
	}
}
