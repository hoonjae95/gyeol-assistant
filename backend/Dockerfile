# 백엔드 이미지: Gradle로 빌드 → JRE만 담은 실행 이미지
FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY gradlew settings.gradle build.gradle ./
COPY gradle gradle
# 의존성만 먼저 받아 두어 소스만 바뀐 재빌드에서는 이 레이어를 재사용한다
RUN ./gradlew --no-daemon -q dependencies > /dev/null
COPY config config
COPY src src
# 테스트·정적분석은 CI에서 강제하므로 이미지 빌드에서는 실행 가능한 jar만 만든다
RUN ./gradlew --no-daemon -q bootJar \
	&& find build/libs -name '*.jar' ! -name '*-plain.jar' -exec cp {} /src/app.jar \;

FROM eclipse-temurin:21-jre
RUN groupadd --system app && useradd --system --gid app --no-create-home app
WORKDIR /app
COPY --from=build /src/app.jar app.jar
USER app
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
