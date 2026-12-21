package cl.jonnattan.emulator.config;

import java.util.List;

import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;

/**
 * Configura la documentaci'on OpenAPI y el esquema de autenticaci'on m'ovil.
 */
@Configuration
public class OpenApiConfig {

	public static final String MOBILE_AUTH_SCHEME = "mobileAuth";

	private final String contextPath;

	public OpenApiConfig(@Value("${server.servlet.context-path:}") String contextPath) {
		this.contextPath = contextPath;
	}

	@Bean
	public OpenAPI apiDocumentation() {
		return new OpenAPI()
				.info(new Info()
						.title("Condo API - Emulador de servicios")
						.version("1.2.0")
						.description("Documentación de los endpoints de condominio, pagos, tokenización, "
								+ "configuración y servicios externos emulados."))
				.servers(List.of(new Server().url(normalizeContextPath()).description("Servidor actual")))
				.components(new Components().addSecuritySchemes(MOBILE_AUTH_SCHEME,
						new SecurityScheme()
								.type(SecurityScheme.Type.APIKEY)
								.in(SecurityScheme.In.HEADER)
								.name("Authorization")
								.description("Token compartido de la aplicación móvil. Formato: Basic <MOBILE_AUTH_KEY>")));
	}

	@Bean
	public GroupedOpenApi businessApiDocumentation() {
		return GroupedOpenApi.builder()
				.group("api")
				.pathsToMatch("/**")
				.pathsToExclude("/actuator/**")
				.build();
	}

	@Bean
	public GroupedOpenApi actuatorDocumentation() {
		return GroupedOpenApi.builder().group("actuator").pathsToMatch("/actuator/**").build();
	}

	private String normalizeContextPath() {
		if (contextPath == null || contextPath.isBlank() || "/".equals(contextPath)) {
			return "/";
		}
		return contextPath.endsWith("/") ? contextPath.substring(0, contextPath.length() - 1) : contextPath;
	}
}
