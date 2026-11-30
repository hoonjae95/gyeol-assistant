package io.github.hoonjae95.gyeol.document;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import io.github.hoonjae95.gyeol.common.error.BusinessException;

class DocumentTest {

	@ParameterizedTest(name = "{0} -> {1} : {2}")
	@CsvSource({
		"PENDING, PROCESSING, true", "PENDING, INDEXED, false", "PENDING, FAILED, false",
		"PROCESSING, INDEXED, true", "PROCESSING, FAILED, true", "PROCESSING, PENDING, false",
		"INDEXED, PENDING, true", "INDEXED, FAILED, false",
		"FAILED, PENDING, true", "FAILED, INDEXED, false"})
	void 상태_전이표(DocumentStatus from, DocumentStatus to, boolean allowed) {
		assertThat(from.canTransitTo(to)).isEqualTo(allowed);
	}

	@Test
	void 업로드한_문서는_PENDING이고_대기중_문서는_바로_INDEXED가_될_수_없다() {
		Document document = Document.upload("상해보험 약관", DocumentType.TERMS, "terms.md", "제1조 목적");

		assertThat(document.getStatus()).isEqualTo(DocumentStatus.PENDING);
		assertThatThrownBy(() -> document.markIndexed(3))
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException) e).getErrorCode())
			.isEqualTo(DocumentErrorCode.INVALID_STATUS_TRANSITION);
	}

	@Test
	void 실패_사유는_500자로_자르고_재처리_요청시_지운다() {
		Document document = Document.upload("FAQ", DocumentType.FAQ, "faq.txt", "Q. A.");
		document.startProcessing();
		document.markFailed("x".repeat(600));

		assertThat(document.getStatus()).isEqualTo(DocumentStatus.FAILED);
		assertThat(document.getFailureReason()).hasSize(500);

		document.requestReindex();

		assertThat(document.getStatus()).isEqualTo(DocumentStatus.PENDING);
		assertThat(document.getFailureReason()).isNull();
	}
}
