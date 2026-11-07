package org.example.keyserver;

import org.bouncycastle.asn1.x500.X500Name;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.PrivateKey;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class KeyServer implements AutoCloseable {

    @FunctionalInterface
    interface Generator {
        byte[] generate(String name) throws Exception;
    }

    private static final class Entry {
        final Set<SelectionKey> waiting = new HashSet<>();
        byte[] response;
    }

    private static final class Connection {
        final ByteArrayOutputStream name = new ByteArrayOutputStream();
        Entry entry;
        ByteBuffer output;
    }

    private record Completed(String name, byte[] response, Exception error) { }

    private final Selector selector;
    private final ServerSocketChannel listener;
    private final ExecutorService workers;
    private final Generator generator;
    private final Map<String, Entry> cache = new HashMap<>();
    private final ConcurrentLinkedQueue<Completed> completed = new ConcurrentLinkedQueue<>();
    private volatile boolean running = true;

    KeyServer(InetSocketAddress address, int threads, Generator generator) throws IOException {
        if (threads < 1) {
            throw new IllegalArgumentException("Число генерирующих потоков должно быть положительным");
        }

        this.generator = generator;
        selector = Selector.open();
        listener = ServerSocketChannel.open();

        try {
            listener.configureBlocking(false);
            listener.bind(address);
            listener.register(selector, SelectionKey.OP_ACCEPT);
        } catch (IOException e) {
            listener.close();
            selector.close();
            throw e;
        }

        workers = Executors.newFixedThreadPool(threads);
    }

    int port() throws IOException {
        return ((InetSocketAddress) listener.getLocalAddress()).getPort();
    }

    public void run() throws IOException {
        ByteBuffer input = ByteBuffer.allocate(2048);

        try {
            while (running) {
                drainCompleted();
                selector.select();

                var iterator = selector.selectedKeys().iterator();

                while (iterator.hasNext()) {
                    SelectionKey key = iterator.next();
                    iterator.remove();

                    if (!key.isValid()) {
                        continue;
                    }

                    if (key.isAcceptable()) {
                        accept();
                        continue;
                    }

                    try {
                        if (key.isReadable()) {
                            read(key, input);
                        }

                        if (key.isValid() && key.isWritable()) {
                            write(key);
                        }
                    } catch (IOException e) {
                        closeConnection(key);
                    }
                }
            }
        } finally {
            running = false;
            workers.shutdownNow();

            for (SelectionKey key : selector.keys()) {
                key.channel().close();
            }

            selector.close();
        }
    }

    private void accept() throws IOException {
        SocketChannel channel;

        while ((channel = listener.accept()) != null) {
            try {
                channel.configureBlocking(false);
                channel.register(selector, SelectionKey.OP_READ, new Connection());
            } catch (IOException e) {
                channel.close();
            }
        }
    }

    private void read(SelectionKey key, ByteBuffer input) throws IOException {
        SocketChannel channel = (SocketChannel) key.channel();
        Connection connection = (Connection) key.attachment();

        input.clear();
        int count = channel.read(input);

        if (count == -1) {
            closeConnection(key);
            return;
        }

        input.flip();

        while (input.hasRemaining()) {
            int value = Byte.toUnsignedInt(input.get());

            if (connection.entry != null || value > 127) {
                closeConnection(key);
                return;
            }

            if (value == 0) {
                if (connection.name.size() == 0 || input.hasRemaining()) {
                    closeConnection(key);
                    return;
                }

                request(key, connection.name.toString(StandardCharsets.US_ASCII));
                return;
            }

            if (connection.name.size() == Protocol.MAX_NAME_BYTES) {
                closeConnection(key);
                return;
            }

            connection.name.write(value);
        }
    }

    private void request(SelectionKey key, String name) {
        Entry entry = cache.get(name);

        if (entry == null) {
            entry = new Entry();
            cache.put(name, entry);

            workers.execute(() -> {
                Completed result;

                try {
                    result = new Completed(name, generator.generate(name), null);
                } catch (Exception e) {
                    result = new Completed(name, null, e);
                }

                completed.add(result);
                selector.wakeup();
            });
        }

        Connection connection = (Connection) key.attachment();
        connection.entry = entry;

        if (entry.response == null) {
            entry.waiting.add(key);
        } else {
            prepareWrite(key, entry.response);
        }
    }

    private void drainCompleted() {
        Completed result;

        while ((result = completed.poll()) != null) {
            Entry entry = cache.get(result.name());

            if (result.error() != null) {
                System.err.println("Ошибка генерации: " + result.error());
                cache.remove(result.name());

                for (SelectionKey key : Set.copyOf(entry.waiting)) {
                    closeConnection(key);
                }

                continue;
            }

            entry.response = result.response();

            for (SelectionKey key : entry.waiting) {
                if (key.isValid()) {
                    prepareWrite(key, entry.response);
                }
            }

            entry.waiting.clear();
        }
    }

    private void prepareWrite(SelectionKey key, byte[] response) {
        Connection connection = (Connection) key.attachment();

        connection.output = ByteBuffer.wrap(response).asReadOnlyBuffer();
        key.interestOps(SelectionKey.OP_READ | SelectionKey.OP_WRITE);
    }

    private void write(SelectionKey key) throws IOException {
        Connection connection = (Connection) key.attachment();
        ((SocketChannel) key.channel()).write(connection.output);

        if (!connection.output.hasRemaining()) {
            closeConnection(key);
        }
    }

    private void closeConnection(SelectionKey key) {
        Connection connection = (Connection) key.attachment();

        if (connection.entry != null) {
            connection.entry.waiting.remove(key);
        }

        key.cancel();

        try {
            key.channel().close();
        } catch (IOException ignored) {
        }
    }

    @Override
    public void close() {
        running = false;
        selector.wakeup();
    }

    public static void main(String[] args) throws Exception {
        Arguments options = new Arguments(args,
                Set.of("--host", "--port", "--threads", "--signing-key", "--issuer"), Set.of("--help"));

        if (options.has("--help")) {
            System.out.println("KeyServer --signing-key issuer.key --issuer \"CN=J1 Issuer\" "
                    + "[--host 0.0.0.0] [--port 8080] [--threads N]");
            return;
        }

        PrivateKey signingKey = Crypto.readSigningKey(Path.of(options.required("--signing-key")));
        X500Name issuer = new X500Name(options.required("--issuer"));
        int threads = options.integer("--threads", Runtime.getRuntime().availableProcessors(), 1, Integer.MAX_VALUE);
        int port = options.integer("--port", 8080, 1, 65535);

        try (KeyServer server = new KeyServer(new InetSocketAddress(options.get("--host", "0.0.0.0"), port),
                threads, name -> Crypto.generate(name, signingKey, issuer))) {
            Runtime.getRuntime().addShutdownHook(new Thread(server::close));
            System.out.println("Сервер слушает " + options.get("--host", "0.0.0.0") + ":" + server.port()
                    + "; потоков генерации: " + threads);

            server.run();
        }
    }
}
