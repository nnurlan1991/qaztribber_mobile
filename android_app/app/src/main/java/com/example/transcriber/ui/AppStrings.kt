package com.example.transcriber.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf

/** Язык интерфейса приложения. */
enum class AppLanguage(val code: String, val nativeName: String) {
    RU("ru", "Русский"),
    KK("kk", "Қазақша");

    companion object {
        fun fromCode(code: String?): AppLanguage = when (code) {
            "kk" -> KK
            else -> RU
        }
    }
}

val LocalAppLanguage = compositionLocalOf { AppLanguage.RU }

/**
 * Все строки интерфейса на русском и казахском языках.
 * Доступ через @Composable функцию [t] или через AppStrings.get(lang, key).
 */
object AppStrings {

    private val ru = mapOf(
        // === Общие ===
        "back" to "Назад",
        "cancel" to "Отмена",
        "delete" to "Удалить",
        "delete_forever" to "Удалить навсегда",
        "copy" to "Копировать",
        "share" to "Поделиться",
        "select" to "Выбрать",
        "open" to "Открыть",
        "edit" to "Изменить",
        "stop" to "Стоп",
        "retry" to "Повторить",
        "continue" to "Продолжить",
        "download" to "Скачать",
        "loading" to "Загрузка…",
        "more" to "Ещё",

        // === Навигация ===
        "nav_record" to "Запись",
        "nav_history" to "История",
        "nav_settings" to "Настройки",
        "nav_more" to "Ещё",

        // === Home ===
        "home_local" to "Локально на устройстве",
        "home_load" to "Загрузить",
        "home_ready" to "Готово к записи",
        "home_load_model" to "Загрузите модель",
        "home_recording" to "Идёт запись…",
        "home_audio" to "Аудио",
        "home_file" to "Файл",
        "home_dictaphone" to "Записи диктофона",
        "home_record" to "Запись",
        "home_stop" to "Остановить",
        "home_local_badge" to "ЛОКАЛЬНО",
        "home_not_ready" to "НЕ ГОТОВО",

        // === Модели ===
        "model_small" to "Малая модель",
        "model_large" to "Большая модель",
        "model_small_short" to "Малая",
        "model_large_short" to "Большая",
        "model_small_subtitle" to "Повседневная запись",
        "model_large_subtitle" to "Максимальная точность",
        "model_loading_small" to "Загрузка малой модели…",
        "model_loading_large" to "Загрузка большой модели…",
        "model_small_ready" to "Малая модель готова",
        "model_large_ready" to "Большая модель готова",
        "model_not_loaded" to "Модель не загружена",
        "model_deleted" to "Модель удалена",
        "model_load_failed" to "Не удалось загрузить: %s",
        "model_load_error" to "Не удалось загрузить модель: %s",
        "model_not_downloaded" to "Модель не скачана. Скачайте в разделе «Аккаунт».",
        "model_download_first" to "Сначала скачайте модель в разделе «Аккаунт»",
        "model_downloaded_selected" to "Модель %s скачана и выбрана",
        "model_downloading" to "Скачивание модели %s…",
        "model_downloading_pct" to "Скачивание %s: %d%%",
        "model_delete_small" to "Удалить малую модель?",
        "model_delete_large" to "Удалить большую модель?",
        "model_delete_text" to "Файл модели (%s) будет удалён для освобождения места.",
        "model_ready" to "✓ Готова",

        // === Запись ===
        "record_start" to "Начать запись",
        "record_stop" to "Остановить запись",
        "record_new" to "Новая запись",
        "record_mic_permission" to "Разрешите доступ к микрофону для записи",
        "record_from_mic" to "Запись с микрофона",
        "record_duration" to "Длительность: %s · ≈%d мин",
        "record_transcribe" to "Расшифровать",
        "record_processing" to "Транскрибация…",
        "record_no_speech" to "В аудио не найдено речи",

        // === Языки распознавания ===
        "lang_kz" to "KZ",
        "lang_ru" to "RU",
        "lang_mixed" to "KZ+RU",

        // === Файл ===
        "file_audio" to "Аудиофайл",
        "file_deleted" to "Файл удалён с вашего устройства",
        "file_not_accepted" to "Файл не принят: %s",
        "file_too_long" to "Файл слишком длинный (макс. 3 часа)",

        // === История ===
        "history_title" to "История",
        "history_empty" to "Сессий пока нет",
        "history_empty_desc" to "Запишите аудио или расшифруйте файл —\nон появится здесь",
        "history_delete" to "Удалить сессию?",
        "history_delete_text" to "Аудиофайл, текст и запись в журнале будут полностью удалены с устройства.",
        "history_deleted" to "Сессия удалена",

        // === Сессия ===
        "session_title" to "Сессия",
        "session_text" to "Текст",
        "session_no_text" to "Текст отсутствует",
        "session_text_ready" to "Текст готов",
        "session_delete" to "Удалить сессию?",
        "session_delete_text" to "Файлы аудио и текста будут удалены безвозвратно. Запись в журнале останется с пометкой «файл удалён».",
        "session_delete_files" to "Удалить файлы",
        "session_date" to "Дата",
        "session_duration" to "Длительность",
        "session_source" to "Источник",
        "session_model" to "Модель",
        "session_status" to "Статус",
        "session_source_mic" to "Микрофон",
        "session_source_file" to "Файл",
        "session_source_dictaphone" to "Диктофон",
        "session_audio_unavailable" to "Аудиофайл недоступен для воспроизведения",
        "session_share_audio" to "Поделиться аудио",
        "session_share_text" to "Поделиться текстом",
        "session_folder_open" to "Не удалось открыть папку",
        "session_copied" to "Скопировано",
        "session_copied_gemini" to "Текст скопирован. Вставьте в Gemini",
        "session_text_copied" to "Текст скопирован",
        "session_rename" to "Переименовать сессию",
        "session_name_hint" to "Название сессии",
        "session_name_empty_hint" to "Оставьте пустым для нумерации по умолчанию",
        "session_save" to "Сохранить",
        "session_default_prefix" to "Сессия",

        // === Настройки ===
        "settings_title" to "Настройки",
        "settings_appearance" to "Внешний вид",
        "settings_theme_light" to "Светлая тема",
        "settings_theme_light_desc" to "Спокойный светлый интерфейс",
        "settings_theme_dark" to "Тёмная тема",
        "settings_theme_dark_desc" to "Тёмный обсидиановый стиль",
        "settings_theme_system" to "Как в системе",
        "settings_theme_system_desc" to "Следовать настройкам устройства",
        "settings_language" to "Язык интерфейса",
        "settings_language_ru" to "Русский",
        "settings_language_kk" to "Қазақша",
        "settings_models" to "Модель распознавания",
        "settings_account" to "Аккаунт",
        "settings_account_desc" to "Профиль, удаление аккаунта",
        "settings_signout" to "Выйти",
        "settings_signout_desc" to "Завершить сессию",
        "settings_storage" to "Хранилище",
        "settings_clean_audio" to "Очистить аудиодорожки",
        "settings_clean_audio_desc" to "Освободить %s · тексты сохранятся",
        "settings_compress" to "Сжать аудиозаписи",
        "settings_compressing" to "Конвертация…",
        "settings_compress_desc" to "WAV → AAC · экономия до 8×",
        "settings_compressed" to "Сжато файлов: %d",
        "settings_deleted_files" to "Удалено файлов: %d",
        "settings_delete_all_audio" to "Удалить все аудиозаписи?",
        "settings_delete_all_audio_text" to "Аудиофайлы всех сессий будут удалены с устройства. Тексты транскрипций и записи в журнале сохранятся.",
        "settings_about_project" to "О проекте",
        "settings_about" to "О приложении",
        "settings_about_desc" to "Разработчик, версия, лицензии",
        "settings_news" to "Новости проекта",
        "settings_news_desc" to "Обновления и планы развития",
        "settings_profile" to "Личный кабинет",

        // === Аккаунт ===
        "account_title" to "Аккаунт",
        "account_anonymous" to "Анонимный пользователь",
        "account_signout" to "Выйти из аккаунта",
        "account_delete" to "Удалить аккаунт",
        "account_delete_desc" to "Все данные будут удалены безвозвратно",
        "account_delete_title" to "Удалить аккаунт?",
        "account_delete_text" to "Ваш аккаунт будет удалён. Локальные сессии и модели останутся на устройстве. Это действие необратимо.",
        "account_google" to "Вход через Google",
        "account_email" to "Вход через Email",
        "account_no_auth" to "Без авторизации",
        "account_active" to "Активна",

        // === Auth ===
        "auth_subtitle" to "Локальное распознавание речи",
        "auth_email" to "Email",
        "auth_password" to "Пароль",
        "auth_show_password" to "Показать пароль",
        "auth_hide_password" to "Скрыть пароль",
        "auth_login" to "Войти",
        "auth_signup" to "Создать аккаунт",
        "auth_google" to "Войти через Google",
        "auth_pending_title" to "Ожидание подтверждения",
        "auth_pending_desc" to "Ваш запрос отправлен администратору. Ожидайте подтверждения.",
        "auth_pending_signout" to "Выйти",
        "auth_have_account" to "Уже есть аккаунт? Войти",
        "auth_error_fields" to "Введите email и пароль (мин. 6 символов)",
        "auth_google_cancelled" to "Google Sign-In отменён",
        "auth_google_error" to "Google Sign-In недоступен: %s",

        // === Onboarding ===
        "onboarding_welcome" to "Добро пожаловать!",
        "onboarding_desc" to "Для распознавания речи Qaztribber использует языковые модели. Они будут храниться на вашем устройстве и обрабатывать речь локально — без интернета и передачи данных на сервер.",
        "onboarding_download_hint" to "Скачайте хотя бы одну модель, чтобы продолжить",
        "onboarding_small_subtitle" to "Повседневная запись · 305 МБ",
        "onboarding_large_subtitle" to "Максимальная точность · 797 МБ",
        "onboarding_storage_hint" to "Можно скачать одну или обе модели. Хранилище: ~1.1 ГБ",

        // === Dictaphone ===
        "dictaphone_title" to "Записи диктофона",
        "dictaphone_select_folder" to "Выберите папку диктофона",
        "dictaphone_folder_hint" to "Папка сохранится для следующих запусков",
        "dictaphone_empty" to "Записи не найдены",
        "dictaphone_empty_desc" to "Проверьте содержимое выбранной папки",
        "dictaphone_select_hint" to "Нажмите, чтобы выбрать папку с записями",
        "dictaphone_dictaphone" to "Диктофон",

        // === About ===
        "about_title" to "О приложении",
        "about_subtitle" to "Офлайн-распознавание речи",
        "about_version" to "Версия 2.0",
        "about_developer" to "Разработчик",
        "about_developer_name" to "ТОО «Aidi-labs»",
        "about_developer_desc" to "Приложение разработано компанией ТОО «Aidi-labs» для высокоточного офлайн-распознавания речи и транскрибации аудиозаписей на русском, казахском и других языках.",
        "about_recognition" to "Распознавание речи",
        "about_recognition_title" to "Локальная обработка",
        "about_recognition_desc" to "Речь обрабатывается на устройстве без передачи аудио на внешние серверы. Доступны русский, казахский и смешанная речь.",
        "about_principles" to "Принципы приложения",
        "about_privacy" to "Конфиденциальность",
        "about_privacy_desc" to "Аудио и расшифровки остаются на вашем устройстве",
        "about_offline" to "Работа офлайн",
        "about_offline_desc" to "После подготовки моделей интернет для распознавания не нужен",
        "about_reliability" to "Надёжность",
        "about_reliability_desc" to "Записи и фоновые задачи восстанавливаются после перезапуска",

        // === More ===
        "more_storage" to "Хранилище",
        "more_info" to "Информация",
        "more_clean_tracks" to "Очистить аудиодорожки",
        "more_clean_tracks_desc" to "Освободить место · тексты сохранятся",
        "more_optimize" to "Оптимизировать записи",
        "more_optimize_desc" to "WAV → AAC · экономия до 8×",
        "more_about" to "О приложении",
        "more_about_desc" to "Разработчик, версия, лицензии",
        "more_updates" to "Обновления",
        "more_updates_desc" to "Новости и roadmap проекта",

        // === Toasts ===
        "toast_no_notifications" to "Без уведомлений статус-бар не будет виден при сворачивании",
        "toast_back_exit" to "Нажмите «Назад» ещё раз для выхода",
        "toast_read_error" to "Не удалось прочитать: %s",
        "toast_delete_error" to "Не удалось удалить: %s",
        "toast_model_load_error" to "Не удалось загрузить модель: %s",

        // === Статусы ===
        "status_recording" to "Запись",
        "status_buffering" to "Подготовка…",
        "status_transcribing" to "Транскрибация…",
        "status_saving" to "Сохранение…",
        "status_completed" to "Завершено",
        "status_error" to "Ошибка",
        "status_interrupted" to "Остановлено",
        "status_connecting" to "Подключение к серверу…",
        "status_downloading" to "Скачивание…",
        "status_checking" to "Проверка целостности…",
        "status_ready_download" to "Готово к скачиванию",
        "status_cancelled" to "Отменено",
        "status_completed_badge" to "✓ Готово",

        // === Загрузка модели ===
        "dl_fragment" to "Фрагмент %d/%d",
        "dl_fragments" to "%d / %d фрагментов",
        "dl_downloaded_of" to "Скачано %s из %s",
        "dl_eta_sec" to "%dс",
        "dl_speed" to " · %s/с",

        // === Language selector ===
        "lang_select_title" to "Выберите язык",
        "lang_select_subtitle" to "Выберите язык интерфейса приложения",
    )

