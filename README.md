# IceTelegramReward

Плагин выдачи награды за подписку на Telegram-канал с проверкой через Telegram Bot API для Paper и Folia (Minecraft 1.21+).

## Возможности

- Генерация одноразовых кодов привязки и кликабельной ссылки на бота.
- Проверка подписки на канал в реальном времени через `getChatMember`.
- Защита от повторного получения награды по UUID игрока и Telegram ID.
- Выдача отложенной награды при входе, если игрок вышел до завершения проверки.
- Полная поддержка Folia (`folia-supported: true`) и настройка через `config.yml` / `messages.yml`.

## Команды

- `/tgreward` — получить код и ссылку на бота для привязки.
- `/tgreward reload` — перезагрузить конфигурацию и сообщения (`icetelegramreward.admin`).

## Права

- `icetelegramreward.use` — использование `/tgreward`.
- `icetelegramreward.admin` — перезагрузка плагина.
