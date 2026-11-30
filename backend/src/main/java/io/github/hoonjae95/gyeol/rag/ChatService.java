package io.github.hoonjae95.gyeol.rag;

import org.springframework.stereotype.Service;

import io.github.hoonjae95.gyeol.common.error.BusinessException;
import io.github.hoonjae95.gyeol.common.logging.TraceContext;
import io.github.hoonjae95.gyeol.rag.dto.ChatResponse;
import io.github.hoonjae95.gyeol.rag.engine.RagContext;
import io.github.hoonjae95.gyeol.rag.engine.RagEngine;
import io.github.hoonjae95.gyeol.rag.log.QueryLogRepository;

@Service
public class ChatService {

	private final RagEngine ragEngine;
	private final QueryLogRepository queryLogRepository;

	public ChatService(RagEngine ragEngine, QueryLogRepository queryLogRepository) {
		this.ragEngine = ragEngine;
		this.queryLogRepository = queryLogRepository;
	}

	public ChatResponse ask(String question) {
		// 요청 밖에서 호출되면 MDC에 traceId가 없다. 그대로 두면 질의 로그(trace_id NOT NULL) 저장이 실패하므로 새로 만든다.
		String traceId = TraceContext.currentTraceId();
		return ChatResponse.from(ragEngine
			.run(new RagContext(traceId == null ? TraceContext.newTraceId() : traceId, question)));
	}

	public void feedback(long queryId, FeedbackRating rating, String comment) {
		if (!queryLogRepository.exists(queryId)) {
			throw new BusinessException(RagErrorCode.QUERY_NOT_FOUND);
		}
		if (!queryLogRepository.insertFeedback(queryId, rating.name(), comment)) {
			throw new BusinessException(RagErrorCode.FEEDBACK_ALREADY_EXISTS);
		}
	}

	public enum FeedbackRating {
		UP, DOWN
	}
}
