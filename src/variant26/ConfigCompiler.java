package variant26;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** Вычисляет значения констант и формирует текст TOML. */
public final class ConfigCompiler {
    /** Верхняя граница диапазона ASCII, исключаемого из строк TOML. */
    private static final char DEL = '\u007f';

    /** Верхняя граница управляющих символов ASCII с кодами от 0 до 31. */
    private static final char FIRST_PRINTABLE = ' ';

    /** Константы в порядке объявления. Значения хранятся в синтаксисе TOML. */
    private final Map<String, String> constants = new LinkedHashMap<>();

    /** Создаёт пустую таблицу констант для одного документа. */
    ConfigCompiler() {
    }

    /**
     * Преобразует документ учебного языка в TOML.
     *
     * @param source исходный текст конфигурации
     * @return текст TOML с вычисленными значениями
     * @throws IllegalArgumentException если конфигурация содержит ошибку
     */
    public static String compile(String source) {
        return ConfigParser.translate(source.replace("\r\n", "\n").replace('\r', '\n'));
    }

    /**
     * Сохраняет новое объявление константы.
     *
     * @param name имя константы
     * @param value вычисленное значение в синтаксисе TOML
     * @param line строка объявления
     * @param column столбец объявления
     * @throws ConfigException если имя уже объявлено
     */
    void define(String name, String value, int line, int column) {
        if (constants.putIfAbsent(name, value) != null) {
            throw ConfigException.at(line, column, "повторное объявление константы «" + name + "»");
        }
    }

    /**
     * Возвращает значение ранее объявленной константы.
     *
     * @param name имя константы
     * @param line строка ссылки
     * @param column столбец ссылки
     * @return значение в синтаксисе TOML
     * @throws ConfigException если константа ещё не объявлена
     */
    String resolve(String name, int line, int column) {
        String value = constants.get(name);
        if (value == null) {
            throw ConfigException.at(line, column, "неизвестная константа «" + name + "»");
        }
        return value;
    }

    /**
     * Форматирует целое число в десятичной записи TOML.
     *
     * @param digits цифры исходного числа
     * @param line строка числа
     * @param column столбец числа
     * @return число без ведущих нулей
     * @throws ConfigException если число выходит за пределы типа {@code long}
     */
    String formatNumber(String digits, int line, int column) {
        try {
            return Long.toString(Long.parseLong(digits));
        } catch (NumberFormatException error) {
            throw ConfigException.at(line, column, "число больше " + Long.MAX_VALUE);
        }
    }

    /**
     * Создаёт строку TOML в двойных кавычках.
     *
     * @param value содержимое исходной строки
     * @return строка TOML с экранированными кавычками и управляющими символами
     */
    String quote(String value) {
        StringBuilder result = new StringBuilder("\"");
        for (int index = 0; index < value.length(); index++) {
            result.append(escape(value.charAt(index)));
        }
        return result.append('"').toString();
    }

    /**
     * Экранирует символ, если этого требует синтаксис строк TOML.
     *
     * @param character исходный символ
     * @return символ или его экранированная запись
     */
    private String escape(char character) {
        return switch (character) {
            case '"' -> "\\\"";
            case '\\' -> "\\\\";
            case '\n' -> "\\n";
            case '\t' -> "\\t";
            default -> character < FIRST_PRINTABLE || character == DEL
                    ? String.format(Locale.ROOT, "\\u%04X", (int) character)
                    : String.valueOf(character);
        };
    }

    /**
     * Собирает объявления в документ TOML.
     *
     * @return текст в порядке объявления констант
     */
    String toToml() {
        StringBuilder result = new StringBuilder();
        for (Map.Entry<String, String> constant : constants.entrySet()) {
            result.append(constant.getKey()).append(" = ").append(constant.getValue()).append('\n');
        }
        return result.toString();
    }
}
