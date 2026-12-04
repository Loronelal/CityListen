# CityListen

**Персональный аудиогид по городу.** Идёшь — слушаешь, что интересного рядом: приложение определяет местоположение, находит ближайшее место, собирает факты из OpenStreetMap и Википедии и озвучивает короткий рассказ.

[![Android tests](https://github.com/Loronelal/CityListen/actions/workflows/android-tests.yml/badge.svg)](https://github.com/Loronelal/CityListen/actions/workflows/android-tests.yml)
![domain coverage](https://img.shields.io/badge/domain%20coverage-96.2%25-brightgreen)
![ViewModel coverage](https://img.shields.io/badge/ViewModel%20coverage-93.0%25-brightgreen)
![tests](https://img.shields.io/badge/tests-206%20passed-brightgreen)
![minSdk](https://img.shields.io/badge/minSdk-24-blue)
![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF)

![Экраны CityListen](docs/screenshots/overview.png)

## Проблема

Готовые аудиогиды покрывают только популярные маршруты. В обычном районе человеку нечего послушать: приложения показывают статичные статьи, не озвучивают их и не работают по принципу «здесь и сейчас».

## Решение

CityListen превращает прогулку в аудиоэкскурсию:

- определяет текущую точку и ближайшее место;
- подтягивает факты из OSM, Wikidata и Wikipedia;
- генерирует короткий рассказ на русском или английском;
- озвучивает его через TTS и сохраняет в историю;
- показывает сохранённые рассказы на карте.

Если рядом нет известного объекта, приложение не выдумывает историю: оно рассказывает про адрес и называет то, что действительно находится рядом.

## Возможности

- **Прогулка** — GPS, адрес, ближайшее место, рассказ, пауза/стоп озвучки.
- **Карта** — маркеры сохранённых рассказов и переход к истории.
- **История** — рассказы по дням, поиск по сохранённым местам.
- **Настройки** — русский/английский, светлая/тёмная/системная тема, геолокация.
- **Профиль** — локальное имя без регистрации и аккаунта.
- **Онбординг и разрешения** — понятные экраны входа и отказа.
- **Офлайн-поведение** — локальный fallback-рассказ, если сервер недоступен.
- **Адаптивность** — телефон, планшет, альбомная ориентация.

## Архитектура

```mermaid
flowchart LR
    UI[Compose UI\npresentation] --> UC[Use cases\ndomain]
    UC --> REPO[Repositories\ndata]
    REPO --> LOCAL[Room / DataStore]
    REPO --> OSM[Overpass / Nominatim]
    REPO --> WIKI[Wikipedia / Wikidata]
    REPO --> API[CityListen API\nCloudflare Worker]
    API --> LLM[Workers AI / LLM]
    API --> CACHE[KV cache]
    UI --> TTS[Android TTS]
```

Модули:

| Модуль | Ответственность |
|---|---|
| `app` | точка входа, Hilt, release-конфиг |
| `presentation` | Compose-экраны, ViewModel, навигация |
| `domain` | модели, use case, интерфейсы репозиториев |
| `data` | Room, DataStore, Retrofit, OSM/Wikipedia, мапперы |
| `di` | Hilt-модули |
| `server` | Cloudflare Worker: JWT, LLM, кеш, D1 |

## Стек

- **Android:** Kotlin 2.2.10, Jetpack Compose, Material 3, Hilt, Room, DataStore, Retrofit/OkHttp, osmdroid, TTS.
- **Server:** Cloudflare Workers, TypeScript, Workers AI, KV, D1.
- **Данные:** OpenStreetMap (Overpass, Nominatim), Wikipedia/Wikidata.
- **Качество:** JUnit, kotlinx-coroutines-test, Turbine, MockK, Compose UI Test, Hilt Testing, Kover, Android Lint, GitHub Actions.

## Быстрый старт

### Android

```bash
cd android
./gradlew :app:assembleDebug
```

Установить на устройство:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Приложение ходит на задеплоенный сервер `https://citylisten-api.citylisten.workers.dev/`. Для локального сервера поменяй `BASE_URL` в `data/src/main/java/com/citylisten/data/remote/NetworkModule.kt`.

### Release APK

Release-сборка включает R8, shrink resources и подпись. Для локальной сборки создай `android/keystore.properties`:

```properties
storeFile=../.secrets/release.jks
storePassword=...
keyAlias=citylisten
keyPassword=...
```

```bash
cd android
./gradlew :app:assembleRelease
```

APK: `app/build/outputs/apk/release/app-release.apk`.

При пуше тега `v*` workflow `.github/workflows/android-release.yml` собирает подписанный APK и прикладывает его артефактом. Для этого в настройках репозитория нужны секреты:

- `KEYSTORE_BASE64` — `release.jks` в base64 (`base64 -w0 release.jks`);
- `KEYSTORE_PASSWORD` — пароль хранилища;
- `KEY_ALIAS` — `citylisten`;
- `KEY_PASSWORD` — пароль ключа.

Если секреты не заданы, workflow пропускает сборку с предупреждением и завершается успешно; APK из draft-релиза всё равно доступен.

### Публикация GitHub Release

1. Запушить `main` и тег: `git push origin main && git push origin v1.0`.
2. Открыть [Releases](https://github.com/Loronelal/CityListen/releases), выбрать draft **CityListen 1.0**.
3. Нажать **Publish release** — тег `v1.0` уже будет указывать на нужный коммит, APK и видео приложены к draft.

### Server

```bash
cd server
npm install
npm test
npx wrangler deploy
```

### Тесты

```bash
cd android
./gradlew :domain:test :data:testDebugUnitTest :presentation:testDebugUnitTest :app:lintDebug
./gradlew :app:connectedDebugAndroidTest
./gradlew :domain:koverHtmlReport :data:koverHtmlReport :presentation:koverHtmlReport
```

## Скачать APK

APK лежит в [GitHub Releases](https://github.com/Loronelal/CityListen/releases/latest).

<img src="docs/qr-release.png" alt="QR на релиз CityListen" width="180" />

## Метрики

| Показатель | Значение |
|---|---|
| Unit-тесты | **188**, 0 падений |
| UI-тесты | **18**, 0 падений (9 экранов + smoke + Hilt) |
| Покрытие domain | **96.2 %** строк, **90.9 %** веток |
| Покрытие ViewModel-логики | **93.0 %** строк, **61.5 %** веток |
| CI | GitHub Actions: unit/lint/Kover + emulator UI |
| Release | подписанный APK, R8, minSdk 24, versionName 1.0 |

## Документация

| Документ | Ссылка |
|---|---|
| Идея | [docs/01-idea.docx](docs/01-idea.docx) |
| Техническое задание | [docs/02-tz.docx](docs/02-tz.docx) |
| Стек | [docs/03-stack.docx](docs/03-stack.docx) |
| Архитектура | [docs/04-architecture.docx](docs/04-architecture.docx) |
| Дизайн-система | [docs/05-design-system.docx](docs/05-design-system.docx) |
| Бэкенд | [docs/08-backend.docx](docs/08-backend.docx) |
| Тестирование сервера | [docs/11-server-testing.docx](docs/11-server-testing.docx) |
| Тестирование приложения | [docs/25-app-testing.docx](docs/25-app-testing.docx) |
| Итоговый отчёт | [docs/report.pdf](docs/report.pdf) |
| Презентация | [docs/presentation.pdf](docs/presentation.pdf) |
| Видео-демо | [docs/demo.mp4](docs/demo.mp4) |
| План защиты | [docs/defense.md](docs/defense.md) |
| Практика 23 | [docs/practice-23.md](docs/practice-23.md) |

## CHANGELOG

История версий: [CHANGELOG.md](CHANGELOG.md).

## Статус

- Ветка `main`, тег `v1.0`.
- 3 баг-репорта оформлены в [Issues](https://github.com/Loronelal/CityListen/issues).
- CI: unit + lint + Kover + Compose UI на эмуляторе.
