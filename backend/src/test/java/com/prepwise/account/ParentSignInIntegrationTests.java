package com.prepwise.account;

import java.io.IOException;
import java.net.HttpCookie;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.util.List;

import com.jayway.jsonpath.JsonPath;
import com.prepwise.MutableClock;
import com.prepwise.TestClockConfiguration;
import com.prepwise.TestcontainersConfiguration;
import com.prepwise.bdd.ApiSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration tests for parent sign-in, sign-out and the parent session over HTTP.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import({ TestcontainersConfiguration.class, TestClockConfiguration.class })
class ParentSignInIntegrationTests {

	private static final String SIGN_IN = "/api/parent/sign-in";

	private static final String DASHBOARD = "/api/parent/dashboard";

	private static final String SAM_EMAIL = "sam@example.com";

	private static final String SAM_PASSWORD = "sam-chose-this-long-password";

	private final PasswordEncoder passwordEncoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();

	@Value("${local.server.port}")
	private int port;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private MutableClock clock;

	@BeforeEach
	void createSamAndAnaWithTheirChildren() {
		this.jdbc.execute("TRUNCATE parent_sign_in_failure, child, parent_account RESTART IDENTITY CASCADE");
		this.clock.setInstant(TestClockConfiguration.DEFAULT_INSTANT);
		long sam = createParent(SAM_EMAIL, SAM_PASSWORD);
		addChild(sam, "Aarav", 6);
		addChild(sam, "Maya", 4);
		long ana = createParent("ana@example.com", "ana-chose-this-long-password");
		addChild(ana, "Zoe", 5);
	}

	@Test
	void signInShowsOnlyOwnChildrenOnTheDashboard() {
		ApiSession session = new ApiSession(this.port);
		assertThat(signIn(session, SAM_EMAIL, SAM_PASSWORD).statusCode()).isEqualTo(204);
		HttpResponse<String> dashboard = session.get(DASHBOARD);
		assertThat(dashboard.statusCode()).isEqualTo(200);
		List<String> nicknames = JsonPath.read(dashboard.body(), "$.children[*].nickname");
		List<Integer> yearGroups = JsonPath.read(dashboard.body(), "$.children[*].yearGroup");
		assertThat(nicknames).containsExactly("Aarav", "Maya");
		assertThat(yearGroups).containsExactly(6, 4);
	}

	@Test
	void wrongPasswordAndUnknownEmailGetTheSameResponse() {
		HttpResponse<String> wrongPassword = signIn(new ApiSession(this.port), SAM_EMAIL, "not-sams-password");
		HttpResponse<String> unknownEmail = signIn(new ApiSession(this.port), "nobody@example.com", SAM_PASSWORD);
		assertThat(wrongPassword.statusCode()).isEqualTo(401);
		assertThat(unknownEmail.statusCode()).isEqualTo(401);
		assertThat(unknownEmail.body()).isEqualTo(wrongPassword.body());
		assertThat(detailOf(wrongPassword)).isEqualTo("Email or password is incorrect");
	}

	@Test
	void signInWithoutCsrfTokenIsForbidden() throws IOException, InterruptedException {
		HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + this.port + SIGN_IN))
			.header("Content-Type", "application/json")
			.POST(BodyPublishers.ofString(credentials(SAM_EMAIL, SAM_PASSWORD)))
			.build();
		try (HttpClient client = HttpClient.newHttpClient()) {
			assertThat(client.send(request, BodyHandlers.ofString()).statusCode()).isEqualTo(403);
		}
	}

	@Test
	void signOutEndsTheParentSession() {
		ApiSession session = new ApiSession(this.port);
		signIn(session, SAM_EMAIL, SAM_PASSWORD);
		assertThat(session.post("/api/sign-out").statusCode()).isEqualTo(204);
		HttpResponse<String> dashboard = session.get(DASHBOARD);
		assertThat(dashboard.statusCode()).isEqualTo(401);
		assertThat(detailOf(dashboard)).isEqualTo("Sign in as a parent");
	}

	@Test
	void sessionCookieIsHttpOnlyAndSameSiteLax() {
		HttpResponse<String> response = signIn(new ApiSession(this.port), SAM_EMAIL, SAM_PASSWORD);
		String sessionCookie = sessionCookieHeader(response);
		assertThat(sessionCookie).containsIgnoringCase("HttpOnly").containsIgnoringCase("SameSite=Lax");
	}

	@Test
	void signInChangesTheSessionId() {
		ApiSession session = new ApiSession(this.port);
		String first = sessionIdOf(signIn(session, SAM_EMAIL, SAM_PASSWORD));
		String second = sessionIdOf(signIn(session, SAM_EMAIL, SAM_PASSWORD));
		assertThat(second).isNotEqualTo(first);
	}

	private long createParent(String email, String password) {
		String sql = "INSERT INTO parent_account (email, password_hash, display_name) VALUES (?, ?, ?) RETURNING id";
		Long id = this.jdbc.queryForObject(sql, Long.class, email, this.passwordEncoder.encode(password), "Parent");
		assertThat(id).isNotNull();
		return id;
	}

	private void addChild(long parentId, String nickname, int yearGroup) {
		String sql = "INSERT INTO child (parent_id, nickname, year_group) VALUES (?, ?, ?)";
		this.jdbc.update(sql, parentId, nickname, yearGroup);
	}

	private static HttpResponse<String> signIn(ApiSession session, String email, String password) {
		return session.postJson(SIGN_IN, credentials(email, password));
	}

	private static String credentials(String email, String password) {
		return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
	}

	private static String detailOf(HttpResponse<String> response) {
		return JsonPath.read(response.body(), "$.detail");
	}

	private static String sessionIdOf(HttpResponse<String> response) {
		return HttpCookie.parse(sessionCookieHeader(response)).get(0).getValue();
	}

	private static String sessionCookieHeader(HttpResponse<String> response) {
		return response.headers()
			.allValues("Set-Cookie")
			.stream()
			.filter((header) -> header.startsWith("JSESSIONID="))
			.reduce((first, second) -> second)
			.orElseThrow(() -> new AssertionError("No JSESSIONID cookie was set"));
	}

}
