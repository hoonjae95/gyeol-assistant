package io.github.hoonjae95.gyeol.rag.guard;

import java.util.List;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

/**
 * 고객 질문의 개인정보 마스킹. 마스킹본만 로그·DB·외부 LLM으로 보낸다(원문은 요청 처리 중 메모리에만 존재).
 * 카드번호(16자리)를 먼저 처리해 주민번호(13자리) 패턴에 일부가 잘못 걸리는 것을 막는다.
 */
@Component
public class PiiMasker {

	private static final List<Rule> RULES = List.of(
		new Rule(Pattern.compile("\\b\\d{4}[- ]?\\d{4}[- ]?\\d{4}[- ]?\\d{4}\\b"), "[카드번호]"),
		new Rule(Pattern.compile("\\b\\d{6}[- ]?[1-8]\\d{6}\\b"), "[주민등록번호]"),
		new Rule(Pattern.compile("\\b01[016789][- ]?\\d{3,4}[- ]?\\d{4}\\b"), "[전화번호]"),
		new Rule(Pattern.compile("[\\w.+-]+@[\\w-]+\\.[\\w.]+"), "[이메일]"));

	public String mask(String text) {
		String masked = text;
		for (Rule rule : RULES) {
			masked = rule.pattern().matcher(masked).replaceAll(rule.replacement());
		}
		return masked;
	}

	private record Rule(Pattern pattern, String replacement) {
	}
}
