package variant26;

import java.util.Locale;

/** Проверяет преобразование исходного языка в TOML и диагностику ошибок. */
public final class ConfigCompilerTest {
    /** Был ли хотя бы один результат, который не совпал с ожидаемым. */
    private boolean failed;

    /** Создаёт набор проверок. */
    private ConfigCompilerTest() {
    }

    /**
     * Запускает все проверки и выводит результат каждой.
     *
     * @param args аргументы командной строки, которые тесты не используют
     */
    public static void main(String[] args) {
        ConfigCompilerTest tests = new ConfigCompilerTest();
        tests.checkValues();
        tests.checkErrors();
        if (tests.failed) {
            System.exit(1);
        }
    }

    /** Проверяет вывод значений, вложенность и вычисление констант. */
    private void checkValues() {
        expect("Пустой документ", "", "");
        expect("Два комментария", "--[[первый\nмногострочный]] --[[ второй ]]", "");
        String declarations = """
                --[[
                Настройки веб-сервера
                ]]
                host := 'localhost';
                port := 8080;
                listeners := ({^(host), ^(port)});
                """;
        expect("Только объявления", declarations, "");
        expect("Объявления и отдельная строка", declarations + "'string'\n", "a='string'\n");
        expect("Объявления и итоговая ссылка", declarations + "^(listeners)\n", "a=['localhost', 8080]\n");
        expect("Имя с цифрой и число с ведущими нулями", "port_2 := 00080; ^(port_2)", "a=80\n");
        expect("Максимальное целое число", "9223372036854775807", "a=9223372036854775807\n");
        expect("Строка Unicode и пустая строка",
                "({'Москва 🌐', ''})", "a=['Москва 🌐', '']\n");
        expect("Экранирование строки", "'строка \"да\" \\ \n\t--[[x]]'",
                "a=\"строка \\\"да\\\" \\\\ \\n\\t--[[x]]\"\n");
        expect("Вложенный и пустой массивы, ссылки на константы",
                "one := 1; aliases := ({^(one), ({'x', ({}), ^(one)})}); copy := ^(aliases); ^(copy)",
                "a=[1, ['x', [], 1]]\n");
        expect("Комментарий внутри массива",
                "( { 42, --[[ это комментарий ]]\n 'файл' } )", "a=[42, 'файл']\n");
        expect("Переносы строк Windows и ссылка на строку",
                "label := 'A';\r\ncopy := ^(label);\r\n^(copy)", "a='A'\n");
        expect("Три итоговых выражения", "1 'text' 3", "a=1\nb='text'\nc=3\n");
    }

    /** Проверяет синтаксические, лексические и семантические ошибки. */
    private void checkErrors() {
        reject("Пропущена точка с запятой", "x := 1", "синтаксическая ошибка");
        reject("Пропущена запятая в массиве", "x := ({1 2});", "синтаксическая ошибка");
        reject("Лишняя запятая в массиве", "x := ({1,});", "синтаксическая ошибка");
        reject("Незакрытый массив", "x := ({1};", "синтаксическая ошибка");
        reject("Пустая ссылка на константу", "x := ^();", "синтаксическая ошибка");
        reject("Дробное число", "x := 1.5;", "недопустимый символ");
        reject("Отрицательное число", "x := -1;", "недопустимый символ");
        reject("Заглавная буква в имени", "X := 1;", "строка 1");
        reject("Незакрытая строка", "x := 'oops;", "незакрытая строка");
        reject("Незакрытый комментарий", "--[[ oops", "комментарий");
        reject("Позиция ошибки после комментария",
                "--[[ header\r\n]]\r\nx := ^(missing);", "строка 3, столбец 8");
        reject("Ссылка до объявления", "x := ^(later); later := 1;", "неизвестная константа");
        reject("Повторное объявление", "x := 1; x := 2;", "повторное объявление");
        reject("Число превышает диапазон long", "x := 9223372036854775808;", "число больше");
        reject("Недопустимый символ после объявления", "x := 1; @", "недопустимый символ");
        reject("Неизвестная константа в результате", "^(missing)", "неизвестная константа");
    }

    /**
     * Сравнивает полученный TOML с ожидаемым текстом.
     *
     * @param name название теста
     * @param source исходная конфигурация
     * @param expected эталонный TOML
     */
    private void expect(String name, String source, String expected) {
        try {
            String actual = ConfigCompiler.compile(source);
            report(name, source, expected.equals(actual), "TOML:\n" + display(actual),
                    "Ожидаемый TOML:\n" + display(expected));
        } catch (ConfigException error) {
            report(name, source, false, "Ошибка: " + error.getMessage(), "Ожидаемый TOML:\n" + display(expected));
        }
    }

    /**
     * Проверяет, что исходный текст отклонён с ожидаемой диагностикой.
     *
     * @param name название теста
     * @param source ошибочная конфигурация
     * @param messagePart ожидаемая часть сообщения в нижнем регистре
     */
    private void reject(String name, String source, String messagePart) {
        String expected = "Ожидалось сообщение с текстом «" + messagePart + "».";
        try {
            String actual = ConfigCompiler.compile(source);
            report(name, source, false, "Получен TOML:\n" + display(actual), expected);
        } catch (ConfigException error) {
            String message = error.getMessage();
            boolean passed = message.toLowerCase(Locale.ROOT).contains(messagePart);
            report(name, source, passed, "Ошибка: " + message, expected);
        }
    }

    /**
     * Показывает вход и результат проверки, а при сбое выводит эталон.
     *
     * @param name название теста
     * @param source исходная конфигурация
     * @param passed совпал ли результат с эталоном
     * @param actual то, что выдала программа
     * @param expected описание ожидаемого результата
     */
    private void report(String name, String source, boolean passed, String actual, String expected) {
        System.out.println((passed ? "[PASS] " : "[FAIL] ") + name);
        System.out.println("Вход:\n" + display(source));
        System.out.println(actual);
        if (!passed) {
            failed = true;
            System.out.println(expected);
        }
        System.out.println();
    }

    /**
     * Приводит текст к виду, удобному для вывода в терминале.
     *
     * @param text входная конфигурация или результат
     * @return текст без лишних переносов в конце или пометка о пустом тексте
     */
    private String display(String text) {
        return text.isEmpty() ? "(пусто)" : text.stripTrailing();
    }
}
