# byVenture — связка Android-приложения с сервером

Документ описывает, как устроена интеграция клиента с backend: авторизация, хранение сессии,
создание маршрута и места, куда позже подключить экран текущего путешествия.

Серверная часть лежит рядом, в каталоге `../byventure-api`.

---

## 1. Что добавлено

- Retrofit 2 + Gson для всех запросов к серверу.
- Слой данных: `ApiClient`, `SessionManager`, `ApiCalls`, `ApiError`, DTO запросов и ответов.
- Репозитории `AuthRepository` и `TripRepository`.
- Привязка экранов входа, регистрации и создания маршрута к серверу.
- Сессия в `SharedPreferences`: токен, пользователь, автоматическая подстановка
  `Authorization: Bearer <token>` и выход на экран входа при `401`.
- Сохранение всего маршрута одним запросом `POST /api/v1/travels/with-plan`.
- Хуки-заглушки для будущего экрана текущего путешествия (`MainFragment`).

---

## 2. Структура слоя данных

```
data/
  remote/
    ApiClient.java          — Retrofit, базовый URL, interceptor с токеном и обработкой 401
    SessionManager.java     — токен и пользователь в SharedPreferences + событие «сессия истекла»
    ApiCalls.java           — общий разбор ответов Retrofit (успех / ошибка сервера / сеть)
    ApiCallback.java        — onSuccess(data) / onError(ApiError)
    ApiError.java           — статус, код, сообщение, ошибки по полям, признак сетевой ошибки
    ApiResult.java          — обёртка «успех/ошибка» для LiveData
    api/ByVentureApi.java   — описание всех endpoint'ов
    dto/request/...         — тела запросов
    dto/response/...        — ответы сервера
  repository/
    AuthRepository.java     — вход, регистрация, проверка занятости логина/контакта
    TripRepository.java     — категории бюджета, создание поездки, текущая поездка
  mapper/
    TravelPlanMapper.java   — модели UI → тело POST /travels/with-plan
```

Ответы Retrofit приходят в главном потоке, поэтому из `ApiCallback` можно сразу обновлять
`LiveData` и UI.

---

## 3. Конфигурация

- Базовый адрес: `byventure/app/build.gradle.kts`, поле `BuildConfig.API_BASE_URL`.
  Сейчас: `http://10.0.2.2:8080/` — это `localhost` компьютера из Android-эмулятора.
- В манифесте разрешены `INTERNET` и `ACCESS_LOCAL_NETWORK`, а также
  `android:usesCleartextTraffic="true"` для локальной разработки по HTTP.
- **Android 17 (API 37)**: без разрешения `ACCESS_LOCAL_NETWORK` приложение не может
  обращаться к `10.0.2.2`, запросы падают с таймаутом. При старте `MainActivity`
  запрашивает это разрешение. При первом запуске нужно нажать **Allow**.
  Если случайно отказали — выдать разрешение в настройках приложения.

---

## 4. Авторизация

### 4.1. Запуск приложения

1. Стартовый экран навигации — `tripsFragment` (вкладка «Маршруты»).
2. `MainActivity` проверяет `SessionManager.hasToken()`:
   - токена нет → открывается `authFragment` (вход);
   - токен есть → остаётся `tripsFragment`.
3. Токен хранится в `SharedPreferences` (`byventure_session`) вместе с id, username,
   contact и avatarUrl пользователя.

### 4.2. Вход

1. `AuthFragment` отправляет `POST /api/v1/auth/login` (`username`, `password`).
2. Успех: `AuthRepository` сохраняет `token` и `user`, затем `AuthFragment` открывает
   `tripsFragment` с очисткой стека авторизации.
3. Ошибки:
   - неверный логин/пароль (`INVALID_CREDENTIALS`) → ошибка на поле username;
   - ошибки полей сервера → `tilUsername` / `tilPassword`;
   - сеть → Toast «Нет соединения с сервером…».

### 4.3. Регистрация

Три экрана:

1. `RegisterFragment`: контакт (телефон или email) и username.
   По кнопке «Далее» вызывается `POST /api/v1/auth/check-availability`.
   Если логин и контакт свободны — переход на пароль.
2. `PasswordFragment`: пароль. Требования: минимум 8 символов, латинские буквы,
   цифра и специальный символ.
   По кнопке «Далее» — `POST /api/v1/auth/register` (`username`, `contact`, `password`).
3. Успех: сессия сохраняется, открывается `tripsFragment`.

### 4.4. Обработка 401

`ApiClient` добавляет токен ко всем запросам, кроме `/api/v1/auth/**`.
Если защищённый запрос вернул `401`:

1. `SessionManager` очищает `SharedPreferences`;
2. через `LiveData` отправляется событие;
3. `MainActivity` открывает `authFragment`, полностью очищая стек.

На `401` при логине реакции нет — это просто неверный пароль.

---

## 5. Используемые endpoint'ы

