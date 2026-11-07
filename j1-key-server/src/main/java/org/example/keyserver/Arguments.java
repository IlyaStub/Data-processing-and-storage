package org.example.keyserver;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

final class Arguments {

    private final Map<String, String> values = new HashMap<>();

    Arguments(String[] args, Set<String> options, Set<String> flags) {
        for (int i = 0; i < args.length; i++) {
            String name = args[i];

            if (!options.contains(name) && !flags.contains(name)) {
                throw new IllegalArgumentException("Неизвестный параметр: " + name);
            }

            String value = "true";

            if (!flags.contains(name)) {
                if (++i == args.length) {
                    throw new IllegalArgumentException("Не задано значение " + name);
                }

                value = args[i];
            }

            if (values.putIfAbsent(name, value) != null) {
                throw new IllegalArgumentException("Повторный параметр: " + name);
            }
        }
    }

    String required(String name) {
        String value = values.get(name);

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Нужен параметр " + name);
        }

        return value;
    }

    String get(String name, String fallback) {
        return values.getOrDefault(name, fallback);
    }

    boolean has(String name) {
        return values.containsKey(name);
    }

    int integer(String name, int fallback, int min, int max) {
        int value = Integer.parseInt(get(name, Integer.toString(fallback)));

        if (value < min || value > max) {
            throw new IllegalArgumentException(name + " должен быть от " + min + " до " + max);
        }

        return value;
    }
}
