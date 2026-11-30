package io.github.hoonjae95.gyeol.document.extract;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;

import io.github.hoonjae95.gyeol.common.error.BusinessException;
import io.github.hoonjae95.gyeol.document.DocumentErrorCode;

class TextExtractorRegistryTest {

	private final TextExtractorRegistry registry = new TextExtractorRegistry(
		List.of(new PlainTextExtractor(), new PdfTextExtractor()));

	@Test
	void 마크다운은_UTF8로_읽고_BOM과_앞뒤_공백을_제거한다() {
		byte[] content = "﻿  ## 보험금 청구  \n".getBytes(StandardCharsets.UTF_8);

		assertThat(registry.extract("FAQ.MD", content)).isEqualTo("## 보험금 청구");
	}

	@Test
	void PDF_텍스트를_추출한다() throws IOException {
		assertThat(registry.extract("terms.pdf", pdfWith("Article 1 Purpose"))).contains("Article 1 Purpose");
	}

	@Test
	void 지원하지_않는_확장자는_D003() {
		assertThatThrownBy(() -> registry.extract("malware.exe", new byte[] {1}))
			.isInstanceOfSatisfying(BusinessException.class,
				e -> assertThat(e.getErrorCode()).isEqualTo(DocumentErrorCode.UNSUPPORTED_FILE_TYPE));
	}

	@Test
	void 내용이_비어_있으면_D004() {
		assertThatThrownBy(() -> registry.extract("empty.txt", "  \n ".getBytes(StandardCharsets.UTF_8)))
			.isInstanceOfSatisfying(BusinessException.class,
				e -> assertThat(e.getErrorCode()).isEqualTo(DocumentErrorCode.EMPTY_DOCUMENT));
	}

	private static byte[] pdfWith(String text) throws IOException {
		try (PDDocument pdf = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
			PDPage page = new PDPage();
			pdf.addPage(page);
			try (PDPageContentStream stream = new PDPageContentStream(pdf, page)) {
				stream.beginText();
				stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
				stream.newLineAtOffset(50, 700);
				stream.showText(text);
				stream.endText();
			}
			pdf.save(out);
			return out.toByteArray();
		}
	}
}
