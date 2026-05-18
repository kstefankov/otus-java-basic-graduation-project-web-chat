package ru.otus.java.basic.project;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.otus.java.basic.project.enums.HttpMethods;
import ru.otus.java.basic.project.initAppConfiguration.AppPropertiesConfig;

import java.io.*;
import java.net.Socket;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Парсер HTTP-запроса из входного потока. Извлекает метод, URI, заголовки, тело,
 * query-параметры и chatId из параметризованных URL (для маршрута /chats/{id}/participants).
 */
public class RequestParser {
    private final InputStream in;
    private final ByteArrayOutputStream buffer;
    private HttpMethods method;
    private String uri;
    private String queryString;
    private Long chatId;
    private String nickname;
    private final Map<String, String> headers;
    private byte[] body;
    private final Socket socket;

    private static final Logger log = LogManager.getLogger(RequestParser.class);

    public RequestParser(InputStream in, Socket socket) {
        this.in = in;
        this.socket = socket;
        this.buffer = new ByteArrayOutputStream();
        this.headers = new HashMap<>();
    }

    /**
     * Основной метод парсинга. Читает стартовую строку, заголовки, а для POST/PUT – тело.
     * @return true, если запрос успешно разобран, иначе false
     */
    public boolean parse() throws IOException {
        String firstLine = readLine();
        if (firstLine == null) {
            return false;
        }
        firstLine = firstLine.trim();

        String[] firstLineParts = firstLine.split(" ");
        if (firstLineParts.length != 3) {
            return false;
        }
        try {
            parseMethod(firstLineParts[0]);
            parseUri(firstLineParts[1]);
            parseChatId();
            parseNickname();
            parseHeaders();
        } catch (IllegalArgumentException e) {
            return false;
        }
        if (method.equals(HttpMethods.POST) || method.equals(HttpMethods.PUT)) {
            parseBody();
        }
        return true;
    }

    /**
     * Читает одну строку (до \n) из входного потока.
     */
    private String readLine() throws IOException {
        buffer.reset();
        int read;
        while ((read = in.read()) != -1) {
            if (read == '\n') {
                break;
            }
            if (read != '\r') {
                buffer.write(read);
            }
        }
        if (read == -1 && buffer.size() == 0) {
            return null;
        }
        return buffer.toString(StandardCharsets.UTF_8);
    }

    /**
     * Определяет HTTP-метод по началу стартовой строки.
     */
    private void parseMethod(String line) {
        for (HttpMethods m : HttpMethods.values()) {
            if (line.equals(m.toString())) {
                method = m;
                return;
            }
        }
        log.warn("Method {} not found", line);
        throw new IllegalArgumentException("Invalid HTTP method: " + line);
    }

    /**
     * Извлекает URI из стартовой строки.
     */
    private void parseUri(String fullUri) {
        int qmIndex = fullUri.indexOf('?');
        if (qmIndex != -1) {
            uri = URLDecoder.decode(fullUri.substring(0, qmIndex), StandardCharsets.UTF_8);
            queryString = URLDecoder.decode(fullUri.substring(qmIndex + 1), StandardCharsets.UTF_8);
        } else {
            uri = URLDecoder.decode(fullUri, StandardCharsets.UTF_8);
        }
    }

    /**
     * Извлекает chatId из URI вида /chat/api/v1/chats/123/participants.
     */
    private void parseChatId() {
        String prefix = AppPropertiesConfig.get("web.prefix.common") + "/chats/";
        String suffix = "/participants";

        if (this.uri != null && this.uri.startsWith(prefix) && this.uri.endsWith(suffix)) {
            String chatId = this.uri.substring(prefix.length(), this.uri.length() - suffix.length());
            try {
                this.chatId = Long.parseLong(chatId);
            } catch (NumberFormatException e) {
                this.chatId = null;
            }
        } else {
            this.chatId = null;
        }
    }

    /**
     * Извлекает nickname из URI вида  /chat/api/v1/admin/users/{nickname}
     */
    private void parseNickname() {
        String prefix = AppPropertiesConfig.get("web.prefix.common") + "/admin/users/";

        if (this.uri != null && this.uri.startsWith(prefix)) {
            String rawNickname = this.uri.substring(this.uri.lastIndexOf("/") + 1);

            try{
            this.nickname = URLDecoder.decode(rawNickname, StandardCharsets.UTF_8);
            } catch (NullPointerException | IllegalArgumentException e) {
                this.nickname = null;
            }
        } else {
            this.nickname = null;
        }
    }

    private void parseHeaders() throws IOException {
        String line;
        while ((line = readLine()) != null && !line.isEmpty()) {
            int splitterIndex = line.indexOf(':');
            if (splitterIndex != -1) {
                String key = line.substring(0, splitterIndex).trim().toLowerCase();
                String value = line.substring(splitterIndex + 1).trim();
                headers.put(key, value);
            }
        }
    }

    /**
     * Парсит тело запроса
     */
    private void parseBody() throws IOException {
        String lenLine = headers.get("content-length");
        if (lenLine == null) {
            return;
        }
        int length;
        try {
            length = Integer.parseInt(lenLine);
        } catch (NumberFormatException e) {
            log.error("Invalid Content-Length: {}", lenLine);
            throw new IllegalArgumentException("Invalid Content-Length: " + lenLine);
        }

        if (length < 0 || length > 10_485_760) { // 10 MB limit
            throw new IllegalArgumentException("Invalid body size: " + length);
        }

        body = new byte[length];

        int totalRead = 0;
        while (totalRead < length) {
            int read = in.read(body, totalRead, length - totalRead);
            if (read == -1) {
                log.warn("End of stream reached before reading full body. " +
                        "Full body: {}, read {}", length, totalRead);
                body = Arrays.copyOf(body, totalRead);
                break;
            }
            totalRead += read;
        }
    }

    public Socket getSocket() {
        return socket;
    }

    public HttpMethods getMethod() {
        return method;
    }

    public String getUri() {
        return uri;
    }

    public Long getChatId() {
        return chatId;
    }

    public String getQueryString() {
        if (queryString == null) {
            return "";
        }
        return queryString;
    }

    /**
     * Преобразует строку запроса (после ?) в карту параметров.
     */
    public Map<String, String> getQueryParams() {
        Map<String, String> queryParams = new HashMap<>();
        if (queryString == null || queryString.isEmpty()) {
            return queryParams;
        }
        for (String param : queryString.split("&")) {
            if (param.isEmpty()) {
                continue;
            }
            int idx = param.indexOf('=');
            String key;
            String value;
            if (idx > 0) {
                key = param.substring(0, idx);
                value = param.substring(idx + 1);
            } else if (idx == 0) {
                key = "";
                value = param.substring(1);
            } else {
                key = param;
                value = "";
            }
            queryParams.put(key, value);
        }
        return queryParams;
    }

    public Map<String, String> getHeaders() {
        return headers;
    }

    public byte[] getBody() {
        if (body == null) {
            return new byte[0];
        }
        return body;
    }

    public String getNickname() {
        return nickname;
    }
}
