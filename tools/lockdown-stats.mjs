// Read the original entity hierarchy so subclasses inherit their base class attributes.
import fs from 'node:fs';
import path from 'node:path';
const root='build/lockdown-inspection/alexiy/secure/contain/protect/';
const catalog=JSON.parse(fs.readFileSync('src/main/resources/lockdown/catalog.json','utf8'));
const types=new Map([...fs.readFileSync(root+'registration/Entities.java','utf8')
  .matchAll(/Entities.registerEntity2\("([^"]+)", (\w+)\.class/g)].map(([,id,type])=>[id,type]));
const files=new Map(fs.readdirSync(root+'entity',{recursive:true}).map(f=>[path.basename(f,'.java'),f]));
const fields={'111267_a':'health','111263_d':'speed','111264_e':'damage','111265_b':'range',
  '111266_c':'resistance','188791_g':'armor','193334_e':'flight'};
function collect(type){
  if(!files.has(type))return {health:type==='EntityRabbit'?3:type==='EntityCow'?10:20,range:16,
    damage:2,speed:type==='EntityRabbit'?.3:.25,melee:1};
  const source=fs.readFileSync(root+'entity/'+files.get(type),'utf8');
  const base=source.match(/^extends (\w+)/m)?.[1];
  const stats=collect(base);
  const init=source.match(/void func_110147_ax\(\) \{([\s\S]*?)\n    \}/)?.[1]??'';
  for(const [,field,value] of init.matchAll(/SharedMonsterAttributes.field_(\w+)\).func_111128_a\((?:\(double\))?([\d.]+)f?\)/g)){
    if(!fields[field])throw Error(field);
    stats[fields[field]]=Number(value);
  }
  for(const [,speed,memory] of source.matchAll(/new AIMeleeAttack\((?:\(EntityCreature\))?this, ([\d.]+), (true|false)/g)){
    stats.melee=Number(speed);stats.pursue=memory==='true';
  }
  return stats;
}
const stats={};
for(const [id,mob] of Object.entries(catalog.mobs)){
  const type=types.get(mob.key);
  if(!files.has(type))throw Error(mob.key);
  stats[id]=collect(type);
}
fs.writeFileSync('src/main/resources/lockdown/stats.json',JSON.stringify(stats,null,2)+'\n');
console.log(Object.keys(stats).length+' Lockdown entity profiles');
