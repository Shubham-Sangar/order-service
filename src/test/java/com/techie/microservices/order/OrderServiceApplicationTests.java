package com.techie.microservices.order;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Testcontainers;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
@Testcontainers
class OrderServiceApplicationTests {

	@RegisterExtension
	static WireMockExtension wireMockServer = WireMockExtension.newInstance()
			.options(wireMockConfig().dynamicPort())
			.build();

	@Autowired
	private MockMvc mockMvc;

	@DynamicPropertySource
	static void configureProperties(DynamicPropertyRegistry registry) {
		registry.add("inventory.service.url", wireMockServer::baseUrl);
	}

	@Test
	void shouldPlaceOrder_whenProductIsInStock() throws Exception {
		// Mock inventory-service response
		wireMockServer.stubFor(
				get(urlPathEqualTo("/api/inventory/isInStock"))
						.withQueryParam("skuCode", equalTo("iphone-15"))
						.withQueryParam("quantity", equalTo("1"))
						.willReturn(aResponse()
								.withStatus(200)
								.withHeader("Content-Type", "application/json")
								.withBody("true"))
		);

		String orderRequestJson = """
                {
                  "skuCode": "iphone-15",
                  "price": 79999,
                  "quantity": 1
                }
                """;

		mockMvc.perform(
						post("/api/orders")
								.contentType(MediaType.APPLICATION_JSON)
								.content(orderRequestJson)
				)
				.andExpect(status().isCreated());
	}
}