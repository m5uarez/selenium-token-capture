package com.tokencapture.core;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;

/** Guarda el token en el archivo configurado en config.properties. */
public class TokenFileWriter {

	/** Clase utilitaria: no se instancia. */
	private TokenFileWriter() {
	}

	/** Escribe el token en token.ruta/token.archivo (lo reemplaza si existe) y devuelve su Path. */
	public static Path guardarToken(String token) {
		Path carpeta = Paths.get(Config.get("token.ruta"));
		Path archivo = carpeta.resolve(Config.get("token.archivo"));
		try {
			// Crea la carpeta si no existe (no falla si ya existe)
			Files.createDirectories(carpeta);
			// CREATE + TRUNCATE_EXISTING: crea el archivo o lo vacia antes de escribir, nunca agrega al final
			Files.writeString(archivo, token, StandardCharsets.UTF_8,
					StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
		} catch (IOException e) {
			// Se relanza para que el error no pase desapercibido e incluya la ruta
			throw new UncheckedIOException("No se pudo guardar el token en " + archivo.toAbsolutePath(), e);
		}
		return archivo;
	}

}
