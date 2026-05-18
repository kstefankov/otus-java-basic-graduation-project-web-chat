package ru.otus.java.basic.project.processors;

import ru.otus.java.basic.project.initAppConfiguration.AppPropertiesConfig;
import ru.otus.java.basic.project.RequestParser;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Процессор для загрузки статической HTML-страницы чата (GET /).
 * Отправляет файл, путь к которому настроен в конфигурации.
 */
public class PageLoader implements GetProcessor {
    private static final int BUFFER_SIZE = AppPropertiesConfig.getInt("page-loader.buffer.size", 1024);
    private static final String PATH = AppPropertiesConfig.get("server.page.path");

    @Override
    public void handle(RequestParser requestParser, OutputStream out) throws Exception {
        Path path = Paths.get(PageLoader.PATH);
        if (!Files.exists(path) || Files.isDirectory(path)) {
            throw new FileNotFoundException(PageLoader.PATH + " not found");
        }
        long fileSize = Files.size(path);
        String headers = "HTTP/1.1 200 OK\r\n" +
                "Content-Type: text/html; charset=utf-8\r\n" +
                "Content-Length: " + fileSize + "\r\n\r\n";
        out.write(headers.getBytes(StandardCharsets.UTF_8));

        try (InputStream in = new FileInputStream(path.toFile())) {
            byte[] buffer = new byte[BUFFER_SIZE];
            int bytesRead;
            while ((bytesRead = in.read(buffer)) != -1) {
                out.write(buffer, 0, bytesRead);
            }
        }
        out.flush();
    }
}
