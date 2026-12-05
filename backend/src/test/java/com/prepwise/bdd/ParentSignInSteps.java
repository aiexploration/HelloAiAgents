package com.prepwise.bdd;

import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.jayway.jsonpath.JsonPath;
import com.prepwise.MutableClock;
import com.prepwise.TestClockConfiguration;
import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Steps for {@code features/account/parent-sign-in.feature}. Accounts and children are
 * set up directly in the database; everything a parent does goes through the HTTP API.
 */
public class ParentSignInSteps {

	private static final ZoneId UK = ZoneId.of("Europe/London");

	private static final DateTimeFormatter UK_TIME = DateTimeFormatter.ofPattern("d MMMM uuuu HH:mm", Locale.UK);

	private static final Pattern CHILD = Pattern.compile("(\\p{L}+) in Year (\\d+)");

	private static final Pattern NAME_LIST_SEPARATOR = Pattern.compile("\\s*,\\s*|\\s+and\\s+");

	private static final String WRONG_PASSWORD = "definitely-not-the-password";

	private static final String SIGN_IN_PATH = "/api/parent/sign-in";

	private static final String SIGN_OUT_PATH = "/api/sign-out";

	private static final String DASHBOARD_PATH = "/api/parent/dashboard";

	private static final String SIGN_IN_AS_PARENT = "Sign in as a parent";

	private final int port;

	private final JdbcTemplate jdbc;

	private final MutableClock clock;

	private final PasswordEncoder passwordEncoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();

	private final Map<String, Long> parentIds = new HashMap<>();

	private final Map<String, String> passwords = new HashMap<>();

	private ApiSession session;

	private Instant now = TestClockConfiguration.DEFAULT_INSTANT;

	public ParentSignInSteps(@Value("${local.server.port}") int port, JdbcTemplate jdbc, MutableClock clock) {
		this.port = port;
		this.jdbc = jdbc;
		this.clock = clock;
		this.session = new ApiSession(port);
	}

	@Before
	public void resetDatabaseAndClock() {
		this.jdbc.execute("TRUNCATE parent_sign_in_failure, child, parent_account RESTART IDENTITY CASCADE");
		this.clock.setInstant(TestClockConfiguration.DEFAULT_INSTANT);
	}

	@Given("{word} has a parent account with email {string} and a password he/she chose")
	public void hasParentAccountWithChosenPassword(String name, String email) {
		createParentAccount(name, email, name + "-chose-this-long-password");
	}

	@Given("{word} has a parent account with email {string}")
	public void hasParentAccount(String name, String email) {
		createParentAccount(name, email, UUID.randomUUID().toString());
	}

	// Strict so that "Sam's children are unchanged" and similar steps stay free for others.
	@Given("^(\\p{L}+)'s children are (\\p{L}+ in Year \\d+(?:(?:, | and )\\p{L}+ in Year \\d+)*)$")
	public void childrenAre(String parent, String children) {
		Long parentId = this.parentIds.get(parent);
		assertThat(parentId).as("parent account for %s", parent).isNotNull();
		Matcher matcher = CHILD.matcher(children);
		int count = 0;
		while (matcher.find()) {
			this.jdbc.update("INSERT INTO child (parent_id, nickname, year_group) VALUES (?, ?, ?)", parentId,
					matcher.group(1), Integer.parseInt(matcher.group(2)));
			count++;
		}
		assertThat(count).as("children in '%s'", children).isPositive();
	}

	// The date and time decide; the day name is not checked because several scenarios
	// say "Tuesday 21 October 2026", which is a Wednesday (raised for SM in SCRUM-32).
	@Given("^it is \\p{L}+ (\\d{1,2} \\p{L}+ \\d{4}) at (\\d{2}:\\d{2})$")
	public void itIs(String date, String time) {
		this.now = LocalDateTime.parse(date + " " + time, UK_TIME).atZone(UK).toInstant();
		this.clock.setInstant(this.now);
	}

	@Given("someone has entered a wrong password for {string} {int} times in the last {int} minutes")
	public void someoneHasEnteredWrongPasswords(String email, int times, int minutes) {
		assertThat(times).as("wrong passwords must fit in the window").isLessThan(minutes);
		Instant lastAttempt = this.now.minus(Duration.ofMinutes(1));
		enterWrongPasswords(email, times, lastAttempt);
		this.clock.setInstant(this.now);
	}

	@Given("sign-in for {string} was paused at {int}:{int} after {int} wrong passwords")
	public void signInWasPaused(String email, int hour, int minute, int times) {
		LocalDate today = LocalDate.ofInstant(this.now, UK);
		Instant pausedAt = today.atTime(LocalTime.of(hour, minute)).atZone(UK).toInstant();
		assertThat(pausedAt).as("pause time must be before now").isBefore(this.now);
		enterWrongPasswords(email, times, pausedAt);
		this.clock.setInstant(this.now);
	}

	// Not a {word} expression: it would also match "nobody is signed in".
	@Given("^(?!nobody )(\\p{L}+) is signed in$")
	public void isSignedIn(String name) {
		HttpResponse<String> response = signIn(emailOf(name), passwordOf(name));
		assertThat(response.statusCode()).as("sign-in response: %s", response.body()).isEqualTo(204);
	}

	@Given("nobody is signed in")
	public void nobodyIsSignedIn() {
		this.session = new ApiSession(this.port);
	}

