package io.github.hoonjae95.gyeol.common.logging;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import jakarta.servlet.http.HttpServlet;

class TraceIdFilterTest {

	private final TraceIdFilter filter = new TraceIdFilter();

	@Test
	void 유효한_헤더의_traceId는_그대로_이어받는다() throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addHeader(TraceIdFilter.HEADER, "channel-app-12345678");
		MockHttpServletResponse response = new MockHttpServletResponse();
		AtomicReference<String> inChain = new AtomicReference<>();

		filter.doFilter(request, response, chainCapturing(inChain));

		assertThat(inChain.get()).isEqualTo("channel-app-12345678");
		assertThat(response.getHeader(TraceIdFilter.HEADER)).isEqualTo("channel-app-12345678");
		assertThat(MDC.get(TraceContext.MDC_KEY)).isNull();
	}

	@Test
	void 헤더가_없으면_32자_traceId를_생성한다() throws Exception {
		MockHttpServletResponse response = new MockHttpServletResponse();
		AtomicReference<String> inChain = new AtomicReference<>();

		filter.doFilter(new MockHttpServletRequest(), response, chainCapturing(inChain));

		assertThat(inChain.get()).hasSize(32).matches("[0-9a-f]{32}");
		assertThat(response.getHeader(TraceIdFilter.HEADER)).isEqualTo(inChain.get());
	}

	@Test
	void 로그_주입을_노린_헤더는_무시하고_새로_생성한다() throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addHeader(TraceIdFilter.HEADER, "abcdefgh\r\nINJECTED");
		AtomicReference<String> inChain = new AtomicReference<>();

		filter.doFilter(request, new MockHttpServletResponse(), chainCapturing(inChain));

		assertThat(inChain.get()).matches("[0-9a-f]{32}");
	}

	private static MockFilterChain chainCapturing(AtomicReference<String> holder) {
		return new MockFilterChain(new HttpServlet() {
			private static final long serialVersionUID = 1L;

			@Override
			protected void service(jakarta.servlet.http.HttpServletRequest req,
					jakarta.servlet.http.HttpServletResponse res) {
				holder.set(TraceContext.currentTraceId());
			}
		});
	}
}
