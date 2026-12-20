import fs from 'node:fs';
import { crc32, deflateSync } from 'node:zlib';

const config = 'pack/config/fancymenu';
const assets = `${config}/assets/sector17`;
fs.mkdirSync(`${config}/customization`, { recursive: true });
fs.mkdirSync(assets, { recursive: true });

function uint(value) {
  const bytes = Buffer.alloc(4);
  bytes.writeUInt32BE(value);
  return bytes;
}

function chunk(type, data) {
  const payload = Buffer.concat([Buffer.from(type), data]);
  return Buffer.concat([uint(data.length), payload, uint(crc32(payload))]);
}

function png(path, width, height, paint, { frames = 1, plays = 0, interval = 46 } = {}) {
  const header = Buffer.concat([uint(width), uint(height), Buffer.from([8, 6, 0, 0, 0])]);
  const chunks = [Buffer.from('89504e470d0a1a0a', 'hex'), chunk('IHDR', header)];
  if (frames > 1) chunks.push(chunk('acTL', Buffer.concat([uint(frames), uint(plays)])));
  let sequence = 0;
  const stride = 4 * width + 1;

  for (let frame = 0; frame < frames; frame++) {
    const data = Buffer.alloc(stride * height);
    const rectangle = (x, y, w, h, color, alpha = 255) => {
      for (let row = y; row < y + h; row++) {
        for (let column = x; column < x + w; column++) {
          data.writeUInt32BE(color * 256 + alpha, row * stride + column * 4 + 1);
        }
      }
    };
    paint(rectangle, frame);
    if (frames > 1) {
      const timing = Buffer.alloc(6);
      timing.writeUInt16BE(interval, 0);
      timing.writeUInt16BE(1000, 2);
      const control = Buffer.concat([uint(sequence++), uint(width), uint(height), Buffer.alloc(8), timing]);
      chunks.push(chunk('fcTL', control));
    }
    const compressed = deflateSync(data);
    chunks.push(frame === 0 ? chunk('IDAT', compressed) : chunk('fdAT', Buffer.concat([uint(sequence++), compressed])));
  }
  chunks.push(chunk('IEND', Buffer.alloc(0)));
  fs.writeFileSync(path, Buffer.concat(chunks));
}

function plate(name, accent, fill, frames = 1) {
  png(`${assets}/${name}.png`, 28, 16, (r, frame) => {
    const intensity = frames === 1 ? 255 : 96 + Math.round(159 * frame / (frames - 1));
    r(0, 0, 28, 16, accent, intensity);
    r(1, 1, 26, 14, fill);
    r(3, 5, 2, 6, accent, intensity);
  }, { frames, plays: 1, interval: 35 });
}

plate('control', 0x425053, 0x161e20);
plate('control_hover', 0xd1a66d, 0x2a2922, 6);
plate('primary', 0x997345, 0x382a1b);
plate('primary_hover', 0xffc883, 0x503820, 6);
plate('panel', 0x3e4a4b, 0x101719);

png(`${assets}/signal.png`, 44, 2, (r, frame) => {
  const pulse = (1 - Math.cos(2 * Math.PI * frame / 24)) / 2;
  r(0, 0, 44, 2, 0x749e8d, 130 + Math.round(110 * pulse));
}, { frames: 24, interval: 105 });

png('src/main/resources/assets/scpsurvival/textures/item/guide.png', 64, 64, (r) => {
  r(9, 3, 42, 58, 0x151719);
  r(11, 5, 43, 53, 0x53504a);
  r(14, 7, 40, 49, 0xa59a7a);
  for (let y of [10, 15, 52]) r(48, y, 5, 1, 0x726b57);
  r(11, 5, 39, 54, 0x22272b);
  r(11, 6, 7, 51, 0x353c3d);
  r(18, 8, 30, 47, 0x292d2e);
  for (const [x, y] of [[11, 5], [44, 5], [11, 53], [44, 53]]) {
    r(x, y, 6, 6, 0x5c5b52);
    r(x + 2, y + 2, 2, 2, 0xa19a80);
  }
  r(20, 16, 25, 16, 0x151b1c);
  r(23, 18, 7, 2, 0xc3ac78);
  r(26, 18, 2, 11, 0xc3ac78);
  r(23, 28, 7, 2, 0xc3ac78);
  r(33, 18, 9, 2, 0xc3ac78);
  r(38, 20, 2, 4, 0xc3ac78);
  r(36, 24, 2, 6, 0xc3ac78);
  r(19, 38, 29, 10, 0xb19d71);
  for (let x = 21; x < 42; x += 4) r(x, 41, 2, 4, 0x62402d);
  r(47, 30, 9, 8, 0x745a38);
  r(51, 32, 3, 4, 0xc29255);
});

fs.copyFileSync('docs/archive/lab.png', `${assets}/facility.png`);
for (const sound of ['relay', 'page']) {
  fs.copyFileSync(`src/main/resources/assets/scpsurvival/sounds/${sound}.ogg`, `${assets}/${sound}.ogg`);
}

