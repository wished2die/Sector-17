// Run from the repository root after extracting assets/scp and decompiling the supplied 2.4.3 archive.
import fs from 'node:fs';
import path from 'node:path';
import {readStructure,encode,double} from './lockdown-nbt.mjs';
import {convertMobs} from './lockdown-entities.mjs';
const a='build/lockdown-assets/', src='build/lockdown-inspection/alexiy/secure/contain/protect/';
const root='src/main/resources/', A='assets/scpsurvival/', D='data/scpsurvival/', ns='scpsurvival:', prefix=ns+'ld_';
const read=f=>fs.readFileSync(f,'utf8').replace(/^\uFEFF/,'');
const parse=f=>JSON.parse(read(a+f+'.json'));
const list=d=>fs.readdirSync(a+d).filter(k=>k.endsWith('.json')).map(k=>k.slice(0,-5));
function save(f,b){fs.mkdirSync(path.dirname(root+f),{recursive:true});fs.writeFileSync(root+f,b)}
function json(f,b){save(f+'.json',JSON.stringify(b)+'\n')}
function copy(f,to){save(A+to,fs.readFileSync(a+f))}
const langKeys=['ru_ru','en_us'];
const old=langKeys.map(k=>Object.fromEntries(read(a+'lang/'+k+'.lang').split(/\r?\n/).filter(l=>l.includes('=')).map(l=>[l.slice(0,l.indexOf('=')),l.slice(l.indexOf('=')+1).trim()])));
const lang=langKeys.map(k=>JSON.parse(read(root+A+'lang/'+k+'.json')));
lang[0]['hint.scpsurvival.ld_dossier']='ПКМ в воздухе · открыть досье';
lang[1]['hint.scpsurvival.ld_dossier']='Use in the air to read the file';
lang[0]['hint.scpsurvival.ld_chamber']='Соедините с бланком в принтере документов';
lang[1]['hint.scpsurvival.ld_chamber']='Combine with a blank document in the document crafter';
const ruNames={
  '002_door':'Дверь SCP-002',blast_door:'Гермодверь',corroded:'Ржавый блок',corrosion106:'Коррозия SCP-106',cow_plant:'Корова-растение',
  door087:'Дверь SCP-087',door860:'Дверь SCP-860',fence087:'Перила SCP-087',floor_a_stairs:'Ступени пола А',floor_b_stairs:'Ступени пола Б',
  heavy_button:'Тяжёлая кнопка',light_block:'Источник света',living_room_arm_chair:'Кресло из гостиной',living_room_lamp:'Светильник из гостиной',
  office_door:'Офисная дверь',re_wall_a_stairs:'Усиленные ступени А',re_wall_b_stairs:'Усиленные ступени Б',re_wall_c_stairs:'Усиленные ступени В',
  scp020:'Невидимая плесень SCP-020',stairs087:'Ступени SCP-087',sublevel_stairs:'Ступени подземного уровня',valve_door:'Дверь со штурвалом',
  wall_a_stairs:'Ступени из стеновой панели',white_wall_stairs:'Белые ступени',blobworm:'Яйцо червя-капли',document_euclid:'Досье · Евклид',
  document_keter:'Досье · Кетер',document_safe:'Досье · Безопасный',document_thaumiel:'Досье · Таумиэль',glowdrake:'Яйцо светящегося дракона',
  goowyvern:'Яйцо вязкой виверны',gunkwyvern:'Яйцо грязевой виверны',oozedrake:'Яйцо слизевого дракона',organ:'Орган',slimybelly:'Яйцо слизня',
  spider_fluid:'Паучий секрет',tranq_arrow:'Стрела с транквилизатором',cowbell_entity:'SCP-513-1',scp2521:'SCP-2521',h_cl_fluid:'Соляная кислота'
};
const pipes={pipe:'Труба',pipe_corner:'Угол трубы',pipe_junc3:'Тройной узел',pipe_junc4x:'Крестовина',pipe_junc4:'Четверной узел',pipe_junc5:'Пятерной узел',pipe_junc6:'Шестисторонний узел',pipe_tjunc:'Тройник'};
function translate(kind,key,orig,ru,en){
  const name=kind+'.scpsurvival.ld_'+key;
  const pipe=key.match(/^(pipe.*?)_(\d+)$/);
  ru??=ruNames[key]??(pipe&&pipes[pipe[1]]?pipes[pipe[1]]+' · '+pipe[2]:undefined);
  lang.forEach((l,i)=>l[name]=[ru,en][i]||old[i][orig]||old[1][orig]||key.replaceAll('_',' '));
}
const colors='white orange magenta light_blue yellow lime pink gray light_gray cyan purple blue brown green red black'.split(' ');
const woods='oak spruce birch jungle acacia dark_oak'.split(' ');
function vanilla(key,n=0){
  if(['concrete','concrete_powder','stained_glass','stained_glass_pane','carpet','wool','stained_hardened_clay','banner'].includes(key))
    return colors[n]+'_'+(key==='stained_hardened_clay'?'terracotta':key);
  return ({dye:'ink_sac red_dye green_dye cocoa_beans lapis_lazuli purple_dye cyan_dye light_gray_dye gray_dye pink_dye lime_dye yellow_dye light_blue_dye magenta_dye orange_dye bone_meal'.split(' ')[n],
    coal:n===1?'charcoal':'coal',log:woods[n]+'_log',planks:woods[n]+'_planks',fish:n===3?'pufferfish':'cod',grass:'grass_block',tallgrass:n===2?'fern':'short_grass',
    red_flower:n===2?'allium':'poppy',snow:'snow_block',snow_layer:'snow',melon:'melon_slice',nether_brick:'nether_bricks',speckled_melon:'glistering_melon_slice',
    waterlily:'lily_pad',web:'cobweb',noteblock:'note_block',stone:n===6?'polished_andesite':'stone',stonebrick:'stone_bricks',sandstone:n===2?'cut_sandstone':'sandstone',
    stone_slab:['smooth_stone_slab','sandstone_slab','oak_slab','cobblestone_slab','brick_slab','stone_brick_slab','nether_brick_slab','quartz_slab'][n],
    deadbush:'dead_bush',double_plant:'sunflower',grass_path:'dirt_path',bed:'white_bed',standing_sign:'oak_sign',wall_sign:'oak_wall_sign',skull:'skeleton_skull',
    fence:'oak_fence',fence_gate:'oak_fence_gate',trapdoor:'oak_trapdoor',wooden_slab:'oak_slab',double_wooden_slab:'oak_planks',double_stone_slab:'smooth_stone',
    wooden_button:'oak_button',wooden_pressure_plate:'oak_pressure_plate',powered_repeater:'repeater',unpowered_repeater:'repeater',daylight_detector_inverted:'daylight_detector',
    lit_redstone_lamp:'redstone_lamp',yellow_flower:'dandelion',mob_spawner:'spawner',stone_stairs:'cobblestone_stairs',leaves:'oak_leaves',leaves2:'acacia_leaves',log2:'acacia_log'})[key]??key;
}
const catalog={blocks:[],items:[],tokens:{},sounds:[],mobs:{},rooms:[]};
const itemFiles=list('models/item'), blockFiles=list('blockstates'), modelFiles=list('models/block');
const colorset=k=>k.replace(/_(?:\d+)$/,'');
const blockIds=new Set([...blockFiles.filter(k=>!/^fluid$|^stairs2$/.test(k)),'red_liquid','swamp_water','h_cl_fluid']);
const items=new Set(itemFiles.filter(k=>!blockIds.has(k)&&!/preview|^spawn_egg$|^door002$/.test(k)));
const aliases={foundationmetal_panel:'foundationmetal_panel_a',foundationgreen_panel_bottom:'foundationgreen_panel_a',foundationgreen_panel_middle:'foundationgreen_panel_b',foundationgreen_panel_top:'foundationgreen_panel_c',door002:'002_door'};
const known=new Set([...blockIds,...items]);
const missing=new Set();
function id(k){
  k=aliases[k]??k;
  if(!known.has(k))missing.add(k);
  return prefix+k;
}
const modelRef=(k,m)=>json(A+'items/ld_'+k,{model:{type:'minecraft:model',model:ns+m}});
const cube=tex=>({parent:'minecraft:block/cube_all',textures:{all:tex}});
function texture(t){
  if(t==='blocks/concrete_powder_silver')return 'minecraft:block/light_gray_concrete_powder';
  t=({'scp:blocks/008_glass':'scp:blocks/blast_glass','scp:blocks/008_water':'scp:liquids/red_fluid_still','scp:blocks/4':'scp:blocks/steel','scp:blocks/008_hand':'scp:blocks/steel','scp:blocks/008_hand2':'scp:blocks/steel'})[t]??t;
  if(!t.startsWith('scp:'))return t.replace(/^blocks\//,'block/').replace(/^items\//,'item/');
  const from='textures/'+t.slice(4), target=t.slice(4).replace(/^blocks\//,'block/lockdown/').replace(/^items\//,'item/lockdown/').replace(/^liquids\//,'block/lockdown/');
  if(!fs.existsSync(a+from+'.png')){missing.add(t);return 'minecraft:block/iron_block'}
  copy(from+'.png','textures/'+target+'.png');
  if(fs.existsSync(a+from+'.png.mcmeta'))copy(from+'.png.mcmeta','textures/'+target+'.png.mcmeta');
  return ns+target;
}
function textures(m){
  for(const [k,v] of Object.entries(m.textures??{}))m.textures[k]=texture(v);
  return m;
}
const doors=['002_door','door087','door860','sliding_door','sliding_door2','blast_door','valve_door','office_door','anti106door'];
const tall={vending_machine:'vm',coffeemachine:'coffeemachine',monster_pot:'monster_pot',living_room_lamp:'living_room_lamp',living_room_arm_chair:'002_arm_chair'};
const refs={scp902:'902_closed',gel_block:'gel',heavy_button:'heavy_unpowered_button',opaque_trapdoor:'opaque_trapdoor_bottom',desk:'desk_left',cow_plant:'cow_plant7',fence087:'fence087_post',personal_computer:'computer',document_machine:'data_bank',hole_in_the_wall:'item_generator',pipenightmare:'pipe',scp087_spawner:'wall087'};
const stairs={floor_a_stairs:'foundationfloora',floor_b_stairs:'foundationfloorb',white_wall_stairs:'foundationwhitewall',sublevel_stairs:'sublevelwall',stairs087:'wall087',wall_a_stairs:'foundationwalla',re_wall_a_stairs:'reinforcedwalla',re_wall_b_stairs:'reinforcedwallb',re_wall_c_stairs:'reinforcedwallc'};
const flat=(tex,z=2)=>({parent:'minecraft:block/block',textures:{particle:tex,all:tex},elements:[{from:[0,0,16-z],to:[16,16,16],faces:Object.fromEntries(['north','east','south','west','up','down'].map(d=>[d,{texture:'#all'}]))}]});
function blockModel(k,top){
  const liquid={red_liquid:'red_fluid',swamp_water:'811_swamp_water',h_cl_fluid:'hydrochloric_acid'}[k];
  if(liquid)return cube(texture('scp:liquids/'+liquid+'_still'));
  if(k==='control_panel')return textures({parent:'minecraft:block/cube_bottom_top',textures:{top:'scp:blocks/panel914',side:'scp:blocks/control_panel_side',bottom:'scp:blocks/metal914'}});
  let bs={};try{bs=parse('blockstates/'+k)}catch{}
  const def=bs.defaults??{}, v=Object.values(bs.variants??{}).find(o=>o?.model);
  let name=refs[k]??(modelFiles.includes(k)?k:(def.model??v?.model??colorset(k)).replace(/^scp:/,''));
  if(doors.includes(k)){
    const suffix=({sliding_door:'',sliding_door2:'22',anti106door:'3'})[k];
    return flat(texture('scp:blocks/'+(suffix==null?k:'sliding_door')+(top?'_top':'_bottom')+(suffix??'')),3);
  }
  if(stairs[k]){
    const parent=blockModel(stairs[k],false), tex=parent.textures.all??parent.textures.side??'minecraft:block/smooth_stone';
    return {parent:'minecraft:block/stairs',textures:{bottom:tex,top:tex,side:tex}};
  }
  if(tall[k])name=tall[k]+(top?'_top':'_bottom');
  if(k==='desk'&&top)name='desk_right';
  if(k==='living_room_arm_chair'&&!top)name='002_arm_chair';
  if(k==='scp020')name='moss_floor';
  let m=k==='020_container'?parse('models/block/020container/container'):modelFiles.includes(name)?parse('models/block/'+name):{parent:'block/'+name};
  m.textures={...m.textures,...def.textures,...v?.textures};
  if(k==='living_room_glass')m.textures.particle=m.textures.tr;
  if(m.elements?.length){
    m.parent='minecraft:block/block';
    for(const el of m.elements)for(const f of Object.values(el.faces)){
      if(!f.texture.startsWith('#'))f.texture=texture(f.texture);
      else if(!m.textures[f.texture.slice(1)])f.texture='#particle';
    }
  }else if(!['block/cube','block/cube_all','block/cube_column','block/cube_bottom_top','block/cross','block/carpet','block/crop','block/trapdoor_bottom','block/fence_post'].includes(m.parent)){
    const tex=Object.values(m.textures)[0]??(fs.existsSync(a+'textures/blocks/'+k+'.png')?'scp:blocks/'+k:'scp:blocks/foundationwalla');
    m=cube(tex);missing.add('fallback/'+k);
  }else m.parent='minecraft:'+m.parent;
  return textures(m);
}
for(const k of blockIds){
  const tallBlock=!!tall[k]||doors.includes(k)||k==='desk';
  const ref='block/ld_'+k;
  json(A+'models/'+ref,blockModel(k,false));
  if(tallBlock)json(A+'models/'+ref+'_top',blockModel(k,true));
  const variants={};
  for(let i=0;i<4;i++)for(const top of (tallBlock?[false,true]:[false])){
    const state='facing='+['north','east','south','west'][i]+(tallBlock?',upper='+top:'');
    variants[state]={model:ns+ref+(top?'_top':''),y:(i+(stairs[k]?1:0))%4*90};
  }
  json(A+'blockstates/ld_'+k,{variants});
  modelRef(k,ref);
  translate('block',k,'scptile.'+k+'.name');
  catalog.blocks.push(k);
  if(k.includes('preview'))continue;
  json(D+'loot_table/blocks/ld_'+k,{type:'minecraft:block',pools:[{rolls:1,entries:[{type:'minecraft:item',name:id(k)}],conditions:[{condition:'minecraft:survives_explosion'}]}]});
}
for(const k of items){
  const m=parse('models/item/'+k);
  if(k==='organ')m.textures={layer0:'scp:items/heart'};
  if(k==='spider_fluid')m.textures={layer0:'scp:liquids/spider_still'};
  if(k==='flashlight'){
    m.textures.missing=m.textures['0'];
    m.parent='minecraft:block/block';
  }else if(!m.textures?.layer0){
    const from='textures/items/'+k+'.png';
    if(fs.existsSync(a+from))m.textures={layer0:'scp:items/'+k};
    else {m.textures={layer0:'minecraft:item/paper'};missing.add('icon/'+k)}
  }
  if(k!=='flashlight')m.parent=m.parent==='item/handheld'?'minecraft:item/handheld':'minecraft:item/generated';
  if(k.startsWith('token')){
    const num=m.textures.layer0.split('/').pop().replace(/^token/,'').replace('_old_ai','079').replace('_fr','-fr');
    catalog.tokens[k]=num;
  }else catalog.items.push(k);
  json(A+'models/item/ld_'+k,textures(m));
  modelRef(k,'item/ld_'+k);
  translate('item',k,'scpitem.'+k+'.name');
}
function ingredient(v){
  if(v.ore)return {logWood:'#minecraft:logs',treeLeaves:'#minecraft:leaves',dyeBlack:'minecraft:black_dye'}[v.ore];
  return v.item.startsWith('minecraft:')?'minecraft:'+vanilla(v.item.slice(10),v.data):id(v.item.replace('scp:',''));
}
const crafting=list('recipes');
for(const k of crafting){
  const r=parse('recipes/'+k);
  const c={type:r.type,category:'misc',result:{id:ingredient(r.result),count:r.result.count??1}};
  if(r.pattern){c.pattern=r.pattern;c.key=Object.fromEntries(Object.entries(r.key).map(([k,v])=>[k,ingredient(v)]))}
  else c.ingredients=r.ingredients.map(ingredient);
  json(D+'recipe/lockdown/'+k,c);
}
// These recipes were registered in code in 1.12.2, separately from assets/scp/recipes.
function recipe(key,data){
  if(crafting.includes(key))throw Error('Duplicate recipe '+key);
  json(D+'recipe/lockdown/'+key,data);crafting.push(key);
}
for(const [input,output,xp] of [
  ['raw_thunder_meat','thunder_meat',1],['telekill_ore','unusual_ingot',10],['reinforced_iron','steel',20],
  ['foundationwhitewall','foundationoldwhitewall',10],['minecraft:milk_bucket','cheese',0],['tree_trunk','processed_log',0]
])recipe('smelt_'+output,{type:'minecraft:smelting',category:['cheese','thunder_meat'].includes(output)?'food':'misc',
  ingredient:input.includes(':')?input:id(input),result:{id:id(output)},experience:xp,cookingtime:200});
for(const [i,color] of colors.entries()){
  const cube='one_way_glass_cube_'+i,pane='one_way_glass_'+i;
  recipe(cube,{type:'minecraft:crafting_shapeless',group:'ld_glass',ingredients:['minecraft:'+color+'_terracotta','minecraft:glass'],result:{id:id(cube)}});
  recipe(pane,{type:'minecraft:crafting_shaped',group:'ld_panes',pattern:['xxx','xxx'],key:{x:id(cube)},result:{id:id(pane),count:6}});
}
for(const material of ['leather','iron']){
  recipe('class_d_'+material,{type:'minecraft:crafting_shaped',pattern:[' h ','bcb',' l '],key:{
    h:'minecraft:'+material+'_helmet',c:'minecraft:'+material+'_chestplate',l:'minecraft:'+material+'_leggings',b:'minecraft:bone'
  },result:{id:prefix+'dpersonnel_spawn_egg',count:3}});
}
const sounds=JSON.parse(read(root+A+'sounds.json'));
for(const [k,v] of Object.entries(parse('sounds'))){
  const key='ld_'+k.toLowerCase();
  const files=[];
  for(const t of v.sounds){
    const sound=(typeof t==='string'?t:t.name).replace(/^scp:/,'');
    if(!fs.existsSync(a+'sounds/'+sound+'.ogg'))continue;
    copy('sounds/'+sound+'.ogg','sounds/lockdown/'+sound+'.ogg');
    files.push(ns+'lockdown/'+sound);
  }
  if(files.length){sounds[key]={sounds:files};catalog.sounds.push(key)}
}
json(A+'sounds',sounds);
const mobs=convertMobs({src,a,save,json,copy,A,catalog,modelRef,translate});

for(const k of Object.keys(catalog.mobs)){
  if(!k.startsWith('ld_'))continue;
  for(const [i,l] of lang.entries()){
    const n=l['entity.scpsurvival.'+k];
    l['item.scpsurvival.'+k+'_spawn_egg']=i?n+' spawn egg':'Яйцо призыва · '+n;
  }
}
const labels=fs.readdirSync(a+'textures/labels').filter(k=>k.endsWith('.png')).map(k=>k.slice(0,-4));
for(const number of labels){
  const k='sign_'+number;
  copy('textures/labels/'+number+'.png','textures/block/lockdown/sign_'+number+'.png');
  const model=flat(ns+'block/lockdown/sign_'+number,1);
  json(A+'models/block/ld_'+k,model);
  const variants={};
  ['north','east','south','west'].forEach((d,i)=>variants['facing='+d]={model:ns+'block/ld_'+k,y:90*i});
  json(A+'blockstates/ld_'+k,{variants});
  modelRef(k,'block/ld_'+k);
  translate('block',k,'','Табличка SCP-'+number,'SCP-'+number+' label');
  known.add(k);catalog.blocks.push(k);
  json(D+'loot_table/blocks/ld_'+k,{type:'minecraft:block',pools:[{rolls:1,entries:[{type:'minecraft:item',name:id(k)}]}]});
}
for(const [token,num] of Object.entries(catalog.tokens)){
  recipe('label_'+num,{type:'minecraft:crafting_shaped',group:'ld_labels',pattern:['pip','ptp','ppp'],
    key:{p:'minecraft:paper',i:'minecraft:black_dye',t:id(token)},result:{id:id('sign_'+num)}});
}
json(D+'advancement/recipes/lockdown',{
  criteria:{bench:{trigger:'minecraft:inventory_changed',conditions:{items:[{items:'minecraft:crafting_table'}]}}},
  rewards:{recipes:crafting.map(k=>ns+'lockdown/'+k)}
});
console.log('recipes',crafting.length);
json('data/minecraft/tags/item/arrows',{values:[id('tranq_arrow')]});
for(const [mob,drops] of Object.entries({
  living_armor:[['baton',1,1]],plant_cow:[['minecraft:vine',0,2],['minecraft:short_grass',1,3]],
  electric_sheep:[['raw_thunder_meat',1,2],['electric_wool',1,1]],rat:[['rodent_tail',0,1]],mouse:[['rodent_tail',0,1]],
  ice_spider:[['spider_fluid',0,1]],shadow_spider:[['spider_fluid',0,1]],crystal_butterfly:[['minecraft:quartz',0,1]]
})){
  json(D+'loot_table/entities/ld_'+mob,{type:'minecraft:entity',pools:drops.map(([key,min,max])=>({rolls:1,
    entries:[{type:'minecraft:item',name:key.includes(':')?key:id(key),functions:[
      {function:'minecraft:set_count',count:{type:'minecraft:uniform',min,max}}]}]}))});
}
for(const key of ['crafter','recipe_book1','recipe_book2','grey_slot'])copy('textures/ui/'+key+'.png','textures/gui/lockdown/'+key+'.png');
const classes={};
for(const [,num,kind] of read(src+'registration/SCPs.java').matchAll(/\.info\("([^"]+)", .*?ObjectClass\.(\w+)/g))classes[num.toLowerCase()]=kind.toLowerCase();
json('lockdown/classes',classes);
json('lockdown/book',crafting.map(k=>JSON.parse(read(root+D+'recipe/lockdown/'+k+'.json'))).filter(r=>r.type.includes('crafting')));
const general={};
for(const [,key] of read(src+'GeneralInfo.java').matchAll(/\w+\("(\w+)"\)/g)){
  let path='modinfo/ru-ru/'+key+'.txt';
  if(!fs.existsSync(a+path))path='modinfo/en-us/'+key+'.txt';
  general[old[0]['scp.'+key]??key]=read(a+path).replaceAll('\r','').trim();
}
json('lockdown/general',general);
const rotations={};
for(const [,num,rotation] of read(src+'registration/SCPs.java').matchAll(/\.info\("([^"]+)".*?\.defaultStructure\(.*?Rotation\.(\w+)/g))rotations[num.toLowerCase()]=rotation;
json('lockdown/rotations',rotations);
const texts={};
for(const file of fs.readdirSync(a+'knowledge/en-us')){
  if(!file.endsWith('.txt'))continue;
  texts[file.slice(0,-4)]=read(a+'knowledge/en-us/'+file).replaceAll('\r','').trim();
}
texts['173']=read(a+'knowledge/ru-ru/173.txt').replaceAll('\r','').trim();
texts['096']='Скромник\n\nВ покое сидит или бродит по камере. Если посмотреть ему в лицо, он закрывает его руками и начинает кричать. Через 29 секунд преследует тех, кто его увидел.\n\nСтойте за спиной или смотрите в пол. Скромник способен ломать двери и стекло, если разрешено разрушение блоков мобами.\n\nДля камеры нужен документ. Shift + ПКМ показывает границы на 15 секунд. Размер камеры 16 × 27, высота 8.';
texts['524']='Уолтер · Всеядный кролик\n\nСодержите отдельно от запасов продовольствия. Уолтер поедает брошенную рядом еду.';
texts['529']='Джози · Кошка, которой наполовину нет\n\nДружелюбна. Следует за человеком, если он задерживается поблизости. Отсутствие задней половины тела не мешает ей передвигаться.';
texts['573']='Дудочка крысолова\n\nИгра на дудочке привлекает существ в радиусе 15 блоков. Проверьте двери соседних камер перед экспериментом.';
texts['1000']='Снежный человек\n\nКрупный враждебный гуманоид. Не заходите в камеру без защитного снаряжения.';
texts['472']='Кровавый камень\n\nКонтакт временно усиливает человека и вызывает сильный голод. Перед опытом запаситесь едой.';
texts['997']='Архив SCP-997\n\nКамера доступна по жетону. Оригинальный файл досье не включён в архив версии 2.4.3.';
json('lockdown/documents',texts);
const fluids={
  fountain_of_youth_liquid:['water','flowing','Вода из фонтана молодости','Fountain of Youth'],
  spider_fluid:['spider','flowing','Паучий секрет','Spider fluid'],
  red_liquid:['red_fluid','flowing','Красная жидкость','Red liquid'],
  swamp_water:['811_swamp_water','flow','Болотная вода','Swamp water'],
  h_cl_fluid:['hydrochloric_acid','flow','Соляная кислота','Hydrochloric acid']
};
for(const [key,[tex,suffix,ru,en]] of Object.entries(fluids)){
  const still=texture('scp:liquids/'+tex+'_still');
  texture('scp:liquids/'+tex+'_'+suffix);
  json(A+'blockstates/ld_'+key,{variants:{'':{model:ns+'block/ld_'+key}}});
  json(A+'models/block/ld_'+key,cube(still));
  json(A+'items/ld_'+key+'_bucket',{model:{type:'neoforge:fluid_container',fluid:id(key),
    textures:{base:'minecraft:item/bucket',fluid:'neoforge:item/mask/bucket_fluid'}}});
  for(const [i,name] of [ru,en].entries()){
    lang[i]['block.scpsurvival.ld_'+key]=name;
    lang[i]['fluid_type.scpsurvival.ld_'+key]=name;
    lang[i]['item.scpsurvival.ld_'+key+'_bucket']=i?name+' Bucket':'Ведро · '+name;
  }
}
function state({Name,Properties:p={}}){
  let k=Name.split(':')[1];
  if(Name.startsWith('scp:')){
    k=aliases[k]??k;
    if(!known.has(k)){missing.add('structure/'+k);return {Name:'minecraft:smooth_stone'}}
    if(fluids[k])return {Name:id(k),Properties:{level:String(p.level??0)}};
    const props={facing:['north','east','south','west'].includes(p.facing)?p.facing:'north'};
    if(doors.includes(k)||tall[k]||k==='desk')props.upper=String(['right','upper','top'].includes(p.half)||p.top==='true'||p.bottom==='false');
    if(doors.includes(k))props.open='false';
    return {Name:id(k),Properties:props};
  }
  const shade=colors.indexOf(p.color==='silver'?'light_gray':p.color);
  let name=vanilla(k,Math.max(0,shade));
  if(['planks','log','leaves','leaves2','log2','wooden_slab'].includes(k)&&woods.includes(p.variant))name=p.variant+'_'+k.replace('2','').replace('wooden_slab','slab');
  if(['stone','dirt','stonebrick'].includes(k)&&['andesite','diorite','granite','podzol','coarse_dirt'].includes(p.variant))name=p.variant;
  if(k==='torch'&&p.facing!=='up')name='wall_torch';
  if(k==='redstone_torch'&&p.facing!=='up')name='redstone_wall_torch';
  const props={};
  for(const key of ['facing','hinge','open','axis','rotation','lit','age','part','shape','layers','half','face','powered','delay','inverted','attached','type','level','waterlogged','persistent']){
    if(p[key]&&p[key]!=='none')props[key]=p[key];
  }
  if(name.endsWith('_slab')&&p.half){props.type=p.half;delete props.half}
  if(name.includes('leaves'))props.persistent='true';
  if(k==='lit_redstone_lamp')props.lit='true';
  if(k==='daylight_detector_inverted')props.inverted='true';
  if(['torch','redstone_torch'].includes(name))delete props.facing;
  if(name==='lever'&&p.facing?.includes('_')){props.face=p.facing.startsWith('up')?'floor':'ceiling';props.facing='north'}
  if(name==='stone_button'&&['up','down'].includes(props.facing)){props.face=props.facing==='up'?'floor':'ceiling';props.facing='north'}
  return {Name:'minecraft:'+name,...(Object.keys(props).length?{Properties:props}:{})};
}
const rawFiles=fs.readdirSync(a+'structures',{recursive:true}).filter(f=>f.endsWith('.nbt'));
for(const file of rawFiles){
  const name=file.slice(0,-4).replaceAll('\\','/'),s=readStructure(a+'structures/'+file);
  const palette=s.palette.map(state),blocks=[],entities=[],occupied=new Map();
  const index=(b)=>{palette.push(b);return palette.length-1};
  const barrel=index({Name:'minecraft:barrel',Properties:{facing:'up',open:'false'}});
  for(const b of s.blocks){
    const out={state:b.state,pos:b.pos},raw=b.nbt;
    if(s.palette[b.state].Name==='scp:card_reader'){
      const access=Math.max(1,Math.min(5,1+Number(raw?.['Security level']??0)));
      out.state=index({Name:id('card_reader'),Properties:{...palette[b.state].Properties,access:String(access)}});
    }
    const machine=s.palette[b.state].Name;
    if(machine==='scp:control_panel')out.nbt={id:ns+'ld_station',Mode:Number(raw?.Mode??2),Dictionary:Buffer.of(raw?.['Dictionary matching']?1:0)};
    if(machine==='scp:scp079')out.nbt={id:ns+'ld_station',Range:Number(raw?.Range??10),On:Buffer.of(raw?.Turned_on?1:0)};
    const stacks=raw?.Items?.Items??raw?.Items;
    if(Array.isArray(stacks)&&stacks.length){
      const contents=[];
      for(const it of stacks){
        if(!it.id||!it.Count||contents.length>=27)continue;
        const key=it.id.replace('scp:','');
        const item=it.id==='forge:bucketfilled'?(fluids[it.tag?.FluidName]?id(it.tag.FluidName)+'_bucket':'minecraft:water_bucket'):it.id.startsWith('scp:')?id(key):ingredient({item:it.id,data:it.Damage??0});
        if(item==='minecraft:air')continue;
        contents.push({Slot:Buffer.of(contents.length),id:item,count:Math.max(1,it.Count)});
      }
      const capacity=machine==='scp:file_cabinet'?18:machine==='scp:desk'&&palette[b.state].Properties.upper==='false'?12:0;
      if(contents.length&&contents.length<=capacity){
        out.nbt={id:ns+'ld_station'};
        contents.forEach(({id,count},i)=>out.nbt['Slot'+i]={id,count});
      }else if(contents.length){out.state=barrel;out.nbt={id:'minecraft:barrel',Items:contents}}
    }
    occupied.set(b.pos.join(),out);
    blocks.push(out);
  }
  for(const e of s.entities){
    const key=e.nbt.id.replace('scp:','');
    if(key==='label'){
      const number=(e.nbt.Number??name).toLowerCase();
      const b=occupied.get(e.blockPos.join());
      if(b&&labels.includes(number)&&palette[b.state].Name==='minecraft:air')
        b.state=index({Name:id('sign_'+number),Properties:{facing:['north','east','south','west'][Math.round((e.nbt.Rotation?.[0]??0)/90+4)%4]}});
      continue;
    }
    const entity=mobs[key]?ns+mobs[key]:['minecraft:chicken','minecraft:bat'].includes(key)?key:null;
    if(!entity)continue;
    const pos=e.pos.map(double);
    entities.push({pos,blockPos:e.blockPos,nbt:{id:entity,Pos:pos,PersistenceRequired:Buffer.of(1)}});
  }
  if(!name.includes('/'))catalog.rooms.push(name);
  save(D+'structure/lockdown/'+name+'.nbt',encode({size:s.size,blocks,palette,entities,DataVersion:4671}));
}
for(const name of ['148diamond','3d_specs','arrow_proof_vest','hazard_suit','nightvision','scp143armor','swatarmor']){
  const layers={};
  for(const [i,slot] of ['humanoid','humanoid_leggings'].entries()){
    const f='textures/models/armor/'+name+'_layer_'+(i+1)+'.png';
    if(!fs.existsSync(a+f))continue;
    copy(f,'textures/entity/equipment/'+slot+'/ld_'+name+'.png');
    layers[slot]=[{texture:prefix+name}];
  }
  json(A+'equipment/ld_'+name,{layers});
}
const dim=JSON.parse(read(root+D+'dimension/maze.json'));
json(D+'dimension/pocket',dim);
const sites=['facility_original','facility_cb','facility_flooded'];
for(const name of sites){
  const pool=JSON.parse(read(root+D+'worldgen/template_pool/quarantine.json'));
  pool.elements[0].element.location=ns+'lockdown/generated/'+name;
  json(D+'worldgen/template_pool/ld_'+name,pool);
  const structure=JSON.parse(read(root+D+'worldgen/structure/quarantine.json'));
  structure.start_pool=prefix+name;
  // 1.21.11 adds the first pool element to the structure only at positive depth.
  structure.size=1;
  structure.start_height.absolute=-4;
  structure.max_distance_from_center=108;
  json(D+'worldgen/structure/ld_'+name,structure);
}
json(D+'worldgen/structure_set/lockdown',{structures:sites.map(k=>({structure:prefix+k,weight:1})),placement:{type:'minecraft:random_spread',spacing:38,separation:15,salt:243173}});
json(D+'tags/worldgen/structure/lockdown',{values:sites.map(k=>prefix+k)});
json(D+'worldgen/configured_feature/telekill',{type:'minecraft:ore',config:{size:5,discard_chance_on_air_exposure:0,targets:[{target:{predicate_type:'minecraft:tag_match',tag:'minecraft:stone_ore_replaceables'},state:{Name:id('telekill_ore'),Properties:{facing:'north'}}}]}});
json(D+'worldgen/placed_feature/telekill',{feature:ns+'telekill',placement:[{type:'minecraft:count',count:4},{type:'minecraft:in_square'},{type:'minecraft:height_range',height:{type:'minecraft:uniform',min_inclusive:{absolute:2},max_inclusive:{absolute:48}}},{type:'minecraft:biome'}]});
json(D+'neoforge/biome_modifier/telekill',{type:'neoforge:add_features',biomes:'#minecraft:is_overworld',features:ns+'telekill',step:'underground_ores'});
json('data/minecraft/tags/block/mineable/pickaxe',{values:catalog.blocks.map(id)});
json('data/minecraft/tags/block/needs_iron_tool',{values:[id('telekill_ore')]});
for(const [i,k] of langKeys.entries())save(A+'lang/'+k+'.json',JSON.stringify(lang[i],null,2)+'\n');
json('lockdown/catalog',catalog);
console.log('unresolved',Array.from(missing).join(' '));
console.log('roomless',Object.values(catalog.tokens).filter(n=>!catalog.rooms.includes(n)));
console.log(Object.entries(catalog).map(([k,v])=>[k,Object.keys(v).length]));
