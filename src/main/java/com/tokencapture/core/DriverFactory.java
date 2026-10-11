package com.tokencapture.core;

import java.util.HashMap;
import java.util.Map;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

/** Crea el navegador con la configuracion comun del proyecto. */
public class DriverFactory {

	/** Clase utilitaria: no se instancia. */
	private DriverFactory() {
	}

	/** Crea el ChromeDriver con las opciones del proyecto (usado por LoginTest y App). */
	public static WebDriver crearChrome() {

		ChromeOptions options = new ChromeOptions();


		//options.addArguments("--incognito");
		// Abre el navegador en modo incógnito para evitar cache, cookies y sesiones previas

		options.addArguments("--disable-notifications");
		// Deshabilita las notificaciones emergentes del navegador

		options.addArguments("--disable-infobars");
		// Oculta la barra informativa de Chrome ("Chrome está siendo controlado por software automatizado")

		options.addArguments("--disable-save-password-bubble");
		// Evita el popup de Chrome para guardar contraseñas

		options.addArguments("start-maximized");
		// Inicia el navegador maximizado

		options.addArguments("--disable-gpu");
		// Deshabilita el uso de GPU (útil en algunos entornos de automatización o CI/CD)

		options.addArguments("--disable-extensions");
		// Deshabilita todas las extensiones instaladas en Chrome

		options.setAcceptInsecureCerts(true);
		// Permite acceder a sitios con certificados SSL inválidos o inseguros

		Map<String, Object> prefs = new HashMap<>();

		prefs.put("credentials_enable_service", false);
		// Deshabilita el servicio de guardado de credenciales de Chrome

		prefs.put("profile.password_manager_enabled", false);
		// Desactiva el administrador de contraseñas del navegador

		prefs.put("profile.default_content_setting_values.geolocation", 2);
		// Bloquea automáticamente las solicitudes de acceso a ubicación
		// 1 = Permitir, 2 = Bloquear


		options.setExperimentalOption("prefs", prefs);
		// Aplica las preferencias personalizadas configuradas en el mapa prefs

		if (Boolean.parseBoolean(Config.get("headless"))) {
			options.addArguments("--headless=new");
			options.addArguments("--window-size=1920,1080");
		}
		// Ejecuta sin abrir el navegador si headless=true en config.properties

		return new ChromeDriver(options);
	}

}
