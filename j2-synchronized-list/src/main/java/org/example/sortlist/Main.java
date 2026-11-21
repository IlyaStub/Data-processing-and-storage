package org.example.sortlist;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;

public final class Main {
    private Main() {
    }

    public static void main(final String[] args) throws IOException {
        if (args.length != 4 || !(args[0].equals("linked") || args[0].equals("array"))) {
            System.out.println("Использование: Main linked|array число_нитей задержка_между_мс задержка_внутри_мс");
            return;
        }

        final int count = Integer.parseInt(args[1]);
        final long between = Long.parseLong(args[2]);
        final long inside = Long.parseLong(args[3]);

        if (count < 1 || between < 0 || inside < 0) {
            throw new IllegalArgumentException("Число нитей и задержки должны быть положительными");
        }

        final SortableList list = args[0].equals("linked") ? new LinkedStringList() : new ArrayStringList();
        final Sorters sorters = new Sorters(list, count, between, inside);

        System.out.println("Введите строки. Пустая строка — вывод списка; EOF — завершение.");

        try (sorters; final BufferedReader reader = new BufferedReader(new InputStreamReader(System.in))) {
            String line;

            while ((line = reader.readLine()) != null) {
                if (line.isEmpty()) {
                    System.out.println("--- список ---");

                    for (final String value : list) {
                        System.out.println(value);
                    }

                    System.out.println("--- шагов: " + sorters.steps() + " ---");
                } else {
                    list.addFirst(line);
                }
            }
        }

        System.out.println("Всего завершённых шагов: " + sorters.steps());
    }
}
