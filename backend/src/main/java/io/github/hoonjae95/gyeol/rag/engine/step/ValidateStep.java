package io.github.hoonjae95.gyeol.rag.engine.step;

import org.springframework.stereotype.Component;

import io.github.hoonjae95.gyeol.rag.engine.RagContext;
import io.github.hoonjae95.gyeol.rag.engine.RagProperties;
import io.github.hoonjae95.gyeol.rag.engine.RagResultCode;
import io.github.hoonjae95.gyeol.rag.engine.RagStep;
import io.github.hoonjae95.gyeol.rag.guard.InjectionDetector;
import io.github.hoonjae95.gyeol.rag.guard.PiiMasker;

/**
 * 개인정보 마스킹 + 인젝션 의심 차단. 길이·공백 검증은 API 입력 검증(@Valid)에서 끝낸다.
 */
@Component
public class ValidateStep implements RagStep {

	private final PiiMasker piiMasker;
	private final InjectionDetector injectionDetector;
	private final String blockedMessage;

	public ValidateStep(PiiMasker piiMasker, InjectionDetector injectionDetector, RagProperties properties) {
		this.piiMasker = piiMasker;
		this.injectionDetector = injectionDetector;
		this.blockedMessage = properties.messages().blockedInput();
	}

	@Override
	public String name() {
		return "validate";
	}

	@Override
	public void apply(RagContext context) {
		String masked = piiMasker.mask(context.question().strip());
		context.setMaskedQuestion(masked);
		if (injectionDetector.isSuspicious(masked)) {
			context.complete(RagResultCode.BLOCKED_INPUT, blockedMessage);
		}
	}
}
