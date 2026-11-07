package org.example.keyserver;

import java.io.DataInputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

public final class KeyClient {

    public static void main(String[] args) throws Exception {
        Arguments options = new Arguments(args,
                Set.of("--name", "--host", "--port", "--delay", "--out"), Set.of("--disconnect", "--help"));

        if (options.has("--help")) {
            System.out.println("KeyClient --name Alice --host localhost --port 8080 "
                    + "[--delay seconds] [--disconnect] [--out client]");
            return;
        }

        String name = options.required("--name");
        Protocol.validateName(name);

        String host = options.required("--host");
        int port = options.integer("--port", 8080, 1, 65535);
        int delay = options.integer("--delay", 0, 0, Integer.MAX_VALUE);
        Path prefix = Path.of(options.get("--out", "client"));

        try (Socket socket = new Socket()) {
            try {
                socket.connect(new InetSocketAddress(host, port), 10_000);
            } catch (IOException e) {
                System.err.println("Не удалось подключиться к " + host + ":" + port + ": " + e.getMessage());
                System.err.println("Запустите сервер в другом терминале и укажите клиенту тот же адрес и порт.");
                System.exit(1);
                return;
            }

            socket.getOutputStream().write((name + '\0').getBytes(StandardCharsets.US_ASCII));
            socket.getOutputStream().flush();

            Thread.sleep(delay * 1000L);

            if (options.has("--disconnect")) {
                System.out.println("Запрос отправлен; соединение закрыто без чтения ответа");
                return;
            }

            Protocol.Files result = Protocol.readResponse(new DataInputStream(socket.getInputStream()));

            Path key = Path.of(prefix + ".key");
            Path certificate = Path.of(prefix + ".crt");

            Files.write(key, result.key());
            Files.write(certificate, result.certificate());

            System.out.println("Сохранены " + key + " и " + certificate);
        }
    }
}
