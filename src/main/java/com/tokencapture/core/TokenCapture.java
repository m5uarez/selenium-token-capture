package com.tokencapture.core;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.devtools.Command;
import org.openqa.selenium.devtools.DevTools;
import org.openqa.selenium.devtools.DevToolsException;
import org.openqa.selenium.devtools.Event;
import org.openqa.selenium.devtools.HasDevTools;
import org.openqa.selenium.json.Json;
import org.openqa.selenium.support.ui.WebDriverWait;

/**
 * Captura con DevTools la respuesta del endpoint de token de Keycloak.
 * Usa comandos CDP por nombre (sin clases v1xx), asi no depende de la version de Chrome.
 */
public class TokenCapture {

	// Endpoint de Keycloak que devuelve access_token y refresh_token
	private static final String TOKEN_URL = "/protocol/openid-connect/token";

	private final DevTools devTools;
	private final WebDriverWait wait;
	// El listener corre en otro hilo: AtomicReference permite compartir el requestId de forma segura
	private final AtomicReference<String> tokenRequestId = new AtomicReference<>();

	/** Abre DevTools y escucha la red. Crearlo ANTES del login para no perder la respuesta. */
	public TokenCapture(WebDriver driver) {
		this.wait = new WebDriverWait(driver, Duration.ofSeconds(30));
		this.devTools = ((HasDevTools) driver).getDevTools();
		devTools.createSession();
		// Activa el monitoreo de red, sin parametros (Chrome usa sus valores por defecto)
		devTools.send(new Command<Void>("Network.enable", Map.of()));

		// Por cada respuesta que recibe Chrome, se guarda el requestId si es la del token.
		// El evento llega como Map con la misma estructura del JSON de CDP: { requestId, response: { url, mimeType, ... } }
		// El body no se lee aca: se pide despues con getResponseBody usando ese requestId
		Event<Map<String, Object>> responseReceived = new Event<>("Network.responseReceived", input -> input.read(Json.MAP_TYPE));
		devTools.addListener(responseReceived, evento -> {
			Map<String, Object> response = comoMap(evento.get("response"));
			String url = (String) response.get("url");
			String mimeType = (String) response.get("mimeType");
			// Se filtra por JSON para ignorar el preflight (OPTIONS) de CORS, que no tiene body
			if (url != null && url.contains(TOKEN_URL) && mimeType != null && mimeType.contains("json")) {
				tokenRequestId.set((String) evento.get("requestId"));
				System.out.println("Respuesta del token capturada: " + url);
			}
		});
	}

	/** Espera hasta 30 s la respuesta del token y devuelve su JSON como Map. */
	public Map<String, Object> obtenerRespuestaToken() {
		// Espera a que el listener haya detectado la respuesta del token
		String requestId = wait.until(d -> tokenRequestId.get());

		// El body puede no estar disponible apenas llega la respuesta, se reintenta hasta el timeout
		Map<String, Object> resultado = wait.until(d -> {
			try {
				return devTools.send(new Command<Map<String, Object>>(
						"Network.getResponseBody", Map.of("requestId", requestId), Json.MAP_TYPE));
			} catch (DevToolsException e) {
				return null;
			}
		});

		String body = (String) resultado.get("body");
		// Chrome puede devolver el body en Base64; con JSON no es lo habitual, pero se contempla
		if (Boolean.TRUE.equals(resultado.get("base64Encoded"))) {
			body = new String(Base64.getDecoder().decode(body), StandardCharsets.UTF_8);
		}

		// Convierte el JSON a Map con el parser propio de Selenium (sin dependencias extra)
		return new Json().toType(body, Json.MAP_TYPE);
	}

	/** Devuelve el refresh_token de la respuesta, o null si no viene. */
	public String obtenerRefreshToken() {
		Object refreshToken = obtenerRespuestaToken().get("refresh_token");
		return refreshToken == null ? null : refreshToken.toString();
	}

	/** Cierra la sesion de DevTools. */
	public void close() {
		devTools.close();
		System.out.println("Se cierra la sesion de DevTools");
	}

	/** Convierte un objeto del JSON de CDP a Map (vacio si no lo es). */
	@SuppressWarnings("unchecked")
	private static Map<String, Object> comoMap(Object valor) {
		return valor instanceof Map ? (Map<String, Object>) valor : Map.of();
	}

}
