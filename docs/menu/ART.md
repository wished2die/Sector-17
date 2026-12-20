# Фон SECTOR-17

Фон создан встроенным ImageGen для главного меню. Файл находится в `src/main/resources/assets/scpsurvival/textures/gui/site17_night.png`.

Запрос для генерации

> Wide 16:9 background for the custom Sector 17 Minecraft mod menu. Render an entirely original scene as dressed in-game Minecraft Java shader screenshot with clearly recognizable cubic 1-meter block grid, square spruce trunks and block leaf clusters, pixelated stone and grass textures, concrete blocks and iron-bar fence, block stairs, volumetric shader fog. A ruined concrete research gate and sentry building in wet spruce forest at night, right half has distant amber block lanterns and a small pale square-ish moon above the trees. The left 45 percent is predominantly dark spruce silhouettes and open negative space for UI. Blue-gray dusk, subtle filmic lighting, still clearly Minecraft block-building geometry, no curved or realistic foliage. No text, logo, characters, HUD or interface.

Поверх фона игра отрисовывает движущийся туман, мерцающий свет и ели. Текстуры тумана и света и кадры елей воспроизводятся командой `node tools/menu-atmosphere.mjs`. Кадры елей получены из кубов с неподвижным основанием и подвижной кроной.
