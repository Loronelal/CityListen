# CityListen 1.0

**Персональный аудиогид по городу.** Идёшь — слушаешь, что интересного рядом: приложение определяет местоположение, находит ближайшее место, собирает факты из OpenStreetMap и Википедии и озвучивает короткий рассказ.

## Скачать и установить

- **APK:** `app-release.apk` (Android 7.0+, minSdk 24).
- **Подпись:** APK Signature Scheme v2, RSA 4096, CN=CityListen.
- **Размер:** ~2.79 MB, R8 + shrink resources.
- Разреши установку из неизвестных источников и открой файл на устройстве.

Приложение работает с сервером `https://citylisten-api.citylisten.workers.dev/`.

## Что умеет

- Прогулка по GPS: адрес, ближайшее место, рассказ, пауза и стоп озвучки.
- Факты из OpenStreetMap, Wikidata и Wikipedia — без выдуманных дат.
- Русский и английский языки, светлая/тёмная/системная тема.
- История рассказов по дням и карта сохранённых мест.
- Локальный профиль без регистрации.
- Офлайн-fallback: если сервер недоступен, остаётся локальный рассказ.
- Адаптивный интерфейс для телефона и планшета.

## Документы

- [Итоговый отчёт](https://github.com/Loronelal/CityListen/blob/v1.0/docs/report.pdf)
- [Презентация](https://github.com/Loronelal/CityListen/blob/v1.0/docs/presentation.pdf)
- [Видео-демо, 62 с](https://github.com/Loronelal/CityListen/blob/v1.0/docs/demo.mp4)
- [План защиты](https://github.com/Loronelal/CityListen/blob/v1.0/docs/defense.md)
- [README](https://github.com/Loronelal/CityListen/blob/v1.0/README.md)
- [CHANGELOG](https://github.com/Loronelal/CityListen/blob/v1.0/CHANGELOG.md)

## Качество

- 188 unit-тестов и 18 UI-тестов, 0 падений.
- Покрытие domain: 96.2 % строк, 90.9 % веток.
- Покрытие ViewModel: 93.0 % строк, 61.5 % веток.
- CI: unit, lint, Kover и Compose UI на эмуляторе.

## Технологии

Kotlin 2.2.10, Jetpack Compose, Material 3, Hilt, Room, DataStore, Retrofit/OkHttp, osmdroid, TTS; сервер — Cloudflare Workers, TypeScript, Workers AI, KV, D1.

**Полный список изменений:** [CHANGELOG.md](https://github.com/Loronelal/CityListen/blob/v1.0/CHANGELOG.md).
