# CTS Redirect

[English](README.md) | [Русский](README_RU.md)

Минималистичный LSPosed-модуль, который перехватывает штатное удержание нижней полоски жестов (Circle to Search) напрямую внутри `system_server` и перенаправляет его на нужное действие — без сторонних оверлеев поверх экрана, фоновых служб и доступа в интернет.

**Примечание:** Модуль изначально создавался с помощью ИИ (Gemini Neon) для личного использования и выложен в открытый доступ по причине того что возможно кому то он окажется полезным. Основные функции протестированы на моём устройстве, но на других прошивках возможны особенности работы.

## Требования

* **Android 15+** со стандартным AOSP-сервисом `ContextualSearchManagerService`
* **LSPosed** (API 93+ с поддержкой `xposedsharedprefs`)
* Включённый штатный **Circle to Search** (удержание полоски жестов) в настройках системной навигации

> **О совместимости:** Работает на AOSP и глобальных прошивках, где удержание полоски вызывает `ContextualSearchManagerService`. Не работает на Android 14 и ниже, а также на прошивках, где жест полоски реализован в обход стандартного сервиса AOSP.

## Возможности

* **Быстрое включение/выключение перехвата** без перезагрузки (при отключении срабатывает родной Circle to Search).
* **4 режима действия:**
  1. **Помощник по умолчанию** — вызывает системного цифрового помощника по умолчанию.
  2. **Broadcast (Intent)** — отправляет broadcast напрямую из `system_server` (root не требуется).
  3. **Приложение / Activity** — запускает выбранное приложение или явный компонент `пакет/активити`.
  4. **Shell-команда** — выполняет команду через `sh` либо через `su` при включённой галочке root (таймаут 15 с).
* **Безопасность и минимализм:**
  * Нет разрешения `INTERNET`.
  * Нет фоновых сервисов.
  * Права root нужны только при явном включении галочки `Запускать от root (su)` в режиме Shell.
  * Внутренний ресивер команд защищён `signature`-разрешением `android.permission.INTERNAL_SYSTEM_WINDOW` и читает команду только из локальных настроек модуля, игнорируя extras входящего Intent.

## Установка

1. Скачайте и установите APK из раздела **Releases**.
2. Откройте **LSPosed**, включите **CTS Redirect** для **System Framework (`android`)** и перезагрузите смартфон.
3. Убедитесь, что в настройках навигации включён штатный **Circle to Search** на удержание полоски.
4. Откройте **CTS Redirect** (из лаунчера или через шестерёнку в LSPosed), выберите действие и нажми **Сохранить**. Изменения применяются сразу без перезагрузки.

### Пример: запуск TextGrab (оффлайн OCR)

* Режим: **Broadcast (Intent)**
* Action: `com.arslan.textgrab.action.CAPTURE`
* Package: `com.arslan.textgrab`

## Диагностика

Если после перезагрузки при удержании полоски всё равно открывается Google, проверьте наличие сервиса и статус хука:

```sh
su -c "service check contextual_search"
su -c "logcat -d | grep -i CTSRedirect"
```

В норме вывод содержит `Service contextual_search: found` и `CTSRedirect: hooked methods = 1` (или больше).

## Сборка из исходников

Gradle и Android Studio не нужны — проект собирается напрямую на телефоне в Termux или на Linux.

1. Установите утилиты: `openjdk-17` (или выше), `aapt2`, `d8`, `apksigner`, `zip` и при наличии `zipalign`.
2. Положите `android.jar` (API 35/36) и `xposed-api-82.jar` в папку `libs/`:
   ```sh
   mkdir -p libs
   curl -fSL -o libs/android.jar [https://raw.githubusercontent.com/Sable/android-platforms/master/android-36/android.jar](https://raw.githubusercontent.com/Sable/android-platforms/master/android-36/android.jar)
   curl -fSL -o libs/xposed-api-82.jar [https://api.xposed.info/de/robv/android/xposed/api/82/api-82.jar](https://api.xposed.info/de/robv/android/xposed/api/82/api-82.jar)
   ```
3. Запустите `./build.sh`. Если рядом нет `release.keystore`, скрипт сам создаст локальный `debug.keystore`.

## Лицензия

[MIT](LICENSE)
