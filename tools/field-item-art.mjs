const ink = 0x182122, graphite = 0x354144, metal = 0x687a78;
const ivory = 0xe7d9ac, paper = 0xbcaa7d, shadow = 0x8b7654;
const amber = 0xe5a951, red = 0xc85944, aqua = 0x76b7b2, white = 0xe9efe2;

export function fieldItemArt(art) {
  const item = (name, draw) => art('item/' + name, draw);
  const sprites = {
    bandage(r, f) {
      f(2, 5, 11, 8, ivory); f(8, 4, 6, 8, paper);
      r(9, 6, 4, 4, ivory); r(10, 7, 2, 2, shadow);
      r(3, 10, 5, 1, white); r(3, 11, 4, 1, paper);
    },
    serum(r, f) {
      f(6, 1, 4, 4, metal); f(4, 4, 8, 11, aqua);
      r(5, 5, 6, 2, metal); r(5, 8, 6, 3, ivory); r(6, 8, 2, 3, graphite);
      r(5, 6, 1, 1, white); r(10, 11, 1, 3, 0x3e7668);
    },
    medkit(r, f) {
      f(5, 2, 6, 4, metal); f(1, 5, 14, 9, red);
      r(2, 6, 12, 1, 0xe48363); r(2, 12, 12, 1, 0x80362c);
      r(7, 7, 2, 5, white); r(5, 9, 6, 1, white);
      r(3, 8, 1, 3, graphite); r(12, 8, 1, 3, graphite);
    },
    adrenaline(r) {
      for (let i = 0; i < 10; i++) r(2 + i, 10 - i, 4, 4, ink);
      for (let i = 0; i < 7; i++) r(4 + i, 10 - i, 3, 2, i < 4 ? amber : red);
      r(3, 12, 2, 2, metal); r(12, 2, 2, 2, white); r(14, 0, 1, 2, metal);
    },
    lit_energy(r, f) {
      f(4, 2, 8, 13, graphite); f(6, 1, 4, 2, metal); r(5, 5, 6, 7, amber);
      r(8, 5, 2, 3, white); r(6, 7, 3, 2, white); r(6, 9, 2, 2, white);
      r(5, 12, 6, 1, shadow);
    },
    lab_map(r, f) {
      f(1, 3, 14, 10, paper); r(2, 4, 3, 8, ivory); r(6, 4, 4, 8, ivory); r(11, 4, 3, 8, ivory);
      r(3, 6, 8, 1, graphite); r(8, 6, 1, 4, graphite); r(8, 9, 4, 1, graphite);
      r(11, 8, 2, 3, red); r(3, 8, 3, 1, shadow);
    },
    soul(r) {
      r(7, 2, 3, 12, 0x555092); r(5, 4, 6, 8, 0x555092);
      r(4, 6, 8, 4, 0x555092); r(6, 5, 4, 6, 0xbca7d6); r(7, 6, 2, 4, white);
      r(6, 12, 2, 3, 0x8977b5); r(11, 3, 1, 1, 0xbca7d6); r(3, 10, 1, 1, 0xbca7d6);
    },
    circuit(r, f) {
      f(1, 3, 14, 10, 0x46654c); f(5, 5, 6, 6, graphite);
      r(6, 6, 4, 1, metal); r(7, 7, 1, 1, white);
      for (const x of [3, 6, 9, 12]) { r(x, 2, 1, 3, amber); r(x, 11, 1, 3, amber); }
      r(2, 8, 3, 1, 0x8d995d); r(11, 8, 3, 1, 0x8d995d);
    },
    sample(r, f) {
      f(5, 2, 6, 3, amber); f(3, 5, 10, 9, 0x416854);
      r(4, 6, 8, 2, metal); r(5, 8, 6, 4, 0x9ab770);
      r(5, 7, 1, 3, white); r(8, 8, 3, 2, 0x587647); r(9, 10, 2, 1, 0x587647);
    },
    fibre(r) {
      for (let i = 0; i < 10; i++) {
        r(i + 2, 10 - Math.round(3 * Math.sin(i / 2)), 3, 3, graphite);
        r(i + 2, 11 - Math.round(3 * Math.sin(i / 2)), 3, 1, ivory);
      }
      r(7, 4, 2, 9, red); r(7, 4, 2, 1, amber);
    },
    scp_117(r, f) {
      for (let i = 0; i < 8; i++) r(2 + i, 11 - i, 3, 3, ink);
      for (let i = 0; i < 7; i++) r(3 + i, 12 - i, 2, 1, paper);
      f(8, 2, 6, 5, graphite); r(10, 3, 4, 2, metal); r(13, 5, 2, 3, metal);
    },
    scp_170(r, f) {
      f(5, 2, 6, 4, graphite); f(4, 5, 8, 9, shadow);
      r(5, 6, 6, 5, white); r(5, 9, 6, 2, paper); r(7, 6, 2, 4, red);
      r(6, 3, 4, 1, metal);
    },
    scp_288(r, f) {
      f(2, 3, 8, 8, amber); r(4, 5, 4, 4, ink); r(5, 6, 2, 2, ivory);
      r(2, 3, 2, 1, ink); r(8, 3, 2, 1, ink); r(2, 10, 2, 1, ink); r(8, 10, 2, 1, ink);
      f(7, 7, 8, 8, metal); r(9, 9, 4, 4, ink); r(10, 10, 2, 2, aqua);
      r(7, 7, 2, 1, ink); r(13, 7, 2, 1, ink); r(7, 14, 2, 1, ink); r(13, 14, 2, 1, ink);
    },
    cell(r, f) {
      f(2, 5, 12, 8, graphite); r(4, 3, 3, 3, metal); r(10, 3, 2, 3, metal);
      r(3, 6, 10, 2, amber); r(3, 8, 10, 3, shadow); r(5, 8, 1, 2, white); r(9, 9, 2, 1, white);
    },
    tape(r, f) {
      f(1, 4, 14, 9, graphite); r(2, 5, 12, 5, paper); r(4, 7, 8, 2, ink);
      r(4, 7, 2, 2, metal); r(10, 7, 2, 2, metal); r(5, 11, 6, 1, metal);
      r(2, 5, 3, 1, red);
    },
  };
  for (const [name, draw] of Object.entries(sprites)) item(name, draw);

  const drives = {
    bio: [red, r => { r(7, 4, 1, 3, ink); r(6, 5, 3, 1, ink); }],
    optic: [aqua, r => { r(6, 5, 4, 1, ink); r(7, 4, 2, 1, ink); r(7, 6, 2, 1, ink); }],
    phase: [0xbca7d6, r => { r(6, 6, 1, 1, ink); r(7, 5, 1, 1, ink); r(8, 4, 1, 1, ink); r(9, 5, 1, 1, ink); }],
    store: [amber, r => { r(6, 4, 4, 1, ink); r(6, 6, 4, 1, ink); }],
  };
  for (const [topic, [label, mark]] of Object.entries(drives)) {
    item('drive_' + topic, (r, f) => {
      f(3, 2, 10, 12, graphite); r(3, 2, 1, 1, metal); r(4, 3, 8, 5, label);
      mark(r); r(4, 9, 8, 4, ink);
      for (const x of [5, 7, 9, 11]) r(x, 10, 1, 3, amber);
    });
  }

  const sheet = (name, color, label, mark) => item(name, (r, f) => {
    f(3, 1, 10, 14, color); r(11, 1, 2, 1, shadow); r(12, 2, 1, 1, shadow);
    r(4, 3, 7, 2, label); r(4, 7, 6, 1, graphite); r(4, 9, 7, 1, graphite);
    r(4, 11, 4, 1, graphite); r(4, 13, 8, 1, paper);
    mark(r);
  });
  sheet('protocol', ivory, red, r => { r(8, 10, 4, 3, red); r(9, 11, 2, 1, ivory); });
  sheet('torn', ivory, shadow, r => { r(3, 14, 3, 1, ink); r(8, 12, 4, 2, ink); r(8, 12, 2, 1, shadow); });
  sheet('damp', paper, aqua, r => { r(3, 10, 2, 5, metal); r(5, 12, 3, 3, metal); r(6, 13, 2, 1, aqua); });
  sheet('ash', paper, graphite, r => { r(9, 1, 4, 3, graphite); r(11, 3, 2, 5, graphite); r(3, 11, 3, 4, graphite); r(5, 13, 3, 2, shadow); });
  sheet('interview', ivory, metal, r => { r(5, 6, 2, 2, aqua); r(9, 8, 2, 2, red); r(5, 10, 2, 2, aqua); });
  item('personnel', (r, f) => {
    f(1, 4, 14, 10, paper); f(2, 2, 6, 4, shadow); r(2, 5, 12, 1, ivory);
    r(3, 7, 5, 5, shadow); r(5, 7, 1, 2, ivory); r(4, 10, 3, 1, ivory); r(9, 8, 4, 1, graphite); r(9, 10, 3, 1, red);
  });
  item('memo', (r, f) => {
    f(3, 3, 10, 10, amber); r(7, 2, 3, 2, metal);
    r(5, 6, 6, 1, graphite); r(5, 8, 5, 1, graphite); r(5, 10, 3, 1, shadow);
    r(11, 11, 2, 1, ivory);
  });
  item('blueprint', (r, f) => {
    f(1, 3, 14, 10, 0x436075); r(3, 5, 10, 1, aqua); r(3, 6, 1, 5, aqua);
    r(12, 6, 1, 5, aqua); r(6, 10, 4, 1, aqua); r(6, 7, 4, 2, ivory);
    r(2, 4, 1, 8, metal);
  });
  item('leaflet', (r, f) => {
    f(2, 3, 12, 10, ivory); r(7, 4, 1, 8, shadow); r(8, 4, 5, 2, graphite);
    r(3, 5, 3, 1, red); r(3, 7, 3, 1, graphite); r(3, 9, 3, 1, graphite);
    r(9, 8, 3, 1, red); r(9, 10, 3, 1, graphite);
  });
  item('bundle', (r, f) => {
    f(2, 3, 12, 10, shadow); f(3, 2, 10, 12, paper); r(4, 3, 8, 10, ivory);
    r(6, 2, 3, 12, red); r(4, 7, 8, 2, red); r(6, 7, 3, 2, amber);
    r(9, 4, 2, 1, graphite); r(9, 10, 2, 1, graphite);
  });
}
