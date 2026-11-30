package io.github.hoonjae95.gyeol.rag.ai;

import java.net.http.HttpClient;

import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * 타임아웃이 설정된 RestClient를 만든다. 타임아웃 없는 외부 호출을 막기 위해 AI 어댑터는 반드시 이 팩토리를 쓴다.
 */
@Component
public class AiHttpClientFactory {

	private final AiProperties.Http http;

	public AiHttpClientFactory(AiProperties properties) {
		this.http = properties.http();
	}

	/** HttpClient는 RestClient(싱글턴 빈)가 애플리케이션 수명 동안 계속 쓰므로 여기서 닫지 않는다. */
	@SuppressWarnings("PMD.CloseResource")
	public RestClient create(String baseUrl) {
		HttpClient httpClient = HttpClient.newBuilder().connectTimeout(http.connectTimeout()).build();
		JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
		requestFactory.setReadTimeout(http.readTimeout());
		return RestClient.builder().baseUrl(baseUrl).requestFactory(requestFactory).build();
	}
}
