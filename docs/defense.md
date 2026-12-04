# Защита CityListen — 7 минут

Тайминг рассчитан на 6:45, чтобы остался запас. Презентация: `docs/presentation.pdf`, демо: `docs/demo.mp4`.

| Время | Блок | Что говорить / показать |
|---|---|---|
| 0:00–0:35 | Проблема | «Готовые аудиогиды — только центр и популярные маршруты. В обычном районе человеку нечего послушать: статьи неудобно читать на ходу, а приложения не работают по принципу „здесь и сейчас“.» |
| 0:35–1:10 | Решение и ценность | «CityListen превращает любую прогулку в аудиоэкскурсию: GPS → ближайшее место → факты из OSM и Wikipedia → короткий рассказ → TTS. Не надо заранее выбирать маршрут и читать с экрана.» |
| 1:10–2:15 | Демо | Включить `docs/demo.mp4` (62 с). Если видео не открывается — показать приложение на телефоне: прогулка, рассказ, карта, история, настройки. |
| 2:15–3:15 | Архитектура | Слайд 5. «Шесть модулей: app, presentation, domain, data, di, server. UI → ViewModel → use case → repository. Domain не знает про Retrofit и Room, Hilt связывает интерфейсы с реализациями. Сервер — Cloudflare Worker: JWT, LLM, KV-кеш, D1.» |
| 3:15–5:15 | SOLID на коде | Слайд 6 и примеры ниже. Не читать код целиком: назвать файл, принцип и одну строку. |
| 5:15–5:55 | Тесты и метрики | Слайд 8. «188 unit + 18 UI, 0 падений. Domain 96.2 % строк и 90.9 % веток, ViewModel 93 % строк. CI на GitHub Actions: unit/lint/Kover + Compose UI на эмуляторе, Run 3 — Success.» |
| 5:55–6:30 | Релиз | Слайд 9. «Подписанный APK 2.79 MB: R8, shrink resources, APK Signature Scheme v2, RSA 4096. README, CHANGELOG, отчёт и презентация в репозитории. GitHub Release и QR на скачивание.» |
| 6:30–6:45 | Итог | «CityListen решает проблему контента в обычном районе: приложение само находит тему, не выдумывает факты и остаётся полезным при плохой сети. Готов отвечать на вопросы.» |

## SOLID на реальных файлах

### S — Single Responsibility

- `presentation/walk/WalkViewModel.kt` — состояние экрана и сценарий прогулки.
- `data/remote/mapper/PlaceMapper.kt` — преобразование Overpass DTO в доменную модель.
- `data/repository/LocalStoryComposer.kt` — офлайн-рассказ, когда сервер недоступен.

Фраза: «У каждого класса одна причина для изменения: UI не занимается маппингом, маппер не знает про TTS».

### O — Open/Closed

- `domain/repository/StoryRepository.kt` — контракт: `generate`, `save`, `getCached`, `observeHistory`.
- `data/repository/StoryRepositoryImpl.kt` — сначала сервер, затем `LocalStoryComposer`.

Фраза: «Новый источник рассказа добавляется новой реализацией интерфейса; ViewModel и use case не меняются».

### L — Liskov Substitution

- `domain/usecase/GenerateStoryUseCase.kt` зависит от `StoryRepository`, а не от реализации.
- В тестах `FakeStoryRepository` полностью заменяет реальный репозиторий.

Фраза: «Use case одинаково работает с настоящим и фейковым репозиторием — тесты это проверяют».

### I — Interface Segregation

- `domain/repository/`: `AddressRepository`, `LocationRepository`, `PlaceRepository`, `StoryRepository`, `SettingsRepository`, `TtsRepository`.
- `WalkViewModel` получает только нужные ему шесть операций, а не один «богатый» репозиторий.

Фраза: «Узкие интерфейсы проще мокать: тесту WalkViewModel не нужен весь data-слой».

### D — Dependency Inversion

- `GenerateStoryUseCase` принимает `StoryRepository` и `EnrichPlaceUseCase`.
- `di/RepositoryModule.kt` — `@Binds` связывает интерфейсы с реализациями.

Фраза: «Домен не импортирует data. Направление зависимости — внутрь, к абстракциям».

## Что показать в коде за 2 минуты

1. Открыть `StoryRepository.kt` — 4 метода, KDoc на русском.
2. Открыть `GenerateStoryUseCase.kt` — кеш, обогащение, fallback:
   - `getCached` → если свежий, вернуть;
   - `enrichPlaceUseCase` → `generate` → `save`;
   - при ошибке вернуть кеш или `DomainResult.Failure`.
3. Открыть `RepositoryModule.kt` — `@Binds` для шести интерфейсов.
4. Открыть `WalkViewModel.kt` — конструктор с use case, без прямых зависимостей на Retrofit/Room.

## Вероятные вопросы

**Почему не один репозиторий?** Разные источники и жизненные циклы: геолокация, настройки, рассказы. Узкие интерфейсы уменьшают связность и упрощают тесты.

**Что если LLM недоступен?** `StoryRepositoryImpl` возвращает `LocalStoryComposer`; если есть кеш — `GenerateStoryUseCase` отдаёт его. Приложение не падает и не показывает пустой экран.

**Откуда факты?** OpenStreetMap (Overpass, Nominatim) и Wikipedia/Wikidata. LLM не придумывает новые даты: промпт ограничен переданными фактами, а при отсутствии статьи используется адресный сценарий.

**Как проверяли?** 188 unit + 18 UI, Kover, lint, CI на эмуляторе; тест-план с 20 кейсами, матрицей трассировки и баг-репортами в `docs/25-app-testing.docx`.

**Почему APK 2.79 MB?** R8 + shrink resources; Compose и osmdroid дают основной вклад, но минификация убирает неиспользуемый код и ресурсы.

**Что дальше?** Офлайн-карты, пользовательские маршруты, больше языков, автоматический release по тегу с секретами подписи.
