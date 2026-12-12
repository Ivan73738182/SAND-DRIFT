# SAND-DRIFT — Android project

Это нативный Android-проект на Kotlin. Игра рисуется Android Canvas, не открывает браузер и не использует WebView.

## Получить APK через GitHub Actions

1. Создай пустой GitHub-репозиторий `SAND-DRIFT`.
2. Загрузи **содержимое этой папки** в корень репозитория.
3. Открой вкладку **Actions** и дождись завершения workflow `Build Android APK`.
4. Открой завершённый запуск workflow → **Artifacts** → `SAND-DRIFT-debug-apk`.
5. Скачай ZIP артефакта, распакуй его и установи `app-debug.apk` на Android.

## Локальная сборка
Нужны JDK 17, Android SDK и Gradle 8.9+:
```bash
gradle assembleDebug
```
APK появится в `app/build/outputs/apk/debug/app-debug.apk`.

## Управление
- Джойстик слева: вперёд/назад и поворот.
- Кнопка справа: тормоз.
- Телефон должен быть в горизонтальном положении.

Это первая игровая сборка-прототип: простая 2D-графика и базовая физика. Это не готовая игра уровня GTA и пока без звука, миссий или выбора машин.