| Метод | Путь | Назначение |
|---|---|---|
| POST | `/api/v1/auth/check-availability` | свободны ли username и contact |
| POST | `/api/v1/auth/register` | регистрация |
| POST | `/api/v1/auth/login` | вход, возвращает `token` + `user` |
| GET | `/api/v1/budget-categories` | id категорий бюджета |
| POST | `/api/v1/travels/with-plan` | создание поездки + бюджета + событий + билетов одной транзакцией |
| GET | `/api/v1/travels/current` | текущая поездка (404 `TRAVEL_NOT_FOUND`, если её нет) |
| GET | `/api/v1/travels` | все поездки (задел на историю) |

---

## 6. Создание маршрута

### 6.1. Последовательность экранов

```
«Маршруты» (TripsFragment)
  └─ «Создать маршрут» → NewTripDatesBottomSheet (даты)
       └─ NewTripBudgetFragment (сумма + категории)
            └─ NewTripTicketsAndBooksFragment (брони и билеты)
                 └─ NewTripEventsFragment (события по дням)
                      └─ NewTripSummaryFragment (итог и сохранение)
```

Все экраны используют **один** `NewTripViewModel`, полученный через
`new ViewModelProvider(requireActivity())`, поэтому данные не теряются между шагами.

### 6.2. Что и где собирается

| Шаг | Данные | Хранение в `NewTripViewModel` |
|---|---|---|
| Даты | начало и конец поездки | `startDate`, `endDate` |
| Бюджет | сумма и выбранные категории | `budget`, `selectedCategories` |
| Билеты | брони (`BOOKING`) и транспорт (`TRANSPORT_TICKET`) | `entries` (`List<TripEntry>`) |
| События | название, адрес, дата, время | `events` (`List<TripEvent>`) |

Категории в UI — enum `BudgetCategory` (`HOUSING`, `FOOD`, `TICKETS`, `ENTERTAINMENT`).
Их имена совпадают с кодами, которые отдаёт сервер.

### 6.3. Сохранение

По кнопке «Сохранить маршрут» вызывается `NewTripViewModel.saveCurrentTrip()`:

1. проверяются даты, бюджет и хотя бы одна категория;
2. запрашивается `GET /api/v1/budget-categories`, чтобы получить `code → id`;
3. `TravelPlanMapper` собирает тело запроса;
4. отправляется `POST /api/v1/travels/with-plan`;
5. результат приходит в `saveResult` (`ApiResult<TravelResponse>`).

То есть все данные, введённые за весь флоу, уходят на сервер **одним** запросом в конце.

### 6.4. Тело запроса

```json
{
  "title": "Поездка 20.12.2026 – 25.12.2026",
  "startDate": "2026-12-20",
  "endDate": "2026-12-25",
  "budget": {
    "totalAmount": 1500.00,
    "currency": "BYN",
    "categoryIds": [1, 2]
  },
  "events": [
    {
      "title": "Прогулка",
      "address": "Советская улица, 1",
      "eventDate": "2026-12-21",
      "eventTime": "12:00"
    }
  ],
  "tickets": [
    {
      "type": "TRANSPORT_TICKET",
      "categoryId": 3,
      "title": "Поезд Минск — Гродно",
      "ticketDate": "2026-12-20",
      "fromAddress": "Минск-Пассажирский",
      "fromTime": "08:00",
      "toAddress": "Гродно",
      "toTime": "12:00"
    }
  ]
}
```

Правила маппинга:

- `title` в текущем дизайне не вводится и генерируется из дат:
  `Поездка dd.MM.yyyy – dd.MM.yyyy`. Если появится поле названия — заменить в
  `NewTripViewModel.buildTitle(...)`.
- `currency` всегда `BYN` (`TravelPlanMapper.DEFAULT_CURRENCY`).
- `categoryIds` берутся с сервера по коду категории; для билета — по категории записи.
- `type` билета: `BOOKING` или `TRANSPORT_TICKET` (совпадает с `TripEntry.Type`).
- Для `BOOKING` поля `toAddress` и `toTime` не отправляются.
- Даты — `yyyy-MM-dd`, время — `HH:mm` (адаптеры Gson в `ApiClient`).
- Сервер: `startDate` не в прошлом, длительность не больше 60 дней,
  `totalAmount > 0`, валюта из 3 букв, хотя бы одна категория.

### 6.5. Результат сохранения

- Успех: Toast «Маршрут успешно сохранён», `viewModel.reset()` и возврат на
  `tripsFragment`.
- Ошибка сервера: Toast с сообщением сервера.
- Ошибка сети: Toast «Нет соединения с сервером…».
- Локальные ошибки подготовки данных: Toast «Не удалось сохранить маршрут…».

### 6.6. Важная особенность итогового экрана

`NewTripSummaryFragment` строит список только из **событий** (`NewTripViewModel.rebuildSummary()`),
поэтому кнопка «Сохранить» активна, только если добавлено хотя бы одно событие.
Бюджет и билеты при этом всё равно уходят на сервер — они просто не отображаются в итоге.
Если нужно показывать в итоге все точки, это правится в `rebuildSummary()`.

---

## 7. Как запустить

