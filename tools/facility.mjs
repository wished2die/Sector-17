import fs from 'node:fs';
import './cctv.mjs';
const a='src/main/resources/assets/scpsurvival/',d='src/main/resources/data/scpsurvival/',ns='scpsurvival:';
const write=(k,v)=>{fs.mkdirSync(k.slice(0,k.lastIndexOf('/')),{recursive:true});fs.writeFileSync(k+'.json',JSON.stringify(v,null,2)+'\n')};
const lang=JSON.parse(fs.readFileSync(a+'lang/ru_ru.json'));
const fx={step:'Звенят шаги',relay:'Щелчок реле',page:'Шелест бумаги',drip:'Капает вода',cry:'Крик вдалеке',clang:'Лязг металла'};
write(a+'sounds',Object.fromEntries(Object.keys(fx).map(id=>{let subtitle='subtitles.scpsurvival.'+id;lang[subtitle]=fx[id];return [id,{subtitle,sounds:[ns+id]}]})));
for(let [id,label,tex] of [
 ['card2','Пропуск • Уровень 2','cyan_dye'],['card3','Пропуск • Уровень 3','orange_dye'],['cell','Батарея подстанции','battery'],['protocol','Протокол содержания'],['torn','Записка разведчика'],['damp','Промокший отчёт'],['ash','Обгоревший приказ'],['interview','Стенограмма допроса'],['personnel','Дело D-617'],['memo','Стикер техника'],['blueprint','Чертёж шлюза','map'],['leaflet','Памятка МОГ','book'],['bundle','Подшивка инцидентов','writable_book'],['tape','Кассета 02:40','music_disc_11']]){
 lang['item.scpsurvival.'+id]=label;
 write(a+'items/'+id,{model:{type:'minecraft:model',model:ns+'item/'+id}});
 write(a+'models/item/'+id,{parent:'minecraft:item/generated',textures:{layer0:'minecraft:item/'+(tex==='battery'?'copper_ingot':tex||'paper')}});
}
const faces=['north','south','east','west','up','down'];
for(let [id,label] of Object.entries({grid:'Распределительный щит',reader:'Считыватель допуска',seal:'Гермозатвор',lamp:'Линия освещения',beacon:'Аварийный свет',sheets:'Листки протокола',rib:'Арочный профиль',duct:'Вентиляция',spill:'Протечка',locker:'Шкаф документов'})){
 lang['block.scpsurvival.'+id]=label;
 write(a+'items/'+id,{model:{type:'minecraft:model',model:ns+'block/'+id}});
 write(a+'blockstates/'+id,{variants:{'active=false':{model:ns+'block/'+id},'active=true':{model:ns+'block/'+id+'_on'}}});
 for(const on of [false,true]){
  const elements=[],textures={particle:ns+'block/panel',shell:ns+'block/panel',metal:'minecraft:block/iron_block',rubber:'minecraft:block/gray_concrete',lamp:'minecraft:block/'+(on?'sea_lantern':'black_concrete'),red:'minecraft:block/'+(on?'redstone_block':'nether_wart_block'),paper:'minecraft:block/birch_planks',white:'minecraft:block/sandstone_top',dark:'minecraft:block/black_concrete',moss:'minecraft:block/moss_block'};
  function box(from,to,tex,angle,axis='z'){elements.push({from,to,faces:Object.fromEntries(faces.map(k=>[k,{texture:'#'+tex,uv:[0,0,16,16]}])),...(angle?{rotation:{origin:[8,8,8],axis,angle}}:{})})}
  if(id==='rib'){
   box([0,10,0],[16,16,16],'shell');
   for(let z of [1,6,11]){box([2,8,z],[14,11,z+3],'rubber');box([1,9,z],[15,11,z+3],'metal',22.5);box([1,9,z],[15,11,z+3],'metal',-22.5)}
  }else if(id==='sheets'){
   box([1,0,3],[9,.3,14],'white',22.5,'y');box([6,.3,2],[13,.6,12],'paper',-22.5,'y');
   for(let z of [4,6,7,9])box([7,.61,z],[12,.65,z+.25],'rubber',-22.5,'y');
  }else if(id==='spill')box([0,0,0],[16,.5,16],'moss');
  else if(id==='beacon'){box([0,0,0],[16,16,16],'shell');box([-.2,5,-.2],[16.2,11,16.2],'red');box([3,-.2,3],[13,1,13],'red')}
  else if(id==='duct'){
   box([0,13,0],[16,16,16],'shell');
   for(let x=1;x<16;x+=2)box([x,12,1],[x+1,13,15],'dark');
  }
  else if(id==='lamp'){box([0,0,0],[16,16,16],'shell');for(let x of [2,8])box([x,-.2,1],[x+5,.2,15],'lamp')}
  else{
   box([0,0,0],[16,16,16],'shell');
   for(const z of [-.25,16])for(const axis of ['x','z']){
    const panel=(x,y,w,h,t,k=0)=>{let v=z+(z<0?-k:k);box(axis==='x'?[v,y,x]:[x,y,v],axis==='x'?[v+.2,y+h,x+w]:[x+w,y+h,v+.2],t)};
    if(id==='seal'||id==='duct'){for(let y of [2,6,10,14])panel(0,y,16,1,'rubber')}
    else if(id==='locker'){panel(1,1,14,14,'rubber');panel(2,10,12,4,'paper',.25);panel(6,5,4,1,'metal',.25)}
    else{panel(2,2,12,12,'dark');panel(3,10,10,3,on?'lamp':'red',.25);for(let x of [4,7,10])for(let y of [4,6,8])panel(x,y,2,1,'metal',.25)}
   }
  }
  write(a+'models/block/'+id+(on?'_on':''),{parent:'minecraft:block/block',textures,elements});
 }
}
for(const t of ['bio','optic','phase','store','empty']){
 const id='camera_'+t,p=a+'models/block/'+id;
 const m=JSON.parse(fs.readFileSync(p+'.json'));m.textures.led='minecraft:block/black_concrete';m.textures.lens='minecraft:block/gray_concrete';
 for(let b of m.elements)if(b.rotation)b.rotation.angle=45;
 write(p+'_off',m);write(a+'blockstates/'+id,{variants:{'active=false':{model:ns+'block/'+id+'_off'},'active=true':{model:ns+'block/'+id}}});
}
write(a+'lang/ru_ru',lang);write(a+'lang/en_us',{...lang,...JSON.parse(fs.readFileSync(a+'lang/en_us.json'))});
for(let [tag,values] of Object.entries({concrete:['minecraft:light_gray_concrete','minecraft:gray_concrete'],markings:['factory_blocks:hazard','minecraft:yellow_concrete'],containers:['minecraft:barrel','minecraft:chest',ns+'locker']}))write(d+'tags/block/'+tag,{values});
write(d+'recipe/cell',{type:'minecraft:crafting_shapeless',ingredients:['minecraft:redstone','minecraft:copper_ingot','minecraft:iron_nugget'],result:{id:ns+'cell',count:2}});

