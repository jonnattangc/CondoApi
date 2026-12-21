package cl.jonnattan.emulator.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.security.GeneralSecurityException;
import java.util.Base64;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import cl.jonnattan.emulator.Application;
import cl.jonnattan.emulator.services.PqcKemService;

@SpringBootTest(classes = Application.class, properties = {
		"spring.profiles.active=local",
		"spring.jpa.show-sql=false",
		"logging.level.root=WARN" })
class OpenApiDocumentationTest {

	/** Propiedades PQC sinteticas generadas en cada corrida (no hay llaves reales en el repo) */
	@DynamicPropertySource
	static void pqcProperties(DynamicPropertyRegistry registry) throws GeneralSecurityException {
		String privateKey = Base64.getEncoder()
				.encodeToString(PqcKemService.generateKeyPair().getPrivate().getEncoded());
		registry.add("app.security.pqc.private-key", () -> privateKey);
		registry.add("app.security.pqc.key-id", () -> "test-key");
		registry.add("app.security.pqc.at-rest-key", () -> Base64.getEncoder().encodeToString(new byte[32]));
	}

	private final WebApplicationContext applicationContext;

	private MockMvc mockMvc;

	@Autowired
	OpenApiDocumentationTest(WebApplicationContext applicationContext) {
		this.applicationContext = applicationContext;
	}

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.webAppContextSetup(applicationContext).build();
	}

	@Test
	void apiDocs_contieneTodosLosEndpointsYLaSeguridadMovil() throws Exception {
		String response = mockMvc.perform(get("/emulator/v3/api-docs/api").contextPath("/emulator"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.info.title").value("Condo API - Emulador de servicios"))
				.andExpect(jsonPath("$.components.securitySchemes.mobileAuth.type").value("apiKey"))
				.andReturn().getResponse().getContentAsString();

		List<String> paths = List.of(
				"/config/update", "/config/create", "/config/save", "/config/list",
				"/edr/commerceapps/sendMail", "/edr/commerceapps/getToken",
				"/edr/pay/ptm/v1/authorizations", "/edr/pay/ptm/v1/voids",
				"/edr/tsp/ttm/v1/enrollments", "/edr/tsp/ttm/v1/par/search",
				"/edr/tsp/ttm/v1/tokens/{token}", "/edr/tsp/ttm/v1/tokens/{token}/acquired",
				"/edr/pay/prm/v1/requestors/{requestor}/logon",
				"/edr/tsp/trm/v1/requestors/{requestor}/logon",
				"/edr/tsp/ttm/v1/tokens/{token}/cryptograms",
				"/edr/connect/token", "/edr/notification/api/v1/Email",
				"/edr/identity/api/v1/users/actions/request-authentication",
				"/edr/identity/api/v1/users/actions/authenticate",
				"/edr/card-api/api/v2/cards/cardDetail", "/edr/api/v1/affiliates/{code}",
				"/cxp/**", "/edr/login/tickettest", "/edr/login/ticket", "/edr/login/beanuj",
				"/edr/api/v1/foods/cards/**", "/page/users/save", "/page/users",
				"/door/open", "/validate/{imei}", "/save");

		assertThat(paths).allMatch(path -> response.contains("\"" + path + "\""));
	}

	@Test
	void apiDocsActuator_contieneElHealthCheck() throws Exception {
		mockMvc.perform(get("/emulator/v3/api-docs/actuator").contextPath("/emulator"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.paths['/actuator/health']").exists());
	}

	@Test
	void swaggerConfig_seleccionaLaApiPrincipalYExponeActuator() throws Exception {
		String response = mockMvc.perform(get("/emulator/v3/api-docs/swagger-config").contextPath("/emulator"))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();

		assertThat(response).contains("\"name\":\"api\"", "\"name\":\"actuator\"", "\"urls.primaryName\":\"api\"");
	}

	@Test
	void swaggerUI_entregaLaAplicacionWeb() throws Exception {
		String response = mockMvc.perform(get("/emulator/swagger-ui/index.html").contextPath("/emulator"))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();

		assertThat(response).contains("swagger-ui");
	}
}