const local = name => `[source:local]/config/fancymenu/assets/sector17/${name}`;
const width = '{"placeholder":"guiwidth"}';
const height = '{"placeholder":"guiheight"}';
const calc = expression => `{"placeholder":"calc","values":{"expression":"${expression}","decimal":"false"}}`;
const block = (name, properties) => `${name} {\n${Object.entries(properties).map(([key, value]) => `  ${key} = ${value}`).join('\n')}\n}\n`;
const scene = (identifier, image) => [
  'type = fancymenu_layout\n',
  block('layout-meta', { identifier, is_enabled: true, widget_identifier_revision: 2, render_custom_elements_behind_vanilla: true }),
  block('menu_background', {
    instance_identifier: `${identifier}_background`, background_type: 'image', show_background: true,
    image_path: local(image), parallax: identifier === 'title_screen', parallax_intensity_x: 0.014,
    parallax_intensity_y: 0.007,
  }),
  block('customization', { action: 'backgroundoptions', keepaspectratio: true }),
].join('\n');

function image(id, name, x, y, w, h, extra = {}) {
  return block('element', {
    element_type: 'image', instance_identifier: id, anchor_point: 'top-left', x, y, width: w, height: h,
    source: local(name), ...extra,
  });
}

function text(id, source, x, y, w, h, extra = {}) {
  return block('element', {
    element_type: 'text_v2', instance_identifier: id, anchor_point: 'top-left', x, y, width: w, height: h,
    source_mode: 'direct', parse_markdown: true, source, auto_line_wrapping: true,
    enable_scrolling: false, user_scrolling: false, interactable: false, ...extra,
  });
}

function button(id, label, y, { primary = false, x = 36, w = 182, anchor = 'mid-left' } = {}) {
  const plateName = primary ? 'primary' : 'control';
  const props = {
    element_type: 'vanilla_button', instance_identifier: id,
    anchor_point: anchor, x, y, width: w, height: 16,
    label, label_shadow: false, navigatable: true, nine_slice_custom_background: true,
    nine_slice_border_x: 6, nine_slice_border_y: 3,
    backgroundnormal: local(`${plateName}.png`), backgroundhovered: local(`${plateName}_hover.png`),
    restartbackgroundanimations: true, hoversound: local('relay.ogg'), hover_sound_volume: 0.34,
    clicksound: local('page.ogg'), click_sound_volume: 0.35,
  };
  return block('vanilla_button', props);
}

const title = [
  scene('title_screen', 'facility.png'),
  image('terminal_plate', 'panel.png', 23, 15, 208, 235, {
    anchor_point: 'mid-left', y: -118, nine_slice_texture: true, nine_slice_texture_border_x: 5,
    nine_slice_texture_border_y: 3, base_opacity: 0.97,
  }),
  text('terminal_title', '**СЕКТОР 17**', 37, -105, 177, 19, {
    anchor_point: 'mid-left', scale: 1.55, fade_in_v2: 'fade_in', fade_in_speed: 1.25,
  }),
  text('terminal_build', 'АРХИВ 0.3.0', 37, -82, 162, 13, { anchor_point: 'mid-left' }),
  image('terminal_signal', 'signal.png', 174, -77, 44, 2, { anchor_point: 'mid-left' }),
  button('mc_titlescreen_singleplayer_button', 'Начать экспедицию', -61, { primary: true }),
  button('archive_tablet', 'Архив данных', -42),
  button('archive_codex', 'Кодекс / Связи', -23),
  button('mc_titlescreen_multiplayer_button', 'Сетевая игра', -4),
  button('mc_titlescreen_options_button', 'Настройки терминала', 15),
  button('forge_titlescreen_mods_button', 'Моды и сборка', 34),
  button('mc_titlescreen_language_button', 'Язык / Language', 53),
  button('mc_titlescreen_accessibility_button', 'Доступность', 72),
  button('mc_titlescreen_quit_button', 'Выйти из системы', 91),
  ...['minecraft_logo_widget', 'minecraft_splash_widget', 'minecraft_branding_widget', 'mc_titlescreen_realms_button'].map(id =>
    block('vanilla_button', { element_type: 'vanilla_button', instance_identifier: id, is_hidden: true })),
].join('\n');

const codex = [
  scene('sector17_codex', 'facility.png'),
  image('codex_plate', 'panel.png', 22, 18, 275, 194, {
    advanced_width: calc(`${width} - 44`), advanced_height: calc(`${height} - 36`),
    nine_slice_texture: true, nine_slice_texture_border_x: 5, nine_slice_texture_border_y: 3,
  }),
  text('codex_head', '**КОДЕКС / СВЯЗИ**', 41, 34, 230, 21, { scale: 1.45 }),
  text('codex_copy', local('codex.md'), 42, 62, 234, 117, {
    source_mode: 'resource', advanced_width: calc(`${width} - 84`), advanced_height: calc(`${height} - 126`),
    enable_scrolling: true, user_scrolling: true, interactable: true,
  }),
  button('codex_close', 'Назад', -43, { x: 41, w: 124, anchor: 'bottom-left' }),
].join('\n');

fs.writeFileSync(`${config}/customization/sector17_title.txt`, title);
fs.writeFileSync(`${config}/customization/sector17_codex.txt`, codex);
fs.writeFileSync(`${config}/customizablemenus.txt`, 'type = customizablemenus\n\nnet.minecraft.client.gui.screens.TitleScreen {\n}\n\nsector17_codex {\n}\n');
fs.writeFileSync(`${config}/custom_gui_screens.txt`, `type = custom_gui_screens\n\n${block('overridden_screens', {})}\n${block('custom_gui', {
  identifier: 'sector17_codex', title: 'Кодекс / Связи', allow_esc: true, pause_game: true,
  transparent_world_background: false, transparent_world_background_overlay: false, popup_mode: false,
})}`);
