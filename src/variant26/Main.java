package variant26;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Читает конфигурацию со стандартного ввода и записывает результат в файл. */
public final class Main {
    /** Число аргументов при запуске с ключом выходного файла. */
    private static final int OUTPUT_ARGUMENT_COUNT = 2;
    /** Значение, которое Reader возвращает при достижении конца потока. */
    private static final int END = -1;

    /** Запрещает создание экземпляров класса точки входа. */
    private Main() {
    }

    /**
     * Запускает программу командной строки.
     *
     * @param args аргументы в формате {@code --output <путь>}
     */
    public static void main(String[] args) {
        try {
            Path output = outputPath(args);
            String toml = ConfigCompiler.compile(readInput());
            Files.writeString(output, toml, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException | IOException error) {
            System.err.println("Ошибка: " + error.getMessage());
            System.exit(1);
        }
    }

    /**
     * Проверяет ключ и извлекает путь из аргументов.
     *
     * @param args аргументы командной строки
     * @return путь к выходному файлу
     * @throws IllegalArgumentException при неверных аргументах
     */
    private static Path outputPath(String[] args) {
        if (args.length != OUTPUT_ARGUMENT_COUNT || !args[0].equals("--output") || args[1].isBlank()) {
            throw new IllegalArgumentException("Использование: run.bat --output <файл.toml> < <входной файл>");
        }
        return Path.of(args[1]);
    }

    /**
     * Читает стандартный ввод в кодировке UTF-8.
     *
     * @return полный входной текст
     * @throws IOException если ввод не удалось прочитать или декодировать
     */
    private static String readInput() throws IOException {
        Reader reader = new InputStreamReader(System.in, StandardCharsets.UTF_8.newDecoder());
        StringBuilder source = new StringBuilder();
        final int bufferSize = 4096;
        char[] buffer = new char[bufferSize];
        int length;
        while ((length = reader.read(buffer)) != END) {
            source.append(buffer, 0, length);
        }
        return source.toString();
    }
}