### 7.1. Сервер

Нужны JDK и Docker.

```bash
cd byventure-api

# .env создаётся один раз на основе примера и заполняется под свою БД
cp .env.example .env

docker compose up -d          # MySQL
set -a; . ./.env; set +a
sh mvnw spring-boot:run       # backend на http://localhost:8080
```

Демо-пользователи из сидера: `demo_anna` и `demo_elena`, пароль `Password1!`.

### 7.2. Приложение

```bash
cd byventure
./gradlew :app:installDebug
```

Или запуск из Android Studio. При первом запуске:

1. разрешить доступ к локальной сети (диалог Android 17);
2. войти или зарегистрироваться;
3. приложение откроет вкладку «Маршруты».

Для реального устройства `10.0.2.2` не работает: замените `API_BASE_URL` на IP компьютера
в локальной сети (например, `http://192.168.1.10:8080/`) и убедитесь, что телефон и компьютер
в одной сети, а сервер доступен по этому адресу.

---

## 8. Текущее путешествие и бюджет

Вкладка «Маршруты» (`TripsFragment`) при открытии запрашивает `GET /api/v1/travels/current`:

- поездка есть → открывается `MainFragment` (экран текущего путешествия);
- `404 TRAVEL_NOT_FOUND` → остаётся экран создания нового маршрута.

### 8.1. Состояние

`TripViewModel` (Activity-scoped) — единый источник данных текущей поездки:
`GET /travels/current`, затем параллельно `GET /budget`, `/expenses`, `/events`, `/tickets`.
В нём же операции редактирования (сразу уходят на сервер):

- бюджет: `PUT /travels/{id}/budget`;
- траты: `POST /travels/{id}/expenses`;
- события: `POST/PUT/DELETE /travels/{id}/events`;
- билеты и брони: `POST/PUT/DELETE /travels/{id}/tickets`.

`TripBudgetViewModel` — только представление бюджета для вкладки «Бюджет»:
режимы «Весь» / «Сегодня» и разбивка по категориям.

### 8.2. Экраны

- **`MainFragment`** — название и даты поездки, бюджет (план / потрачено / остаток),
  ближайшие две точки маршрута (события и билеты) и список билетов.
  Нажатия на карточки открывают `TripDetailFragment` сразу на нужной вкладке
  (`cardBudget` → «Бюджет», `cardRoute` → «Маршрут», билеты → «Билеты»).
  FAB открывает `AddReceiptSheetFragment`.
- **`TripDetailFragment`** — вкладки «Маршрут» (`TripSummaryFragment`, события и билеты
  в одном таймлайне), «Бюджет» (`TripBudgetFragment`), «События» (`TripEventsFragment`),
  «Билеты» (`TripTicketsAndBooksFragment`).
- **`AddReceiptSheetFragment`** — добавление траты: название, сумма, категория из бюджета
  поездки; дата — сегодня. После успеха бюджет и разбивка обновляются с сервера.
- **`ChangeBudgetSheetFragment`** — изменение общей суммы бюджета (категории не меняются;
  если бюджета ещё не было, подставляются все категории из справочника).
- **`TripEventBottomSheet` / `TripEntryBottomSheet`** — общие попапы для создания маршрута
  и текущего путешествия. В текущем путешествии каждое действие сразу уходит на сервер,
  ошибки показываются Toast-ом, кнопки блокируются на время запроса.

### 8.3. Особенности

- При `401` `MainActivity` очищает `TripViewModel` и открывает экран входа, чтобы данные
  прошлого пользователя не остались после входа нового.
- Режим «Сегодня» на вкладке «Бюджет»: план и остаток — по всей поездке, потрачено и
  разбивка — только по тратам с датой «сегодня» (отдельного дневного лимита на сервере нет).
- `GET /travels/current` возвращает поездку и бюджет, но не события/билеты — они
  догружаются отдельными запросами.

---

## 9. Обработка ошибок

`ApiCalls` приводит любой ответ к `ApiError`:

- `isNetworkError()` — нет соединения/таймаут → общий Toast;
- `getFieldErrors()` — ошибки по полям (`username`, `password`, `contact`) →
  показываются под соответствующим полем;
- `getMessage()` — сообщение сервера → Toast;
- `isInvalidCredentials()` — неверный логин или пароль;
- `isUnauthorized()` — `401`.

---

## 10. Ограничения текущей реализации

- Нет refresh-токена: при `401` сессия просто очищается.
- Итоговый экран показывает только события (см. п. 6.6).
- Название поездки генерируется автоматически.
- HTTP и `usesCleartextTraffic` предназначены только для локальной разработки.
- Одна активная поездка — требование сценария; экран текущего путешествия подключён к серверу
  (см. п. 8).
- В UI текущего путешествия нет редактирования названия/дат поездки и удаления поездки —
  методы `TripRepository.updateTravel/deleteTravel` готовы, но экранов под них пока нет.
- Даты событий/билетов/трат не проверяются на попадание в диапазон дат поездки
  (ограничение сервера); дата новой траты всегда «сегодня».
