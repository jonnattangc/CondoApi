package cl.jonnattan.emulator.config;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;

@ExtendWith(MockitoExtension.class)
class AllRequestFilterTest {

	@Mock
	private HttpServletRequest request;

	@Mock
	private ServletResponse response;

	@Mock
	private FilterChain chain;

	@InjectMocks
	private AllRequestFilter filter;

	@Test
	void doFilter_healthCheck_continuaSinRegistrarDetalles() throws Exception {
		when(request.getRequestURI()).thenReturn("/emulator/actuator/health");

		filter.doFilter(request, response, chain);

		verify(chain).doFilter(request, response);
		verify(request, never()).getRemoteAddr();
	}

	@ParameterizedTest
	@ValueSource(strings = {
			"/emulator/swagger-ui.html",
			"/emulator/swagger-ui/index.html",
			"/emulator/swagger-ui/favicon-32x32.png",
			"/emulator/v3/api-docs/api",
			"/emulator/v3/api-docs/swagger-config" })
	void doFilter_documentacionOpenApi_continuaSinRegistrarDetalles(String requestUri) throws Exception {
		when(request.getRequestURI()).thenReturn(requestUri);

		filter.doFilter(request, response, chain);

		verify(chain).doFilter(request, response);
		verify(request, never()).getRemoteAddr();
	}

	@Test
	void doFilter_solicitudNormal_registraDetallesYContinua() throws Exception {
		when(request.getRequestURI()).thenReturn("/emulator/cards");
		when(request.getRemoteAddr()).thenReturn("127.0.0.1");
		when(request.getProtocol()).thenReturn("HTTP/1.1");

		filter.doFilter(request, response, chain);

		verify(request).getRemoteAddr();
		verify(chain).doFilter(request, response);
	}
}
