package ru.otus.java.basic.project.processors;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.otus.java.basic.project.exceptions.ChatAPIException;
import ru.otus.java.basic.project.RequestParser;
import ru.otus.java.basic.project.ResponseWriter;

import java.io.IOException;
import java.io.OutputStream;
import java.net.Socket;
import java.sql.SQLException;

/**
 * Обёртка для каждого процессора, перехватывающая исключения и отправляющая соответствующий HTTP-ответ.
 * Единая точка обработки ошибок для всех процессоров.
 */
public class GlobalProcessor implements Processor {
    private final Processor performer;

    private static final Logger log = LogManager.getLogger(GlobalProcessor.class);

    public GlobalProcessor(Processor performer) {
        this.performer = performer;
    }

    public Processor getPerformer() {
        return performer;
    }

    @Override
    public void handle(RequestParser requestParser, OutputStream out) throws Exception {
        Socket socket = requestParser.getSocket();
        try {
            performer.handle(requestParser, out);
        } catch (ChatAPIException e) {
            log.debug("Chat API Error [{}]: {}", e.getStatusCode(), e.getMessage());
            ResponseWriter.sendError(out, e.getStatusCode(), e.getMessage());
            if (performer instanceof LongPollProcessor) {
                closeResources(out, socket);
            }
        } catch (SQLException e) {
            log.error("Database Error: {}", e.getMessage(), e);
            ResponseWriter.sendError(out, 500, "Database error");
            if (performer instanceof LongPollProcessor) {
                closeResources(out, socket);
            }
        } catch (Exception e) {
            log.error("Unexpected Error", e);
            ResponseWriter.sendError(out, 500, "Internal server error");
            if (performer instanceof LongPollProcessor) {
                closeResources(out, socket);
            }
        }
    }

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
}
