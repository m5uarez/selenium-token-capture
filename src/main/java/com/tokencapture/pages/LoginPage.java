package com.tokencapture.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import com.tokencapture.core.BasePage;

/** Pagina de login de Keycloak. */
public class LoginPage extends BasePage{

     private final By usuarioInput = By.id("username");
     private final By passwordInput = By.id("password");
     private final By loginButton   = By.id("kc-login");


    /** Crea la pagina con el driver recibido. */
    public LoginPage(WebDriver driver) {
		super(driver);
	}

    /** Completa usuario y contraseña y presiona el boton de ingreso. */
    public void loginCompleto(String usuario, String contrasena) {
		type(usuarioInput, usuario);
		type(passwordInput, contrasena);
		click(loginButton);
	}


    
}
