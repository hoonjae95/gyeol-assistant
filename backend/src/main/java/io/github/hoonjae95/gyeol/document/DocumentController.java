package io.github.hoonjae95.gyeol.document;

import java.io.IOException;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import io.github.hoonjae95.gyeol.common.api.ApiResponse;
import io.github.hoonjae95.gyeol.common.error.BusinessException;
import io.github.hoonjae95.gyeol.document.dto.DocumentResponse;

/**
 * 운영자용 문서 관리 API.
 */
@RestController
@RequestMapping("/api/v1/admin/documents")
public class DocumentController {

	private final DocumentService documentService;

	public DocumentController(DocumentService documentService) {
		this.documentService = documentService;
	}

	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@ResponseStatus(HttpStatus.CREATED)
	public ApiResponse<DocumentResponse> upload(@Valid @ModelAttribute
	UploadForm form,
			@RequestPart("file")
			MultipartFile file) {
		try {
			return ApiResponse.ok(
				documentService.upload(form.title(), form.docType(), file.getOriginalFilename(), file.getBytes()));
		} catch (IOException e) {
			throw new BusinessException(DocumentErrorCode.FILE_READ_FAILED,
				DocumentErrorCode.FILE_READ_FAILED.defaultMessage(), e);
		}
	}

	@GetMapping
	public ApiResponse<List<DocumentResponse>> list() {
		return ApiResponse.ok(documentService.list());
	}

	@PostMapping("/{id}/reindex")
	public ApiResponse<DocumentResponse> reindex(@PathVariable
	long id) {
		return ApiResponse.ok(documentService.reindex(id));
	}

	public record UploadForm(@NotBlank(message = "제목을 입력해 주세요.") @Size(max = 200)
	String title,
			@NotNull(message = "문서 유형을 선택해 주세요.")
			DocumentType docType) {
	}
}
