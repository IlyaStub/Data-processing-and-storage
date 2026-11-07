package org.example.keyserver;

import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.nio.ByteBuffer;

final class Protocol {

    static final int MAX_NAME_BYTES = 1024;
    private static final int MAX_FILE_BYTES = 1024 * 1024;

    private Protocol() { }

    static byte[] response(byte[] key, byte[] certificate) {
        return ByteBuffer.allocate(8 + key.length + certificate.length)
                .putInt(key.length).putInt(certificate.length).put(key).put(certificate).array();
    }

    static Files readResponse(DataInputStream input) throws IOException {
        int keyLength = input.readInt();
        int certificateLength = input.readInt();

        if (keyLength <= 0 || keyLength > MAX_FILE_BYTES
                || certificateLength <= 0 || certificateLength > MAX_FILE_BYTES) {
            throw new IOException("Некорректные размеры ответа");
        }

        return new Files(readExactly(input, keyLength), readExactly(input, certificateLength));
    }

    private static byte[] readExactly(DataInputStream input, int length) throws IOException {
        byte[] bytes = input.readNBytes(length);

        if (bytes.length != length) {
            throw new EOFException("Сервер закрыл соединение до конца ответа");
        }

        return bytes;
    }

    static void validateName(String name) {
        if (name.isEmpty() || name.length() > MAX_NAME_BYTES
                || name.chars().anyMatch(c -> c == 0 || c > 127)) {
            throw new IllegalArgumentException("Имя: от 1 до 1024 ASCII-символов без NUL");
        }
    }

    record Files(byte[] key, byte[] certificate) { }
}
