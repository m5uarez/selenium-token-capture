package com.tokencapture.core;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/** Lee la configuracion del proyecto desde config.properties. */
public class Config {

	private static final String ARCHIVO = "config.properties";
	private static final String BOM = String.valueOf((char) 0xFEFF);
	private static final Properties PROPIEDADES = new Properties();

	// Propiedad de sistema para indicar la ruta del archivo: java -Dconfig=C:/ruta/config.properties ...
	private static final String PROPIEDAD_RUTA = "config";

	/*
	 * Carga el archivo una sola vez, en este orden:
	 * 1. La ruta indicada con -Dconfig (por ejemplo, al ejecutar App desde el IDE).
	 * 2. Junto al .jar (ejecucion con java -jar).
	 * 3. El classpath (src/test/resources al correr los tests).
	 * */
	static {
		Path externo = archivoIndicado();
		if (externo == null) {
			externo = archivoJuntoAlJar();
		}
		try (InputStream input = externo != null
				? Files.newInputStream(externo)
				: Config.class.getClassLoader().getResourceAsStream(ARCHIVO)) {
			if (input == null) {
				throw new IllegalStateException("No se encontro " + ARCHIVO
						+ ": indicar la ruta con -D" + PROPIEDAD_RUTA + "=..., ubicarlo junto al .jar o en src/test/resources (tests)");
			}
			try (Reader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
				PROPIEDADES.load(reader);
			}
			// Si el archivo se guardo en UTF-8 con BOM, la primera clave queda con ese caracter delante
			for (String clave : PROPIEDADES.stringPropertyNames()) {
				if (clave.startsWith(BOM)) {
					PROPIEDADES.setProperty(clave.substring(1), PROPIEDADES.getProperty(clave));
					PROPIEDADES.remove(clave);
				}
			}
			System.out.println("Configuracion leida de: " + (externo != null ? externo.toAbsolutePath() : "classpath"));
		} catch (IOException e) {
			throw new IllegalStateException("No se pudo leer " + ARCHIVO, e);
		}
	}

	/** Clase utilitaria: no se instancia. */
	private Config() {
	}

	/** Devuelve la ruta indicada con -Dconfig, o null si no se indico. Falla si se indico y el archivo no existe. */
	private static Path archivoIndicado() {
		String ruta = System.getProperty(PROPIEDAD_RUTA);
		if (ruta == null || ruta.isBlank()) {
			return null;
		}
		Path archivo = Paths.get(ruta.trim());
		if (!Files.isRegularFile(archivo)) {
			// Si se pidio un archivo concreto, no se busca en otro lado para no leer una configuracion equivocada
			throw new IllegalStateException("No existe el archivo indicado con -D" + PROPIEDAD_RUTA + ": " + archivo.toAbsolutePath());
		}
		return archivo;
	}

	/** Devuelve el config.properties ubicado junto al .jar, o null si no existe o no se corre desde un .jar. */
	private static Path archivoJuntoAlJar() {
		try {
			// Ruta desde donde se cargo esta clase: el .jar, o la carpeta target/classes
			Path ubicacion = Paths.get(Config.class.getProtectionDomain().getCodeSource().getLocation().toURI());
			if (!Files.isRegularFile(ubicacion)) {
				// No es un .jar (por ejemplo target/classes al correr desde el IDE o Maven)
				return null;
			}
			Path archivo = ubicacion.resolveSibling(ARCHIVO);
			return Files.isRegularFile(archivo) ? archivo : null;
		} catch (URISyntaxException | RuntimeException e) {
			return null;
		}
	}

	/** Devuelve el valor de la clave; lanza IllegalStateException si falta o esta vacia. */
	public static String get(String clave) {
		String valor = PROPIEDADES.getProperty(clave);
		if (valor == null || valor.trim().isEmpty()) {
			throw new IllegalStateException("La clave '" + clave + "' falta o esta vacia en " + ARCHIVO);
		}
		return valor.trim();
	}

}
