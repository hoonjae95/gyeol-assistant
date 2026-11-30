package io.github.hoonjae95.gyeol.document.extract;

import java.io.IOException;
import java.util.Set;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

import io.github.hoonjae95.gyeol.common.error.BusinessException;
import io.github.hoonjae95.gyeol.document.DocumentErrorCode;

@Component
public class PdfTextExtractor implements TextExtractor {

	@Override
	public Set<String> extensions() {
		return Set.of("pdf");
	}

	@Override
	public String extract(byte[] content) {
		try (PDDocument pdf = Loader.loadPDF(content)) {
			PDFTextStripper stripper = new PDFTextStripper();
			stripper.setSortByPosition(true);
			return stripper.getText(pdf);
		} catch (IOException e) {
			throw new BusinessException(DocumentErrorCode.FILE_READ_FAILED, "PDF 파일을 읽을 수 없습니다.", e);
		}
	}
}
