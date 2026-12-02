package com.example.hrms.modules.platform;

import com.example.hrms.common.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.InputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ClamAvDocumentScannerTest {

    @Test
    void streamsDocumentAndAcceptsCleanResult() throws Exception {
        byte[] content = "synthetic PDF content".getBytes(StandardCharsets.UTF_8);
        try (FakeClamAvServer server = new FakeClamAvServer("stream: OK")) {
            server.scanner().scan(content);
            assertThat(server.receivedContent()).containsExactly(content);
        }
    }

    @Test
    void rejectsDocumentWhenClamAvReportsMalware() throws Exception {
        byte[] content = "synthetic PDF content".getBytes(StandardCharsets.UTF_8);
        try (FakeClamAvServer server = new FakeClamAvServer("stream: Eicar-Test-Signature FOUND")) {
            assertThatThrownBy(() -> server.scanner().scan(content))
                    .isInstanceOf(ApiException.class)
                    .extracting(exception -> ((ApiException) exception).getStatus())
                    .isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
            assertThat(server.receivedContent()).containsExactly(content);
        }
    }

    @Test
    void failsClosedWhenClamAvIsUnavailable() throws Exception {
        int port;
        try (ServerSocket server = new ServerSocket(0)) {
            port = server.getLocalPort();
        }

        assertThatThrownBy(() -> new ClamAvDocumentScanner("127.0.0.1", port, 250, 250, 1024)
                .scan(new byte[]{1}))
                .isInstanceOf(ApiException.class)
                .extracting(exception -> ((ApiException) exception).getStatus())
                .isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
    }

    private static final class FakeClamAvServer implements AutoCloseable {

        private final ServerSocket serverSocket;
        private final ExecutorService executor = Executors.newSingleThreadExecutor();
        private final Future<byte[]> receivedContent;

        private FakeClamAvServer(String response) throws Exception {
            serverSocket = new ServerSocket(0);
            receivedContent = executor.submit(() -> {
                try (Socket socket = serverSocket.accept()) {
                    InputStream input = socket.getInputStream();
                    assertThat(readCommand(input)).isEqualTo("zINSTREAM");

                    DataInputStream framedInput = new DataInputStream(input);
                    ByteArrayOutputStream content = new ByteArrayOutputStream();
                    int length;
                    while ((length = framedInput.readInt()) > 0) {
                        content.write(framedInput.readNBytes(length));
                    }

                    socket.getOutputStream().write((response + "\0").getBytes(StandardCharsets.US_ASCII));
                    socket.getOutputStream().flush();
                    return content.toByteArray();
                }
            });
        }

        private ClamAvDocumentScanner scanner() {
            return new ClamAvDocumentScanner("127.0.0.1", serverSocket.getLocalPort(), 1000, 1000, 1024);
        }

        private byte[] receivedContent() throws Exception {
            return receivedContent.get(2, TimeUnit.SECONDS);
        }

        @Override
        public void close() throws Exception {
            serverSocket.close();
            executor.shutdownNow();
        }

        private static String readCommand(InputStream input) throws Exception {
            ByteArrayOutputStream command = new ByteArrayOutputStream();
            int value;
            while ((value = input.read()) != 0) {
                if (value < 0) {
                    throw new IllegalStateException("ClamAV command ended before its terminator");
                }
                command.write(value);
            }
            return command.toString(StandardCharsets.US_ASCII);
        }
    }
}
