package io.github.hoonjae95.gyeol.rag;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import io.github.hoonjae95.gyeol.common.api.ApiResponse;
import io.github.hoonjae95.gyeol.rag.ChatService.FeedbackRating;
import io.github.hoonjae95.gyeol.rag.dto.ChatResponse;

/**
 * 고객용 상담 API (비로그인).
 */
@RestController
@RequestMapping("/api/v1/chat")
public class ChatController {

	private final ChatService chatService;

	public ChatController(ChatService chatService) {
		this.chatService = chatService;
	}

	@PostMapping
	public ApiResponse<ChatResponse> ask(@Valid @RequestBody
	AskRequest request) {
		return ApiResponse.ok(chatService.ask(request.question()));
	}

	@PostMapping("/{queryId}/feedback")
	public ApiResponse<Void> feedback(@PathVariable
	long queryId, @Valid @RequestBody
	FeedbackRequest request) {
		chatService.feedback(queryId, request.rating(), request.comment());
		return ApiResponse.ok(null);
	}

	public record AskRequest(
			@NotBlank(message = "질문을 입력해 주세요.") @Size(max = 500, message = "질문은 500자 이내로 입력해 주세요.")
			String question) {
	}

	public record FeedbackRequest(@NotNull(message = "평가를 선택해 주세요.")
	FeedbackRating rating,
			@Size(max = 500)
			String comment) {
	}
}
