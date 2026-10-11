package com.tokencapture.steps;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.openqa.selenium.WebDriver;
import org.testng.Assert;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import com.tokencapture.core.Config;
import com.tokencapture.core.DriverFactory;
import com.tokencapture.core.TokenCapture;
import com.tokencapture.core.TokenFileWriter;
import com.tokencapture.pages.LoginPage;

/** Test de login: verifica que se obtiene y guarda el refresh_token. */
public class LoginTest {


    public WebDriver driver;
	public LoginPage loginpage;
	public TokenCapture tokenCapture;


	/** Abre Chrome y navega a la pagina de login. */
@BeforeMethod
	public void setUp() {

		driver = DriverFactory.crearChrome();
		//driver.manage().window().maximize();
		loginpage = new LoginPage(driver);
		loginpage.goTo(Config.get("keycloak.url"));
		System.out.println("Validar titulo de la pagina: " + driver.getTitle());
	}

	/** Hace login, captura el refresh_token, lo guarda y valida el archivo. */
    @Test
	public void loginExitoso() throws IOException {
		// Se empieza a escuchar la red ANTES del login para no perder la respuesta del token
		tokenCapture = new TokenCapture(driver);
		loginpage.loginCompleto(Config.get("usuario"), Config.get("password"));


		String refreshToken = tokenCapture.obtenerRefreshToken();
		//System.out.println("refresh_token: " + refreshToken);
		Assert.assertTrue(refreshToken != null && !refreshToken.isEmpty(), "El refresh_token es null o vacio");

		Path archivoToken = TokenFileWriter.guardarToken(refreshToken);
		System.out.println("Token guardado en: " + archivoToken.toAbsolutePath());
		// Se relee el archivo para confirmar que quedo exactamente el token, sin agregados
		Assert.assertTrue(Files.exists(archivoToken), "No existe el archivo " + archivoToken.toAbsolutePath());
		Assert.assertEquals(Files.readString(archivoToken, StandardCharsets.UTF_8), refreshToken, "El contenido del archivo no coincide con el refresh_token");
	}


	/** Cierra DevTools y el navegador. */
    @AfterMethod
	public void quit() {
		if (tokenCapture != null) {
			tokenCapture.close();
		}
		loginpage.closeBrowser();
	}



}
