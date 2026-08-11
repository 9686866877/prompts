# PromptCraft API

## Публикация

1. Установите Node.js 20+.
2. В папке `backend` выполните `npm install`.
3. Добавьте секрет: `npx wrangler secret put OPENAI_API_KEY`.
4. Опубликуйте: `npm run deploy`.
5. Скопируйте полученный HTTPS-адрес в `local.properties` Android-проекта.

Локальная проверка: `npm run dev`.

Ключ OpenAI никогда не следует добавлять в Android-приложение или коммитить в репозиторий.
