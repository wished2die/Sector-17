import {readFileSync} from 'node:fs';
import assert from 'node:assert/strict';

const resource = path => readFileSync(new URL('../src/main/resources/' + path, import.meta.url));
const json = path => JSON.parse(resource(path + '.json'));
const assets = 'assets/scpsurvival/';
const mobs = Object.values(json('lockdown/catalog').mobs);
for (const key of ['employee', 'swarm']) mobs.push({key, model: '-'});
for (const {key, model} of mobs) {
    const custom = model === '-';
    json('lockdown/' + (custom ? 'custom/' + key : 'models/' + model));
    const skin = custom ? 'sector_' + key : key === 'shy_guy' ? 'echo' : 'ld_' + key;
    const png = resource(assets + 'textures/entity/' + skin + '.png');
    assert.equal(png.readUInt32BE(), 0x89504e47, skin);
}

const events = json(assets + 'sounds');
const clips = new Set();
for (const name of ['patient_breath','patient_hurt','patient_end','patient_strike','patient_step',
                    'patient_rise','store_open','store_close','staff_call','store_hum']) {
    const entries = events['ld_' + name].sounds;
    assert.ok(entries.length, name);
    for (const id of entries) {
        assert.ok(id.startsWith('scpsurvival:store/'), id);
        const data = resource(assets + 'sounds/' + id.split(':')[1] + '.ogg');
        assert.equal(data.toString('ascii', 0, 4), 'OggS', id);
        clips.add(id);
    }
}
console.log(mobs.length, 'entity model/texture pairs and', clips.size, 'audio files checked');
