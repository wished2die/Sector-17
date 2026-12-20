# Sector-17 в IntelliJ IDEA

1. Откройте корневую папку проекта с файлом `build.gradle` через **File → Open**.
2. Выберите Gradle Wrapper и JDK 21 в **Settings → Build Tools → Gradle**.
3. Подготовьте зависимости командой `./pack/assemble.ps1`. Если загрузка ещё не выполнялась, понадобится интернет.
4. Обновите проект кнопкой **Reload All Gradle Projects**. Для сборки запустите задачу `build`.

Ресурсы находятся в репозитории. Для запуска игры подготовьте SCP Ultimate 1.2.6 по [инструкции](pack/ULTIMATE-INSTALL.md). В проекте для разработки поместите адаптированный JAR в `pack/api`.
