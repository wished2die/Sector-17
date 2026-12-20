# SCP Ultimate в профилях Prism

Профили Integrated и Dev рассчитаны на Minecraft 1.21.11, NeoForge 21.11.48 и Java 21. Для запуска каждого профиля понадобится локально подготовленный SCP Ultimate. Скачайте [официальный SCP Ultimate 1.2.6 для NeoForge 1.21.8](https://www.curseforge.com/minecraft/mc-mods/scp-ultimate/files/9778113). Для адаптации нужны Python 3.10+ и JDK 21. Папка `bin` JDK должна содержать `java.exe` и `javac.exe`.

## Установка из рабочего проекта

Запустите из папки Sector-17, подставив свои пути.

```powershell
$source = 'C:/Mods/scp_ultimate-1.2.6-neoforge-1.21.8.jar'
$jdkBin = 'C:/Program Files/Java/jdk-21/bin'
$env:JAVA_HOME = Split-Path $jdkBin
.\pack\assemble.ps1 -InstallToPrism -UltimateSource $source -JavaBin $jdkBin
.\pack\assemble.ps1 -Development -InstallToPrism -UltimateSource $source -JavaBin $jdkBin
```

Для нестандартной папки экземпляров передайте `-PrismInstances`. Установка создаёт новый экземпляр и останавливается, если такое имя занято. Архивы для ручного импорта находятся в `build/distributions`. В архивы входит исходный код адаптера. Ultimate подготавливается только в установленном экземпляре.

Для сборки Sector-17 используются ресурсы из `src/main/resources`. Исторический ZIP больше не требуется.

## Ручной импорт ZIP

1. Импортируйте ZIP через «Добавить сборку → Импорт» в Prism. Откройте папку Minecraft у нового экземпляра в проводнике.
2. Из рабочего проекта с исходниками Sector-17 запустите `.\gradlew.bat createMinecraftArtifacts` под JDK 21. Получится `build/moddev/artifacts/neoforge-21.11.48.jar`. Gradle также создаст кеш библиотек ASM. На чистой машине для этой команды нужен доступ к сети. Ресурсы Sector-17 уже лежат в исходниках. При ручном импорте используется готовый JAR из комплекта.
3. Из папки Minecraft импортированного экземпляра запустите команду, подставив пути к скачанному Ultimate, артефакту NeoForge и JDK.

```powershell
.\sector17-install\install-ultimate.ps1 `
  -UltimateSource 'C:/Mods/scp_ultimate-1.2.6-neoforge-1.21.8.jar' `
  -NeoForgeTarget 'C:/Projects/Sector-17/build/moddev/artifacts/neoforge-21.11.48.jar' `
  -JavaBin 'C:/Program Files/Java/jdk-21/bin'
```

При нестандартном кеше Gradle можно указать `-AsmCache` с путём до подпапки `caches/modules-2/files-2.1/org.ow2.asm`. Скрипт проверяет исходный релиз и помещает готовый JAR в `mods`. Перед запуском убедитесь, что в экземпляре осталась одна версия SCP Ultimate. Её имя после адаптации — `scp-ultimate-1.2.6-neoforge-1.21.11-local.jar`.
