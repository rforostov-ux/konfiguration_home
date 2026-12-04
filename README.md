# Конфигурационное управление. Вариант 26

Утилита на Java читает учебную конфигурацию из стандартного ввода и записывает
TOML в файл по ключу `--output`. Лексер и парсер генерируются ANTLR 2.7.7 из
`src/Config.g`. При ошибке исходного текста программа выводит диагностику
с координатами в stderr и завершается с кодом 1.

## Сборка и запуск

Нужны JDK 17 или новее в PATH и ANTLR 2.7.7. Скрипт автоматически находит ANTLR
в `lib\groovy.jar` стандартной установки IntelliJ IDEA в `C:\Program Files\JetBrains`.
Для другой установки можно положить `antlr-2.7.7.jar` в папку `.deps` или указать
его полный путь в переменной `ANTLR_JAR`. Официальный JAR доступен
[в Maven Central](https://repo.maven.apache.org/maven2/antlr/antlr/2.7.7/antlr-2.7.7.jar).

Команды для PowerShell из папки проекта:

```powershell
.\run.bat
.\run.bat doc
cmd /c "run.bat --output build\web.toml < examples\web.conf"
Get-Content -Encoding UTF8 .\build\web.toml
```

| Команда или настройка | Назначение |
|---|---|
| `run.bat` или `run.bat test` | Сборка и полный прогон тестов с результатом каждой проверки. |
| `run.bat build` | Генерация парсера и сборка Java-классов. |
| `run.bat doc` | Строгий Javadoc в `build/javadoc/index.html`. |
| `--output путь` | Путь к выходному TOML. Конфигурация передаётся через stdin. |
| `ANTLR_JAR` | Путь к отдельному ANTLR 2.7.7 JAR при необходимости. |

В IntelliJ IDEA открой папку проекта. Для навигации по Java-коду пометь
`src` как Sources Root и `build/generated` как Generated Sources Root после
сборки. При запуске из IDE добавь `build/parser-runtime.jar` в зависимости
модуля. В терминале скрипт сам указывает пути к исходникам и зависимости.

## Учебный язык

| Конструкция | Пример |
|---|---|
| Многострочный комментарий | `--[[текст комментария]]` |
| Целое число | `42`, шаблон `\d+` |
| Строка | `'Москва'` |
| Массив | `({1, 'строка', ({2, 3})})` |
| Имя | `station_1`, шаблон `[a-z][a-z0-9_]*` |
| Объявление константы | `port := 8080;` |
| Вычисление константного выражения | `^(port)` |

Объявления `имя := значение;` сохраняют значения в таблице констант. Ссылка
`^(имя)` подставляет ранее вычисленное значение, в том числе внутри массива.
Повторное объявление и неизвестное имя вызывают диагностику. Массивы
могут быть пустыми и вложенными. Десятичные числа от 0 до `Long.MAX_VALUE`
записываются без ведущих нулей. Для многострочного текста и управляющих
символов используется экранирование TOML. Вход и выход используют UTF-8.

По примеру преподавателя после объявлений допускается одно итоговое
выражение без точки с запятой. Его значение записывается под ключом `a`
в корневой таблице TOML. Если выражения нет, выходной файл имеет размер 0 байт.

```text
host := 'localhost';
port := 8080;
listeners := ({^(host), ^(port)});
```

Для этого входа TOML пустой. Если добавить строку `'string'` в конец,
получится `a='string'`. Если добавить `^(listeners)`, получится
`a=['localhost', 8080]`. При ошибке разбора существующий выходной файл
сохраняет содержимое.

## Примеры

| Входной файл | Предметная область | Итоговое выражение |
|---|---|---|
| `examples/web.conf` | Конфигурация веб-сервера | `^(listeners)` |
| `examples/game.conf` | Конфигурация игрового лобби | `^(lobby)` |
| `examples/weather.conf` | Конфигурация погодной станции | `^(schedule)` |

```powershell
cmd /c "run.bat --output build\web.toml < examples\web.conf"
cmd /c "run.bat --output build\game.toml < examples\game.conf"
cmd /c "run.bat --output build\weather.toml < examples\weather.conf"
```

## Структура кода

| Элемент | Что делает |
|---|---|
| `Main.main`, `Main.outputPath`, `Main.readInput` | Управляют CLI, проверяют ключ и читают UTF-8 из stdin. |
| `ConfigCompiler.compile` | Передаёт нормализованный исходный текст парсеру. |
| `ConfigCompiler.define`, `ConfigCompiler.resolve` | Добавляют константу и находят её вычисленное значение. |
| `ConfigCompiler.formatNumber`, `quote`, `escape` | Форматируют числа и строки TOML. |
| `ConfigCompiler.toToml` | Формирует итоговую корневую таблицу. |
| `ConfigException.at`, `lexical`, `syntax`, `input` | Формируют диагностику ошибок. |
| `ConfigParser.translate`, `document`, `declaration` | Разбирают документ и объявления. |
| Правила `value`, `array` и `ConfigLexer` | Распознают значения, массивы и токены учебного языка. |
| `ConfigCompilerTest.main`, `checkValues`, `checkErrors` | Запускают проверки языка и обработки ошибок. |
| `ConfigCompilerTest.expect`, `reject` | Сверяют текст TOML или диагностику с ожиданием. |
| `ConfigCompilerTest.report`, `display` | Показывают результат каждой проверки и её входные данные. |

Конструктор `ConfigCompiler` создаёт таблицу для одного документа.
Конструктор `ConfigException` хранит сообщение об ошибке. Конструкторы
`Main` и `ConfigCompilerTest` закрывают создание экземпляров этих классов.
Папка `build` содержит артефакты сборки и исключена через `.gitignore`.

## Репозиторий для сдачи

```powershell
git init -b main
git add .gitignore build.ps1 run.bat src
git commit -m "feat(parser): implement variant 26 TOML conversion"
git add tests examples
git commit -m "test(parser): cover syntax, errors and three examples"
git add README.md
git commit -m "docs(readme): describe syntax and verification"
```

Добавь HTTPS-адрес публичного репозитория как `origin`, отправь ветку `main`
через `git push -u origin main` и укажи ссылку в СДО.
