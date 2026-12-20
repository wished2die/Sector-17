import fs from 'node:fs';
import {deflateSync,crc32} from 'node:zlib';
import {fieldItemArt} from './field-item-art.mjs';
const root='src/main/resources/assets/scpsurvival/', ns='scpsurvival:';
function save(path,data){
  fs.mkdirSync(root+path.slice(0,path.lastIndexOf('/')),{recursive:true});
  fs.writeFileSync(root+path,data);
}
const json=(path,data)=>save(path+'.json',JSON.stringify(data,null,2)+'\n');
function u32(n){let b=Buffer.alloc(4);b.writeUInt32BE(n);return b}
function chunk(t,d){
  const payload=Buffer.concat([Buffer.from(t),d]);
  return Buffer.concat([u32(d.length),payload,u32(crc32(payload))]);
}
const ink=0x0b121a,steel=0x425968,silver=0x8da7b7,snow=0xe6f4f2,aqua=0x60efcf,red=0xef6158,amber=0xfcc164,violet=0xc48bff,leaf=0x99ec76;
function art(name,draw,w=16,h=w){
  const stride=w*4+1, buf=Buffer.alloc(stride*h);
  function r(x,y,a,b,color){
    for(let i=y;i<y+b;i++)for(let j=x;j<x+a;j++)
      if(i>=0 && j>=0 && j<w && i<h) buf.writeUInt32BE(color*256+255,i*stride+1+j*4);
  }
  function frame(x,y,a,b,c){r(x,y,a,b,ink);r(x+1,y+1,a-2,b-2,c)}
  draw(r,frame);
  save('textures/'+name+'.png',Buffer.concat([Buffer.from('89504e470d0a1a0a','hex'),
    chunk('IHDR',Buffer.concat([u32(w),u32(h),Buffer.from([8,6,0,0,0])])),
    chunk('IDAT',deflateSync(buf)),chunk('IEND',Buffer.alloc(0))]));
}
if (process.argv.includes('--item-textures')) {
  fieldItemArt(art);
  process.exit(0);
}
const ru={
 'key.category.scpsurvival.field':'SCP RPG — Сектор 17',
 'key.scpsurvival.menu':'Полевой планшет','key.scpsurvival.read':'Изучать / извлечь запись',
 'key.scpsurvival.dash':'Рывок','key.scpsurvival.roll':'Перекат','key.scpsurvival.blink':'Моргнуть','key.scpsurvival.pulse':'Импульс'
};
const names={guide:'Полевой справочник',bandage:'Бинт',serum:'Сыворотка',medkit:'Аптечка',adrenaline:'Адреналин',lit_energy:'Lit Energy',lab_map:'План лаборатории',soul:'Извлечённая душа',circuit:'Микросхема',sample:'Биопроба',fibre:'Волокно'};
const manual=fs.readFileSync('src/main/java/dev/sector17/Manual.java','utf8');
for(const [,num,label] of manual.matchAll(/"(\d+)\|([^|]+)\|/g)) {
  if(num!=='173')names['scp_'+num]='SCP-'+num+' · '+label;
}
const portable=['063','117','170','268','287','288'].map(x=>'scp_'+x);
const topics=['bio','optic','phase','store'], labs=['Биозащита','Оптика','Фазовая физика','Логистика'],colors=[red,aqua,violet,amber];
for(const [i,t] of topics.entries()){
  names['station_'+t]='Станция · '+labs[i];
  names['camera_'+t]='Сломанная камера · '+labs[i];
  names['drive_'+t]='Карта памяти · '+labs[i];
}
names.camera_empty='Камера без карты';
const mobs={orderly:['Санитар',0x5ca699,0x293f4a,red],sentinel:['Затвор 173',0x697381,0x30374c,0xff4630],
  shade:['Сумеречник',0x1d1b3d,0x100d22,violet],employee:['Дежурный 3008-2',0xeabf4b,0x263e5a,aqua],
  echo:['Скромник',0x567b92,0x2d3f59,0x93f1ff],swarm:['Батарейный рой',0x495d59,0x222334,leaf]};
const numbers={orderly:'049',sentinel:'173',shade:'280',employee:'3008-2',echo:'069',swarm:'243'};
for(const [key,[name,c,d,glow]] of Object.entries(mobs)){
  ru['entity.scpsurvival.'+key]=name;
  names[key+'_spawn_egg']='Яйцо призыва · SCP-'+numbers[key]+' · '+name.replace(/ [\d-]+$/,'');
  art('entity/'+key,(r,f)=>{
    r(0,0,32,16,d);r(0,16,16,16,d);r(16,16,40,16,c);
    r(0,29,16,3,ink);r(0,23,16,1,c);
    for(let i=0;i<5;i++){r(2+i*3,26,1,3,steel);r(19+4*i,20,1,8,d);}
    r(16,29,40,3,d);r(40,24,16,1,glow);r(40,25,16,2,d);
    r(20,20,8,7,c);r(20,27,8,1,d);r(23,20,1,7,d);r(25,22,2,2,snow);
    r(20,29,8,1,ink);r(23,29,2,1,silver);r(4,24,3,2,steel);
    r(8,8,8,8,c);r(0,10,32,3,ink);r(9,11,6,1,glow);
    r(9,10,2,1,snow);r(10,14,4,2,d);r(11,14,2,1,silver);
    if(key==='sentinel'){
      r(0,9,32,6,ink);f(9,9,6,6,glow);r(11,11,2,2,snow);
      r(20,20,8,6,d);for(let i=0;i<3;i++)r(21+i*2,22,1,3,glow);
    }
    if(key==='orderly'){r(0,8,32,2,snow);r(11,7,2,3,red);r(10,8,4,1,red);r(8,13,8,2,snow)}
    if(key==='employee'){r(0,8,32,2,d);r(9,9,6,1,c);r(20,25,8,4,d);r(25,22,2,2,ink);r(10,11,4,1,snow);}
    if(key==='shade'||key==='echo'||key==='swarm'){
      for(let i=0;i<4;i++){r(8,9+i*2,8,1,d);r(20,21+i*2,8,1,d)}
      r(10,10,1,4,glow);r(13,10,1,4,glow);r(23,22,2,4,glow);
    }
  },64,32);
}
const digits=['75557','26227','71747','71717','55711','74717','74757','71111','75757','75717'];
function code(r,text,y,c) {
  [...text].forEach((ch,j)=>[...digits[+ch]].forEach((row,i)=>{
    for(let k=0;k<3;k++)if((+row)&(4>>k))r(Math.floor((16-4*text.length+1)/2)+j*4+k,y+i,1,1,c);
  }));
}
art('block/panel',(r,f)=>{
  f(0,0,16,16,steel);r(1,1,14,1,silver);r(1,13,14,2,0x253340);
  for(let y of [2,12])for(let x of [2,12])r(x,y,2,2,ink);
  for(let y=5;y<12;y+=2)r(3,y,10,1,ink);
});
function shape(from,to,tex,side=tex) {
  const faces={};
  for(let dir of ['north','south','east','west','up','down'])
    faces[dir]={uv:[0,0,16,16],texture:'#'+(['up','down'].includes(dir)?side:tex)};
  return {from,to,faces};
}
for(const [key,label] of Object.entries(names)){
  const id=key.slice(4), station=key.startsWith('station'),cam=key.startsWith('camera');
  const block=(key.startsWith('scp_')&&!portable.includes(key))||station||cam;
  const topic=topics.indexOf(key.split('_')[1]);
  const c=colors[topic]??(key.endsWith('_egg')?mobs[key.slice(0,-10)][1]:[aqua,amber,red,violet,leaf][Number(id)%5]??silver);
  ru[(block?'block':'item')+'.scpsurvival.'+key]=label;
  const loc=(block?'block/':'item/')+key;
  json('items/'+key,{model:{type:'minecraft:model',model:ns+loc}});
  if(block){
    json('blockstates/'+key,{variants:{'':{model:ns+loc}}});
    const box=(from,to,tex='front')=>shape(from,to,tex,'side');
    let elements=[box([0,0,0],[16,16,16])];
    if(station)elements=[box([0,0,0],[16,3,16],'side'),box([5,3,5],[11,7,11],'side'),box([0,6,0],[16,16,16])];
    if(cam)elements=[box([6,12,6],[10,16,10],'side'),box([2,5,2],[14,13,14])];
    if(id==='183'||id==='301')elements=[shape([0,0,0],[16,2,16],'front')];
    if(id==='094')elements=[shape([2,2,2],[14,14,14],'front'),shape([1,4,4],[15,12,12],'front'),shape([4,1,4],[12,15,12],'front'),shape([4,4,1],[12,12,15],'front')];
    json('models/'+loc,{parent:'minecraft:block/block',textures:{particle:ns+loc,front:ns+loc,side:ns+'block/panel'},elements});
    art(loc,(r,f)=>{
      f(0,0,16,16,steel);r(1,1,14,1,silver);r(2,2,12,12,ink);
      if(station){
        r(2,3,12,10,0x152a32);r(3,4,9,1,c);r(3,6,4,1,c);
        r(3,8,7,1,c);r(3,10,2,1,snow);r(12,14,2,1,c);
      }else if(cam){
        f(3,2,10,12,silver);f(4,3,8,10,ink);r(5,5,6,6,steel);r(6,6,4,4,ink);r(6,6,2,2,c);r(12,2,2,2,topic<0?steel:red);
      }else if(id==='094'){r(0,0,16,16,0x05040a);r(1,1,1,9,0x291e3c)}
      else if(id==='183'||id==='301'){
        for(let i=0;i<16;i++){r(i,15-i,1,1,c);r(i,(i+4)%16,1,1,silver)}
      }else{
        r(1,1,14,2,c);code(r,id,5,id.length===4?0x93ffaf:snow);
        for(let i=0;i<4;i++)r(2+3*i,12,2,1,c);
        if(['261','294','216','155'].includes(id)){r(1,11,14,4,steel);r(2,12,8,2,ink);r(11,12,3,1,c);r(11,13,3,1,red)}
      }
    });
    continue;
  }
  json('models/'+loc,{parent:key==='scp_287'?'minecraft:item/handheld':'minecraft:item/generated',textures:{layer0:ns+loc}});
  art(loc,(r,f)=>{
    if(key.endsWith('_egg')){
      f(4,1,8,14,c);f(2,5,12,9,c);r(4,4,8,9,c);r(4,8,8,3,ink);r(7,8,2,3,snow);r(5,3,3,2,snow);
    }else if(key.startsWith('drive')){
      f(3,1,10,14,steel);r(4,2,8,5,c);r(4,10,8,4,ink);for(let i=4;i<12;i+=2)r(i,11,1,3,amber);
    }else if(['guide','lab_map'].includes(key)){
      f(2,1,12,14,key==='guide'?steel:0xc2ac82);r(3,2,1,11,ink);r(5,12,8,2,snow);
      r(5,3,7,1,aqua);for(let i=0;i<3;i++)r(6+i*2,5,1,5, key==='guide'?aqua:ink);
    }else if(['medkit','bandage'].includes(key)){
      f(5,2,6,5,silver);f(1,5,14,9,key==='medkit'?red:snow);let tone=key==='medkit'?snow:red;
      r(7,6,2,7,tone);r(5,8,6,3,tone);
    }else if(['serum','sample','adrenaline','lit_energy','soul'].includes(key)){
      const accent={serum:aqua,sample:leaf,adrenaline:red,lit_energy:amber,soul:violet}[key];
      f(5,1,6,5,silver);f(4,4,8,10,steel);r(5,7,6,5,accent);r(5,5,1,5,snow);r(6,2,4,1,accent);
      if(key==='adrenaline')r(7,13,2,3,silver);
      if(key==='soul')r(7,7,2,3,snow);
    }else if(key==='circuit'){
      f(1,2,14,12,0x297266);f(5,5,6,6,steel);for(let i=0;i<4;i++){r(2+3*i,2,1,2,amber);r(2+3*i,12,1,2,amber)}
    }else if(key==='scp_268'){f(2,5,11,7,0x937253);r(1,10,14,2,ink);r(4,6,6,1,amber)}
    else if(key==='scp_288'||key==='fibre'){
      for(let i=0;i<36;i++){let x=Math.round(7+5*Math.sin(i/5.73)),y=Math.round(7+5*Math.cos(i/5.73));r(x,y,2,2,key==='fibre'?silver:amber)}
      f(6,1,5,5,aqua);
    }else{
      let tint=key==='scp_063'?aqua:key==='scp_170'?amber:key==='scp_117'?red:silver;
      for(let i=1;i<=12;i++)r(i,13-i,3,3,ink);
      for(let i=2;i<=12;i++)r(i,14-i,2,1,tint);
      if(key==='scp_287'){for(let i=1;i<8;i++)r(i,i+6,2,2,amber);r(2,12,2,2,steel)}
      if(key==='scp_063')r(9,1,4,2,snow);
    }
  });
}
fieldItemArt(art);
json('lang/ru_ru',ru);json('lang/en_us',ru);
console.log(Object.keys(names).length,'assets');

