package org.example.keyserver;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.KeyPair;

public final class SigningKeyTool {

    public static void main(String[] args) throws Exception {
        if (args.length != 1) {
            System.out.println("SigningKeyTool <путь-без-расширения>, например: issuer");
            return;
        }

        Path key = Path.of(args[0] + ".key");
        Path pub = Path.of(args[0] + ".pub");

        if (Files.exists(key) || Files.exists(pub)) {
            throw new IllegalArgumentException("Файлы ключа уже существуют");
        }

        KeyPair pair = Crypto.generateRsa(3072);

        Files.write(key, Crypto.pem("PRIVATE KEY", pair.getPrivate().getEncoded()), StandardOpenOption.CREATE_NEW);
        Files.write(pub, Crypto.pem("PUBLIC KEY", pair.getPublic().getEncoded()), StandardOpenOption.CREATE_NEW);

        System.out.println("Созданы " + key + " и " + pub);
    }
}
