package com.tokencapture;

import java.nio.file.Path;

import org.openqa.selenium.WebDriver;

import com.tokencapture.core.Config;
import com.tokencapture.core.DriverFactory;
import com.tokencapture.core.TokenCapture;
import com.tokencapture.core.TokenFileWriter;
import com.tokencapture.pages.LoginPage;

/** Punto de entrada del .jar: login, captura del refresh_token y guardado en archivo. */
public class App {

	/** Ejecuta el flujo completo. Sale con codigo 0 si todo salio bien y 1 si hubo error. */
	public static void main(String[] args) {
		int codigoSalida = 0;
		// Se declaran fuera del try para poder cerrarlos en el finally
		WebDriver driver = null;
		TokenCapture tokenCapture = null;

		try {
			// 1. Abrir Chrome e ir a la pagina de login de Keycloak
			driver = DriverFactory.crearChrome();
			LoginPage loginpage = new LoginPage(driver);
			loginpage.goTo(Config.get("keycloak.url"));

			// 2. Empezar a escuchar la red ANTES del login y luego ingresar
			tokenCapture = new TokenCapture(driver);
			loginpage.loginCompleto(Config.get("usuario"), Config.get("password"));

			// 3. Obtener el refresh_token de la respuesta capturada
			String refreshToken = tokenCapture.obtenerRefreshToken();
			if (refreshToken == null || refreshToken.isEmpty()) {
				throw new IllegalStateException("El refresh_token es null o vacio");
			}

			// 4. Guardarlo en el archivo configurado
			Path archivoToken = TokenFileWriter.guardarToken(refreshToken);
			System.out.println("Token guardado en: " + archivoToken.toAbsolutePath());
		} catch (Exception e) {
			// Cualquier error de los pasos anteriores termina aca y marca la ejecucion como fallida
			System.err.println("ERROR: " + e.getMessage());
			e.printStackTrace();
			codigoSalida = 1;
		} finally {
			// Siempre se libera DevTools y el navegador, aunque haya fallado algo
			if (tokenCapture != null) {
				tokenCapture.close();
			}
			if (driver != null) {
				driver.quit();
				System.out.println("Se cierra el navegador");
			}
		}

		// El codigo de salida permite saber desde un script o tarea programada si funciono
		System.exit(codigoSalida);
	}

}
