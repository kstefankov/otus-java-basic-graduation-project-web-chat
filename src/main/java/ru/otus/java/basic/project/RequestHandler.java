package ru.otus.java.basic.project;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.otus.java.basic.project.processors.GlobalProcessor;
import ru.otus.java.basic.project.processors.LongPollProcessor;
import ru.otus.java.basic.project.processors.Processor;

import java.io.*;
import java.net.Socket;

/**
 * Обработчик одного клиентского соединения (Runnable).
 * Читает запрос, парсит его, передаёт диспетчеру и закрывает ресурсы.
 */
public class RequestHandler implements Runnable {
    private final Socket socket;
    private final HttpServer httpServer;

    private static final Logger log = LogManager.getLogger(RequestHandler.class);

    public RequestHandler(Socket socket, HttpServer httpServer) {
        this.socket = socket;
        this.httpServer = httpServer;
    }

    /**
     * Проверяет, является ли исключение ожидаемым событием отключения клиента
     */
    private boolean isDisconnected(IOException e) {
        String msg = e.getMessage();
        return msg != null && (
                msg.contains("Socket closed") ||
                        msg.contains("Broken pipe") ||
                        msg.contains("Connection reset") ||
                        msg.contains("Software caused connection abort") ||
                        msg.contains("An existing connection was forcibly closed"));
    }

    /**
     * Безопасная отправка ошибки — игнорирует ошибки закрытого сокета
     */
    private void safeSendError(OutputStream out, int code, String message) {
        if (out == null) return;
        try {
            ResponseWriter.sendError(out, code, message);
        } catch (IOException e) {
            if (isDisconnected(e)) {
                log.trace("Cannot send error response - client disconnected: {}", e.getMessage());
            } else {
                log.warn("Failed to send error response: {}", e.getMessage());
            }
        }
    }

    /**
     * Безопасное закрытие OutputStream и сокета
     */
    private void closeResources(OutputStream out, Socket socket) {
        if (out != null) {
            try {
                out.close();
            } catch (IOException e) {
                log.trace("Ignored exception while closing stream: {}", e.getMessage());
            }
        }
        if (socket != null && !socket.isClosed()) {
            try {
                socket.close();
            } catch (IOException e) {
                log.trace("Ignored exception while closing socket: {}", e.getMessage());
            }
        }
    }

    @Override
    public void run() {
        OutputStream out = null;
        Processor processor = null;
        try (InputStream in = new BufferedInputStream(socket.getInputStream())) {

            out = new BufferedOutputStream(socket.getOutputStream());
            RequestParser parser = new RequestParser(in, socket);

            if (!parser.parse()) {
                safeSendError(out, 404, "Bad request");
                return;
            }

            log.debug("\nmethod {},\nuri is {},\nbody {}",
                    parser.getMethod(), parser.getUri(), parser.getBody());

            processor = httpServer.getDispatcher().getProcessor(parser);

            processor.handle(parser, out);
        } catch (IOException e) {
            if (isDisconnected(e)) {
                log.debug("Client disconnected: {}", e.getMessage());
                return;
            }
            log.error("I/O error: {}", e.getMessage(), e);
        } catch (Exception e) {
            log.error("Error while processing request: {}", e.getMessage());
        } finally {
            Processor actualProcessor = (processor instanceof GlobalProcessor)
                    ? ((GlobalProcessor)processor).getPerformer()
                    : processor;

            if (!(actualProcessor instanceof LongPollProcessor)) {
                closeResources(out, socket);
            }
        }
    }
}
