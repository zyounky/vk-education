# Как устроен VK Education

Приложение состоит из модуля `app`. Исходники находятся в [com.example.vkeducation](../app/src/main/java/com/example/vkeducation). [MainActivity](../app/src/main/java/com/example/vkeducation/MainActivity.kt) создаёт Compose `NavHost` с каталогом и карточкой.

| Пакет | Ответственность |
| --- | --- |
| [presentation](../app/src/main/java/com/example/vkeducation/presentation) | Экраны Compose, ViewModel, состояния и действия пользователя. [AppListRoute](../app/src/main/java/com/example/vkeducation/presentation/AppListRoute.kt) собирает состояние каталога и его одноразовые события. |
| [domain](../app/src/main/java/com/example/vkeducation/domain) | Модели [AppInfo](../app/src/main/java/com/example/vkeducation/domain/model/AppInfo.kt) и [AppDetails](../app/src/main/java/com/example/vkeducation/domain/model/AppDetails.kt), контракты репозиториев и сценарии получения и изменения данных. |
| [data](../app/src/main/java/com/example/vkeducation/data) | [Retrofit API](../app/src/main/java/com/example/vkeducation/data/AppsApi.kt), DTO, мапперы, Room и реализации репозиториев. [RemoteAppsRepository](../app/src/main/java/com/example/vkeducation/data/RemoteAppsRepository.kt) загружает список, [AppDetailsRepository](../app/src/main/java/com/example/vkeducation/data/AppDetailsRepository.kt) обновляет карточку и наблюдает за её записью в БД. |
| [di](../app/src/main/java/com/example/vkeducation/di) | Модули Hilt связывают интерфейсы с реализациями, создают API и базу данных. |

## От нажатия до карточки

1. В [MainActivity](../app/src/main/java/com/example/vkeducation/MainActivity.kt) нажатие на приложение открывает `details/{appId}`. Для перехода ID кодируется через `Uri.encode`. Навигация передаёт аргумент в `SavedStateHandle` соответствующей ViewModel.
2. В `init` класса [AppDetailsViewModel](../app/src/main/java/com/example/vkeducation/presentation/details/AppDetailsViewModel.kt) сначала вызывается `observeAppDetails()`, затем `loadDetails()`. Это две отдельные корутины в `viewModelScope`. Для показа сохранённых данных не нужно ждать сеть.
3. **Подписка.** [ObserveAppDetailsUseCase](../app/src/main/java/com/example/vkeducation/domain/usecase/ObserveAppDetailsUseCase.kt) вызывает `DetailsRepository.observeAppDetails(id)`. [Реализация](../app/src/main/java/com/example/vkeducation/data/AppDetailsRepository.kt) берёт `Flow` из `AppDetailsDao.observeById`, отбрасывает `null` через `filterNotNull()` и преобразует сущность в `AppDetails`.
4. **Обновление.** [LoadAppDetailsUseCase](../app/src/main/java/com/example/vkeducation/domain/usecase/LoadAppDetailsUseCase.kt) вызывает `loadAppDetails(id)`. Репозиторий получает DTO по `GET catalog/{id}`, [маппер](../app/src/main/java/com/example/vkeducation/data/local/AppDetailsEntityMapper.kt) переносит `screenshotUrlList` в `screenshots`. [AppDetailsDao.saveRemoteDetails](../app/src/main/java/com/example/vkeducation/data/local/AppDetailsDao.kt) сохраняет локальный флаг избранного и выполняет `upsert` в транзакции. Возвращаемое значение сетевого сценария ViewModel не присваивает состоянию.
5. **Отображение.** Room сообщает об изменениях подписке. В `collect` ViewModel создаёт [AppDetailsState.Content](../app/src/main/java/com/example/vkeducation/presentation/details/AppDetailsState.kt) или обновляет его через `copy(app = app)`, сохраняя прогресс установки. В [AppDetailsScreen](../app/src/main/java/com/example/vkeducation/presentation/details/AppDetailsScreen.kt) выражение `val state by viewModel.state.collectAsStateWithLifecycle()` превращает публичный `StateFlow` в состояние Compose. Изменение значения запускает рекомпозицию читающих его компонентов. Список снимков берётся из `state.app.screenshots`.
6. **Избранное и ошибки.** [ToggleWishlistUseCase](../app/src/main/java/com/example/vkeducation/domain/usecase/ToggleWishlistUseCase.kt) меняет запись через репозиторий и DAO. Значок обновляется по этой же подписке. При ошибке загрузки уже показанная карточка сохраняется, без данных появляется `Error`. Ошибка подписки отменяет установку. Кнопка повтора запускает подписку и загрузку заново.

## Как Hilt создаёт ViewModel

[VkEducationApplication](../app/src/main/java/com/example/vkeducation/VkEducationApplication.kt) помечен `@HiltAndroidApp`, а Activity — `@AndroidEntryPoint`. Внутри маршрута карточки вызов `AppDetailsScreen(viewModel = hiltViewModel(), …)` получает ViewModel текущей записи стека навигации. У каталога другая область жизни — Activity.

Фрагмент [конструктора](../app/src/main/java/com/example/vkeducation/presentation/details/AppDetailsViewModel.kt) показывает зависимости карточки.

```kotlin
@HiltViewModel
class AppDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val loadAppDetailsUseCase: LoadAppDetailsUseCase,
    private val observeAppDetailsUseCase: ObserveAppDetailsUseCase,
    private val toggleWishlistUseCase: ToggleWishlistUseCase
) : ViewModel()
```

Например, для `ObserveAppDetailsUseCase` Hilt находит конструктор с `@Inject`, которому нужен [DetailsRepository](../app/src/main/java/com/example/vkeducation/domain/repository/DetailsRepository.kt). Привязка `@Binds` в [RepositoryModule](../app/src/main/java/com/example/vkeducation/di/RepositoryModule.kt) выбирает `AppDetailsRepository`. Его конструктор получает API из [NetworkModule](../app/src/main/java/com/example/vkeducation/di/NetworkModule.kt), DAO из [DatabaseModule](../app/src/main/java/com/example/vkeducation/di/DatabaseModule.kt) и маппер через `@Inject`. Подстановка тестового репозитория в use case не требует Android-контекста.

## Состояние просмотра

В `AppDetailsContent` индекс выбранного снимка хранится в `rememberSaveable`. Он сохраняется при повороте и сбрасывается, когда меняются приложение или список URL. [ScreenshotViewer](../app/src/main/java/com/example/vkeducation/presentation/details/ScreenshotViewer.kt) получает список, индекс и обработчики выбора и закрытия. Диалог оставляет карточку в композиции. Загрузкой отдельного изображения занимается Coil, поэтому ошибка снимка не переводит всю карточку в состояние `Error`.
