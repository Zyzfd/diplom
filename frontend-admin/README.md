# Admin Console (Vue 3 + Vite)

Новая панель администрирования парка ПК. Использует backend из папки `server`.

## Быстрый старт
```bash
cd frontend-admin
npm install
npm run dev -- --host
```
По умолчанию API берётся с `http://localhost:8080`. Можно задать `VITE_API_URL`.

## Страницы
- `/login`, `/register` — аутентификация.
- `/computers` — дерево групп ПК, массовые действия (update, poweroff, запрос ПО, произвольная команда для выбранных).
- `/computers/:id` — карточка ПК: IP, MAC, ОС, статус, команды (update/poweroff/getApplications), произвольная команда с выводом, список ПО.
- `/users` — просмотр пользователей и создание нового.

## Используемые эндпоинты backend
- `GET /statistic/groups` — группы ПК с устройствами.
- `GET /statistic/{id}` — детали ПК.
- `GET /pc/{pcId}/programs` — список ПО.
- `GET /command/?command=CMD&pcId=ID` — команды `update | poweroff | getApplications`.
- `POST /command/batch` — массовые команды (то же).
- `GET /command/custom?command=CMD&pcId=ID&userId=UID` — произвольная команда.
- `POST /command/batch/custom` — массовые произвольные.
- `POST /user/login`, `/user/create`, `PUT /user/update`, `GET /user/`.

## Стек
Vue 3, Pinia, Vue Router, Vite, axios. Дизайн — кастомный тёмный UI без сторонних UI-библиотек.
