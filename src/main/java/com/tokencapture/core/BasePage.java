package com.tokencapture.core;

import java.time.Duration;
import java.util.List;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

/** Clase base de las paginas (Page Object): acciones genericas con esperas explicitas. */
public class BasePage {

	protected WebDriver driver;
	protected WebDriverWait wait;

	/** Guarda el driver y crea una espera de 30 segundos. */
	public BasePage(WebDriver driver) {
		this.driver = driver;
		this.wait = new WebDriverWait(driver, Duration.ofSeconds(30));
		
	}
	
	/** Navega a la URL indicada. */
	public void goTo (String url) {
		driver.get(url);
		System.out.println("Ingresa a la URL: " + url);
	}


	/** Espera a que el elemento exista en el DOM y lo devuelve. */
	public WebElement findElemn (By locator) {
		return wait.until(ExpectedConditions.presenceOfElementLocated(locator));
	}

	/** Devuelve los elementos que coinciden, sin esperar (lista vacia si no hay). */
	public List<WebElement> findElements(By locator){
		return driver.findElements(locator);
	}

	/** Espera a que el elemento sea visible y lo devuelve. */
	public WebElement visible (By locator) {
		return wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
	}

	/** Espera a que el elemento sea clickeable y lo devuelve. */
	public WebElement clickable (By locator) {
		return wait.until(ExpectedConditions.elementToBeClickable(locator));
	}

	/** Limpia el campo y escribe el texto. */
	public void type (By locator, String texto) {
		WebElement element = this.visible(locator);
		element.clear();
		element.sendKeys(texto);

	}
	
	/** Espera a que el elemento sea clickeable y hace clic. */
	public void click(By locator) {
		WebElement element = this.clickable(locator);
		element.click();
	}
	
	/** Devuelve el texto visible del elemento y lo imprime en consola. */
	public String getText(By locator) {
		WebElement element = findElemn(locator);
		String texto = element.getText();
		System.out.println("El texto visible en el localizador " + locator + " es: " + texto);
		return texto;
	}
	
	
	/** Cierra el navegador y finaliza el driver. */
	public void closeBrowser() {
		driver.quit();
		System.out.println("Se cierra el navegador de pruebas");
	}
	
	
	

}

