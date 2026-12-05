package com.prepwise.bdd;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.HttpCookie;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublisher;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.List;

/**
 * A browser-like HTTP session against the running application: it keeps cookies between
 * requests and sends the CSRF token the way the PWA does. One instance represents one
 * person at one device, so a fresh instance means nobody is signed in.
 */
public final class ApiSession {

	private static final String CSRF_COOKIE = "XSRF-TOKEN";

	private static final String CSRF_HEADER = "X-XSRF-TOKEN";

	private static final Duration TIMEOUT = Duration.ofSeconds(10);

	private final String baseUrl;

	private final CookieManager cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);

	private final HttpClient client;

	private HttpResponse<String> lastResponse;

	public ApiSession(int port) {
		this.baseUrl = "http://localhost:" + port;
		this.client = HttpClient.newBuilder()
			.cookieHandler(this.cookies)
			.connectTimeout(TIMEOUT)
			.followRedirects(HttpClient.Redirect.NEVER)
			.build();
	}

	/**
	 * Send a {@code GET} request and remember the response.
	 * @param path the request path, for example {@code /api/parent/dashboard}
	 * @return the response
	 */
	public HttpResponse<String> get(String path) {
		return send(request(path).GET().build());
	}

	/**
	 * Send a {@code POST} request with a JSON body, after fetching a fresh CSRF token,
	 * and remember the response.
	 * @param path the request path
	 * @param json the JSON body
	 * @return the response
	 */
	public HttpResponse<String> postJson(String path, String json) {
		return post(path, "application/json", BodyPublishers.ofString(json));
	}

	/**
	 * Send a {@code POST} request without a body, after fetching a fresh CSRF token, and
	 * remember the response.
	 * @param path the request path
	 * @return the response
	 */
	public HttpResponse<String> post(String path) {
		return post(path, null, BodyPublishers.noBody());
	}

	/**
	 * Return the most recent response received by this session.
	 * @return the last response
	 */
	public HttpResponse<String> lastResponse() {
		if (this.lastResponse == null) {
			throw new IllegalStateException("No request has been sent in this session yet");
		}
		return this.lastResponse;
	}

	private HttpResponse<String> post(String path, String contentType, BodyPublisher body) {
		String csrfToken = fetchCsrfToken();
		HttpRequest.Builder builder = request(path).header(CSRF_HEADER, csrfToken).POST(body);
		if (contentType != null) {
			builder.header("Content-Type", contentType);
		}
		return send(builder.build());
	}

	private String fetchCsrfToken() {
		HttpResponse<String> response = exchange(request("/api/csrf").GET().build());
		if (response.statusCode() != 204) {
			String actual = response.statusCode() + ": " + response.body();
			throw new IllegalStateException("Expected 204 from GET /api/csrf but got " + actual);
		}
		String fromResponse = csrfTokenFrom(response.headers().allValues("Set-Cookie"));
		if (fromResponse != null) {
			return fromResponse;
		}
		return this.cookies.getCookieStore()
			.getCookies()
			.stream()
			.filter((cookie) -> CSRF_COOKIE.equals(cookie.getName()))
			.map(HttpCookie::getValue)
			.reduce((first, second) -> second)
			.orElseThrow(() -> new IllegalStateException("GET /api/csrf did not set the " + CSRF_COOKIE + " cookie"));
	}

	private String csrfTokenFrom(List<String> setCookieHeaders) {
		String token = null;
		for (String header : setCookieHeaders) {
			for (HttpCookie cookie : HttpCookie.parse(header)) {
				if (CSRF_COOKIE.equals(cookie.getName()) && !cookie.getValue().isEmpty()) {
					token = cookie.getValue();
				}
			}
		}
		return token;
	}

	private HttpRequest.Builder request(String path) {
		return HttpRequest.newBuilder(URI.create(this.baseUrl + path))
			.timeout(TIMEOUT)
			.header("Accept", "application/json, application/problem+json");
	}

	private HttpResponse<String> send(HttpRequest request) {
		this.lastResponse = exchange(request);
		return this.lastResponse;
	}

	private HttpResponse<String> exchange(HttpRequest request) {
		try {
			return this.client.send(request, BodyHandlers.ofString());
		}
		catch (IOException ex) {
			throw new UncheckedIOException(ex);
		}
		catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("Interrupted while calling " + request.uri(), ex);
		}
	}

}