	@When("{word} signs in with email {string} and his/her password")
	public void signsInWithTheirPassword(String name, String email) {
		signIn(email, passwordOf(name));
	}

	@When("someone signs in with email {string} and password {string}")
	public void someoneSignsIn(String email, String password) {
		signIn(email, password);
	}

	@When("{word} signs out")
	public void signsOut(String name) {
		this.session.post(SIGN_OUT_PATH);
	}

	@When("someone opens the parent dashboard")
	public void someoneOpensTheParentDashboard() {
		this.session.get(DASHBOARD_PATH);
	}

	@Then("he/she sees the parent dashboard")
	public void seesTheParentDashboard() {
		HttpResponse<String> signIn = this.session.lastResponse();
		assertThat(signIn.statusCode()).as("sign-in response: %s", signIn.body()).isEqualTo(204);
		HttpResponse<String> dashboard = this.session.get(DASHBOARD_PATH);
		assertThat(dashboard.statusCode()).as("dashboard response: %s", dashboard.body()).isEqualTo(200);
	}

	@Then("^the dashboard shows (.+)$")
	public void theDashboardShows(String names) {
		HttpResponse<String> dashboard = this.session.get(DASHBOARD_PATH);
		assertThat(dashboard.statusCode()).as("dashboard response: %s", dashboard.body()).isEqualTo(200);
		List<String> nicknames = JsonPath.read(dashboard.body(), "$.children[*].nickname");
		assertThat(nicknames).containsExactlyInAnyOrderElementsOf(splitNames(names));
	}

	@Then("he/she/they see(s) the message {string}")
	public void seesTheMessage(String message) {
		HttpResponse<String> response = this.session.lastResponse();
		assertThat(response.headers().firstValue("Content-Type")).hasValueSatisfying(
				(contentType) -> assertThat(contentType).startsWith("application/problem+json"));
		assertThat(detailOf(response)).isEqualTo(message);
	}

	@Then("he/she/they is/are not signed in")
	public void isNotSignedIn() {
		HttpResponse<String> dashboard = this.session.get(DASHBOARD_PATH);
		assertThat(dashboard.statusCode()).as("dashboard response: %s", dashboard.body()).isEqualTo(401);
	}

	@Then("he/she sees the welcome screen")
	public void seesTheWelcomeScreen() {
		HttpResponse<String> signOut = this.session.lastResponse();
		assertThat(signOut.statusCode()).as("sign-out response: %s", signOut.body()).isEqualTo(204);
	}

	@Then("opening the parent dashboard asks him/her to sign in")
	public void openingTheParentDashboardAsksToSignIn() {
		assertAskedToSignInAsParent(this.session.get(DASHBOARD_PATH));
	}

	@Then("they are asked to sign in as a parent")
	public void theyAreAskedToSignInAsAParent() {
		assertAskedToSignInAsParent(this.session.lastResponse());
	}

	private void createParentAccount(String name, String email, String password) {
		Long id = this.jdbc.queryForObject(
				"INSERT INTO parent_account (email, password_hash, display_name) VALUES (?, ?, ?) RETURNING id",
				Long.class, email.trim().toLowerCase(Locale.ROOT), this.passwordEncoder.encode(password), name);
		this.parentIds.put(name, id);
		this.passwords.put(name, password);
	}

	private void enterWrongPasswords(String email, int times, Instant lastAttempt) {
		for (int attempt = times - 1; attempt >= 0; attempt--) {
			this.clock.setInstant(lastAttempt.minus(Duration.ofMinutes(attempt)));
			HttpResponse<String> response = signIn(email, WRONG_PASSWORD);
			assertThat(response.statusCode()).as("wrong-password response: %s", response.body()).isIn(401, 429);
		}
	}

	private HttpResponse<String> signIn(String email, String password) {
		String body = "{\"email\":" + jsonString(email) + ",\"password\":" + jsonString(password) + "}";
		return this.session.postJson(SIGN_IN_PATH, body);
	}

	private String emailOf(String name) {
		Long id = this.parentIds.get(name);
		assertThat(id).as("parent account for %s", name).isNotNull();
		return this.jdbc.queryForObject("SELECT email FROM parent_account WHERE id = ?", String.class, id);
	}

	private String passwordOf(String name) {
		String password = this.passwords.get(name);
		assertThat(password).as("password for %s", name).isNotNull();
		return password;
	}

	private void assertAskedToSignInAsParent(HttpResponse<String> response) {
		assertThat(response.statusCode()).as("response: %s", response.body()).isEqualTo(401);
		assertThat(detailOf(response)).isEqualTo(SIGN_IN_AS_PARENT);
	}

	private static String detailOf(HttpResponse<String> response) {
		return JsonPath.read(response.body(), "$.detail");
	}

	private static List<String> splitNames(String names) {
		List<String> result = new ArrayList<>();
		for (String name : NAME_LIST_SEPARATOR.split(names.trim())) {
			if (!name.isEmpty()) {
				result.add(name);
			}
		}
		return result;
	}

	private static String jsonString(String value) {
		StringBuilder json = new StringBuilder("\"");
		for (char ch : value.toCharArray()) {
			switch (ch) {
				case '"' -> json.append("\\\"");
				case '\\' -> json.append("\\\\");
				default -> {
					if (ch < 0x20) {
						json.append(String.format("\\u%04x", (int) ch));
					}
					else {
						json.append(ch);
					}
				}
			}
		}
		return json.append('"').toString();
	}

}