    private val kk = mapOf(
        // === Жалпы ===
        "back" to "Артқа",
        "cancel" to "Бас тарту",
        "delete" to "Жою",
        "delete_forever" to "Түбірінен жою",
        "copy" to "Көшіру",
        "share" to "Бөлісу",
        "select" to "Таңдау",
        "open" to "Ашу",
        "edit" to "Өзгерту",
        "stop" to "Тоқтату",
        "retry" to "Қайталау",
        "continue" to "Жалғастыру",
        "download" to "Жүктеу",
        "loading" to "Жүктелуде…",
        "more" to "Тағы",

        // === Навигация ===
        "nav_record" to "Жазба",
        "nav_history" to "Тарих",
        "nav_settings" to "Баптаулар",
        "nav_more" to "Тағы",

        // === Home ===
        "home_local" to "Құрылғыда жергілікті",
        "home_load" to "Жүктеу",
        "home_ready" to "Жазуға дайын",
        "home_load_model" to "Модельді жүктеңіз",
        "home_recording" to "Жазу жүріп жатыр…",
        "home_audio" to "Дыбыс",
        "home_file" to "Файл",
        "home_dictaphone" to "Диктофон жазбалары",
        "home_record" to "Жазба",
        "home_stop" to "Тоқтату",
        "home_local_badge" to "ЖЕРГІЛІКТІ",
        "home_not_ready" to "ДАЙЫН ЕМЕС",

        // === Моделдер ===
        "model_small" to "Шағын модель",
        "model_large" to "Үлкен модель",
        "model_small_short" to "Шағын",
        "model_large_short" to "Үлкен",
        "model_small_subtitle" to "Күнделікті жазба",
        "model_large_subtitle" to "Ең жоғары дәлдік",
        "model_loading_small" to "Шағын модель жүктелуде…",
        "model_loading_large" to "Үлкен модель жүктелуде…",
        "model_small_ready" to "Шағын модель дайын",
        "model_large_ready" to "Үлкен модель дайын",
        "model_not_loaded" to "Модель жүктелмеген",
        "model_deleted" to "Модель жойылды",
        "model_load_failed" to "Жүктеу мүмкін болмады: %s",
        "model_load_error" to "Модельді жүктеу мүмкін болмады: %s",
        "model_not_downloaded" to "Модель жүктелмеген. «Тіркелгі» бөлімінен жүктеңіз.",
        "model_download_first" to "Алдымен модельді «Тіркелгі» бөлімінен жүктеңіз",
        "model_downloaded_selected" to "%s моделі жүктеліп, таңдалды",
        "model_downloading" to "%s моделін жүктеу…",
        "model_downloading_pct" to "%s жүктелуде: %d%%",
        "model_delete_small" to "Шағын модельді жою керек пе?",
        "model_delete_large" to "Үлкен модельді жою керек пе?",
        "model_delete_text" to "Модель файлы (%s) орын босату үшін жойылады.",
        "model_ready" to "✓ Дайын",

        // === Жазба ===
        "record_start" to "Жазуды бастау",
        "record_stop" to "Жазуды тоқтату",
        "record_new" to "Жаңа жазба",
        "record_mic_permission" to "Жазу үшін микрофонға рұқсат беріңіз",
        "record_from_mic" to "Микрофоннан жазба",
        "record_duration" to "Ұзақтығы: %s · ≈%d мин",
        "record_transcribe" to "Түсіріп жазу",
        "record_processing" to "Транскрипция жүріп жатыр…",
        "record_no_speech" to "Дыбыста сөз табылмады",

        // === Тану тілдері ===
        "lang_kz" to "KZ",
        "lang_ru" to "RU",
        "lang_mixed" to "KZ+RU",

        // === Файл ===
        "file_audio" to "Дыбыс файлы",
        "file_deleted" to "Файл құрылғыңыздан жойылды",
        "file_not_accepted" to "Файл қабылданбады: %s",
        "file_too_long" to "Файл тым ұзын (макс. 3 сағат)",

        // === Тарих ===
        "history_title" to "Тарих",
        "history_empty" to "Сессиялар әлі жоқ",
        "history_empty_desc" to "Дыбыс жазыңыз немесе файлды түсіріп жазыңыз —\nол осында пайда болады",
        "history_delete" to "Сессияны жою керек пе?",
        "history_delete_text" to "Дыбыс файлы, мәтін және журналдағы жазба құрылғыдан толық жойылады.",
        "history_deleted" to "Сессия жойылды",

        // === Сессия ===
        "session_title" to "Сессия",
        "session_text" to "Мәтін",
        "session_no_text" to "Мәтін жоқ",
        "session_text_ready" to "Мәтін дайын",
        "session_delete" to "Сессияны жою керек пе?",
        "session_delete_text" to "Дыбыс пен мәтін файлдары қайтарылмайтындай жойылады. Журналдағы жазба «файл жойылды» белгісімен қалады.",
        "session_delete_files" to "Файлдарды жою",
        "session_date" to "Күні",
        "session_duration" to "Ұзақтығы",
        "session_source" to "Дереккөзі",
        "session_model" to "Модель",
        "session_status" to "Күйі",
        "session_source_mic" to "Микрофон",
        "session_source_file" to "Файл",
        "session_source_dictaphone" to "Диктофон",
        "session_audio_unavailable" to "Дыбыс файлын ойнатуға қол жеткізбейді",
        "session_share_audio" to "Дыбыспен бөлісу",
        "session_share_text" to "Мәтінмен бөлісу",
        "session_folder_open" to "Қалтаны ашу мүмкін болмады",
        "session_copied" to "Көшірілді",
        "session_copied_gemini" to "Мәтін көшірілді. Gemini-ге қойыңыз",
        "session_text_copied" to "Мәтін көшірілді",
        "session_rename" to "Сессияны қайта атау",
        "session_name_hint" to "Сессия атауы",
        "session_name_empty_hint" to "Әдепкі нөмірлеу үшін бос қалдырыңыз",
        "session_save" to "Сақтау",
        "session_default_prefix" to "Сессия",

        // === Баптаулар ===
        "settings_title" to "Баптаулар",
        "settings_appearance" to "Сыртқы көрініс",
        "settings_theme_light" to "Ашық тақырып",
        "settings_theme_light_desc" to "Бейбіт ашық интерфейс",
        "settings_theme_dark" to "Қараңғы тақырып",
        "settings_theme_dark_desc" to "Қараңғы обсидиан стилі",
        "settings_theme_system" to "Жүйе бойынша",
        "settings_theme_system_desc" to "Құрылғы баптауларына сүйену",
        "settings_language" to "Интерфейс тілі",
        "settings_language_ru" to "Русский",
        "settings_language_kk" to "Қазақша",
        "settings_models" to "Тану моделі",
        "settings_account" to "Тіркелгі",
        "settings_account_desc" to "Профиль, тіркелгіні жою",
        "settings_signout" to "Шығу",
        "settings_signout_desc" to "Сессияны аяқтау",
        "settings_storage" to "Сақтауыш",
        "settings_clean_audio" to "Дыбыс жолшықтарын тазалау",
        "settings_clean_audio_desc" to "%s босату · мәтіндер сақталады",
        "settings_compress" to "Дыбыс жазбаларын сығу",
        "settings_compressing" to "Түрлендіру…",
        "settings_compress_desc" to "WAV → AAC · 8×-қа дейін үнемдеу",
        "settings_compressed" to "Сығылған файлдар: %d",
        "settings_deleted_files" to "Жойылған файлдар: %d",
        "settings_delete_all_audio" to "Барлық дыбыс жазбаларын жою керек пе?",
        "settings_delete_all_audio_text" to "Барлық сессиялардың дыбыс файлдары құрылғыдан жойылады. Транскрипция мәтіндері мен журналдағы жазбалар сақталады.",
        "settings_about_project" to "Жоба туралы",
        "settings_about" to "Қолданба туралы",
        "settings_about_desc" to "Әзірлеуші, нұсқа, лицензиялар",
        "settings_news" to "Жоба жаңалықтары",
        "settings_news_desc" to "Жаңартулар мен даму жоспарлары",
        "settings_profile" to "Жеке кабинет",

        // === Тіркелгі ===
        "account_title" to "Тіркелгі",
        "account_anonymous" to "Анонимдік пайдаланушы",
        "account_signout" to "Тіркелгіден шығу",
        "account_delete" to "Тіркелгіні жою",
        "account_delete_desc" to "Барлық деректер қайтарылмайтындай жойылады",
        "account_delete_title" to "Тіркелгіні жою керек пе?",
        "account_delete_text" to "Сіздің тіркелгіңіз жойылады. Жергілікті сессиялар мен модельдер құрылғыда сақталады. Бұл әрекет қайтарылмайды.",
        "account_google" to "Google арқылы кіру",
        "account_email" to "Email арқылы кіру",
        "account_no_auth" to "Авторизациясыз",
        "account_active" to "Белсенді",

        // === Auth ===
        "auth_subtitle" to "Жергілікті дауысты тану",
        "auth_email" to "Email",
        "auth_password" to "Құпиясөз",
        "auth_show_password" to "Құпиясөзді көрсету",
        "auth_hide_password" to "Құпиясөзді жасыру",
        "auth_login" to "Кіру",
        "auth_signup" to "Тіркелгі құру",
        "auth_google" to "Google арқылы кіру",
        "auth_pending_title" to "Растауды күту",
        "auth_pending_desc" to "Сіздің өтінішіңіз әкімшіге жіберілді. Растауды күтіңіз.",
        "auth_pending_signout" to "Шығу",
        "auth_have_account" to "Тіркелгіңіз бар ма? Кіру",
        "auth_error_fields" to "Email және құпиясөзді енгізіңіз (мин. 6 таңба)",
        "auth_google_cancelled" to "Google арқылы кіру тоқтатылды",
        "auth_google_error" to "Google арқылы кіру қолжетімсіз: %s",

        // === Onboarding ===
        "onboarding_welcome" to "Қош келдіңіз!",
        "onboarding_desc" to "Дауысты тану үшін Qaztribber тіл модельдерін қолданады. Олар сіздің құрылғыңызда сақталады және дыбысты жергілікті өңдейді — интернет пен серверге деректер жіберусіз.",
        "onboarding_download_hint" to "Жалғастыру үшін кем дегенде бір модельді жүктеңіз",
        "onboarding_small_subtitle" to "Күнделікті жазба · 305 МБ",
        "onboarding_large_subtitle" to "Ең жоғары дәлдік · 797 МБ",
        "onboarding_storage_hint" to "Бір немесе екі модельді жүктей аласыз. Сақтауыш: ~1.1 ГБ",

        // === Диктофон ===
        "dictaphone_title" to "Диктофон жазбалары",
        "dictaphone_select_folder" to "Диктофон қалтасын таңдаңыз",
        "dictaphone_folder_hint" to "Қалта келесі қосудар үшін сақталады",
        "dictaphone_empty" to "Жазбалар табылмады",
        "dictaphone_empty_desc" to "Таңдалған қалтаның мазмұнын тексеріңіз",
        "dictaphone_select_hint" to "Жазбалар бар қалтаны таңдау үшін басыңыз",
        "dictaphone_dictaphone" to "Диктофон",

        // === Қолданба туралы ===
        "about_title" to "Қолданба туралы",
        "about_subtitle" to "Желіден тыс дауысты тану",
        "about_version" to "Нұсқа 2.0",
        "about_developer" to "Әзірлеуші",
        "about_developer_name" to "«Aidi-labs» ЖШҚ",
        "about_developer_desc" to "Қолданбаны «Aidi-labs» ЖШҚ компаниясы орыс, қазақ және басқа тілдердегі дыбыс жазбаларын жоғары дәлдікпен желіден тыс тану және транскрипциялау үшін әзірлеген.",
        "about_recognition" to "Дауысты тану",
        "about_recognition_title" to "Жергілікті өңдеу",
        "about_recognition_desc" to "Дауыс құрылғыда сыртқы серверлерге жіберілмей өңделеді. Орыс, қазақ және аралас сөйлеу қолжетімді.",
        "about_principles" to "Қолданба қағидаттары",
        "about_privacy" to "Құпиялылық",
        "about_privacy_desc" to "Дыбыс пен транскрипциялар сіздің құрылғыңызда қалады",
        "about_offline" to "Желіден тыс жұмыс",
        "about_offline_desc" to "Модельдерді дайындағаннан кейін тану үшін интернет қажет емес",
        "about_reliability" to "Сенімділік",
        "about_reliability_desc" to "Жазбалар мен фондық тапсымалар қайта қосудан кейін қалпына келеді",

        // === Тағы ===
        "more_storage" to "Сақтауыш",
        "more_info" to "Ақпарат",
        "more_clean_tracks" to "Дыбыс жолшықтарын тазалау",
        "more_clean_tracks_desc" to "Орын босату · мәтіндер сақталады",
        "more_optimize" to "Жазбаларды оңтайландыру",
        "more_optimize_desc" to "WAV → AAC · 8×-қа дейін үнемдеу",
        "more_about" to "Қолданба туралы",
        "more_about_desc" to "Әзірлеуші, нұсқа, лицензиялар",
        "more_updates" to "Жаңартулар",
        "more_updates_desc" to "Жаңалықтар мен жоба жоспары",

        // === Toast хабарлары ===
        "toast_no_notifications" to "Хабарламаларсыз жиынтықтау кезінде жүйе жолағы көрінбейді",
        "toast_back_exit" to "Шығу үшін «Артқа» батырмасын тағы бір рет басыңыз",
        "toast_read_error" to "Оқу мүмкін болмады: %s",
        "toast_delete_error" to "Жою мүмкін болмады: %s",
        "toast_model_load_error" to "Модельді жүктеу мүмкін болмады: %s",

        // === Күйлер ===
        "status_recording" to "Жазба",
        "status_buffering" to "Дайындау…",
        "status_transcribing" to "Транскрипция жүріп жатыр…",
        "status_saving" to "Сақтау…",
        "status_completed" to "Аяқталды",
        "status_error" to "Қате",
        "status_interrupted" to "Тоқтатылды",
        "status_connecting" to "Серверге қосылу…",
        "status_downloading" to "Жүктелуде…",
        "status_checking" to "Бүтіндікті тексеру…",
        "status_ready_download" to "Жүктеуге дайын",
        "status_cancelled" to "Бас тартылды",
        "status_completed_badge" to "✓ Дайын",

        // === Модель жүктеу ===
        "dl_fragment" to "Фрагмент %d/%d",
        "dl_fragments" to "%d / %d фрагмент",
        "dl_downloaded_of" to "%s / %s жүктелді",
        "dl_eta_sec" to "%dс",
        "dl_speed" to " · %s/с",

        // === Тіл таңдау ===
        "lang_select_title" to "Тілді таңдаңыз",
        "lang_select_subtitle" to "Қолданба интерфейсінің тілін таңдаңыз",
    )

    private fun stringsFor(lang: AppLanguage) = when (lang) {
        AppLanguage.RU -> ru
        AppLanguage.KK -> kk
    }

    fun get(lang: AppLanguage, key: String): String =
        stringsFor(lang)[key] ?: stringsFor(AppLanguage.RU)[key] ?: key

    fun get(lang: AppLanguage, key: String, vararg args: Any): String {
        val raw = get(lang, key)
        return if (args.isEmpty()) raw else String.format(raw, *args)
    }
}

/** Composable-функция: возвращает перевод по ключу для текущего языка. */
@Composable
fun t(key: String): String {
    val lang = LocalAppLanguage.current
    return AppStrings.get(lang, key)
}

/** Composable-функция: возвращает перевод с форматированием. */
@Composable
fun t(key: String, vararg args: Any): String {
    val lang = LocalAppLanguage.current
    return AppStrings.get(lang, key, *args)
}
