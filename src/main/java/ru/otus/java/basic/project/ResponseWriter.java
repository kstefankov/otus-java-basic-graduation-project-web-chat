package ru.otus.java.basic.project;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import ru.otus.java.basic.project.dto.ErrorResponseDTO;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * Класс для формирования HTTP-ответов: JSON, ошибок, пустых ответов.
 * Использует Jackson для сериализации объектов в JSON.
 */
public class ResponseWriter {
    private static final ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    /**
     * Отправляет объект в виде JSON с указанным статус-кодом.
     */
    public static void sendJson(OutputStream out, int code, Object data) throws IOException {
        String json = mapper.writeValueAsString(data);
        sendJsonRaw(out, code, json);
    }

    /**
     * Отправляет уже готовую JSON-строку.
     */
    public static void sendJsonRaw(OutputStream out, int code, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        String headers = writeHeaders(code, bytes.length, "");
        out.write(headers.getBytes(StandardCharsets.UTF_8));
        out.write(bytes);
        out.flush();
    }

    /**
     * Отправляет ответ об ошибке с сообщением.
     */
    public static void sendError(OutputStream out, int code, String message) throws IOException {
        ErrorResponseDTO response = new ErrorResponseDTO(code, message);
        sendJson(out, code, response);
    }

    /**
     * Отправляет пустой ответ (только заголовки).
     */
    public static void sendEmpty(OutputStream out, int code) throws IOException {
        String headers = writeHeaders(code, 0, "");
        out.write(headers.getBytes(StandardCharsets.UTF_8));
        out.flush();
    }

    /**
     * Формирует строку заголовков HTTP-ответа.
     * @param code статус-код
     * @param bytesLength длина тела
     * @param message текст причины (используется для кодов != 200)
     */
    private static String writeHeaders(int code, int bytesLength, String message) {
        String reason = (code == 200) ? "OK" : message;
        StringBuilder sb = new StringBuilder();
        sb.append("HTTP/1.1 ").append(code).append(" ").append(reason).append("\r\n");
        if (bytesLength > 0) {
            sb.append("Content-Type: application/json; charset=utf-8\r\n");
        }
        sb.append("Content-Length: ").append(bytesLength).append("\r\n");
        sb.append("\r\n");
        return sb.toString();
    }
}
