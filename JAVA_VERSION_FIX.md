# Проблема с версией Java

## Проблема

Ошибка компиляции: `java.lang.IllegalArgumentException: 25.0.1`

**Причина:** Используется Java 25.0.1, которая не поддерживается текущей версией Kotlin компилятора.

## Решение

### Вариант 1: Использовать Java 21 (рекомендуется)

```bash
# Установить Java 21 через Homebrew
brew install openjdk@21

# Установить как текущую версию Java
export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home
```

### Вариант 2: Использовать Java 17

```bash
# Установить Java 17
brew install openjdk@17

# Установить как текущую версию Java
export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home
```

### Вариант 3: Использовать JDK из Android Studio

Android Studio поставляется с JDK 21, который должен работать:

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
```

## Проверка

После установки правильной версии Java:

```bash
java -version  # Должно показать Java 17 или 21
./gradlew clean
./gradlew :app:assembleDebug
```

## Примечание

Файлы KorGE3D были удалены, так как зависимости не найдены. Проект теперь использует OpenGL/C++ движок.

