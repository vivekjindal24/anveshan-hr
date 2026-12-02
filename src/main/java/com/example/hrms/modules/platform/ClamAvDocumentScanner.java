package com.example.hrms.modules.platform;

import com.example.hrms.common.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

@Service
@Profile("!test")
public class ClamAvDocumentScanner implements DocumentScanner {

    private static final int CHUNK_SIZE = 8192;
    private static final int MAX_RESPONSE_BYTES = 4096;

    private final String host;
    private final int port;
    private final int connectTimeoutMs;
    private final int readTimeoutMs;
    private final int maxBytes;

    public ClamAvDocumentScanner(
            @Value("${app.antivirus.host:clamav}") String host,
            @Value("${app.antivirus.port:3310}") int port,
            @Value("${app.antivirus.connect-timeout-ms:1000}") int connectTimeoutMs,
            @Value("${app.antivirus.read-timeout-ms:30000}") int readTimeoutMs,
            @Value("${app.antivirus.max-bytes:24000000}") int maxBytes) {
        this.host = host;
        this.port = port;
        this.connectTimeoutMs = connectTimeoutMs;
        this.readTimeoutMs = readTimeoutMs;
        this.maxBytes = maxBytes;
    }

    @Override
    public void scan(byte[] content) {
        if (content.length > maxBytes) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "Document exceeds the malware scan size limit");
        }

        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), connectTimeoutMs);
            socket.setSoTimeout(readTimeoutMs);
            try (OutputStream output = socket.getOutputStream(); InputStream input = socket.getInputStream()) {
                output.write("zINSTREAM\0".getBytes(StandardCharsets.US_ASCII));
                for (int offset = 0; offset < content.length; offset += CHUNK_SIZE) {
                    int length = Math.min(CHUNK_SIZE, content.length - offset);
                    output.write(ByteBuffer.allocate(Integer.BYTES).putInt(length).array());
                    output.write(content, offset, length);
                }
                output.write(new byte[Integer.BYTES]);
                output.flush();

                String result = readResult(input);
                if (result.endsWith(" OK")) {
                    return;
                }
                if (result.endsWith(" FOUND")) {
                    throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Document was rejected by malware scanning");
                }
                throw new IOException("ClamAV returned an unsuccessful scan response");
            }
        } catch (ApiException exception) {
            throw exception;
        } catch (IOException exception) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Document malware scanning is unavailable");
        }
    }

    private String readResult(InputStream input) throws IOException {
        ByteArrayOutputStream response = new ByteArrayOutputStream();
        while (response.size() < MAX_RESPONSE_BYTES) {
            int value = input.read();
            if (value < 0) {
                throw new EOFException("ClamAV closed the scan response");
            }
            if (value == 0) {
                return response.toString(StandardCharsets.US_ASCII);
            }
            response.write(value);
        }
        throw new IOException("ClamAV scan response is too large");
    }
}
