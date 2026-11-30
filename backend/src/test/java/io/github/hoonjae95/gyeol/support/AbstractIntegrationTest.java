package io.github.hoonjae95.gyeol.support;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * pgvector 컨테이너를 테스트 전체에서 하나만 띄워 공유한다. AI 포트는 Fake로 대체({@link FakeAiConfig}).
 */
@SpringBootTest
@ActiveProfiles("test")
@Import(FakeAiConfig.class)
public abstract class AbstractIntegrationTest {

	@ServiceConnection
	protected static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(
		DockerImageName.parse("pgvector/pgvector:pg16").asCompatibleSubstituteFor("postgres"));

	static {
		POSTGRES.start();
	}
}
