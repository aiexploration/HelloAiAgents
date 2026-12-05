# Backend image (SCRUM-31). Tests are not run here: the Backend CI job runs `./mvnw verify`
# (unit tests, Cucumber, Testcontainers) on every change, so the image build only packages.

FROM eclipse-temurin:25-jdk AS build
WORKDIR /workspace
# The hand-written mvnw downloads Maven with curl or wget; install curl only if the image lacks both.
RUN if ! command -v curl >/dev/null && ! command -v wget >/dev/null; then \
		apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/*; \
	fi
# Wrapper and pom first, so the dependency layer is reused until pom.xml changes.
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN ./mvnw -B -ntp dependency:go-offline
COPY src src
RUN ./mvnw -B -ntp -DskipTests package

FROM eclipse-temurin:25-jre
RUN groupadd --system prepwise \
	&& useradd --system --gid prepwise --no-create-home --shell /usr/sbin/nologin prepwise
WORKDIR /app
COPY --from=build /workspace/target/prepwise-backend-*.jar app.jar
USER prepwise
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
