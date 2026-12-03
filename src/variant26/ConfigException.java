package variant26;

/** Сообщает об ошибке в исходной конфигурации. */
final class ConfigException extends IllegalArgumentException {
    /** Идентификатор версии сериализуемого класса. */
    private static final long serialVersionUID = 1L;

    /**
     * Создаёт исключение с сообщением для пользователя.
     *
     * @param message описание ошибки
     */
    ConfigException(String message) {
        super(message);
    }

    /**
     * Добавляет к сообщению позицию в исходном тексте.
     *
     * @param line номер строки с единицы
     * @param column номер столбца с единицы
     * @param message описание ошибки
     * @return исключение с координатами ошибки
     */
    static ConfigException at(int line, int column, String message) {
        return new ConfigException("Строка " + line + ", столбец " + column + ": " + message);
    }

    /**
     * Создаёт сообщение о недопустимом или незавершённом токене.
     *
     * @param line номер строки
     * @param column номер столбца
     * @return исключение с координатами лексической ошибки
     */
    static ConfigException lexical(int line, int column) {
        return at(line, column, "недопустимый символ или незакрытая строка/комментарий");
    }

    /**
     * Создаёт сообщение о токене, который не соответствует грамматике.
     *
     * @param line номер строки
     * @param column номер столбца
     * @param details сообщение синтаксического анализатора
     * @return исключение с координатами синтаксической ошибки
     */
    static ConfigException syntax(int line, int column, String details) {
        return at(line, column, "синтаксическая ошибка: " + details);
    }

    /**
     * Создаёт сообщение об ошибке при чтении последовательности токенов.
     *
     * @param details сообщение лексического анализатора
     * @return исключение с описанием ошибки
     */
    static ConfigException input(String details) {
        return new ConfigException("Ошибка чтения конфигурации: " + details);
    }
}
