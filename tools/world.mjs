// Deterministic structure templates, built with plain Node and the Java NBT wire format.
import fs from 'node:fs';
import {gzipSync} from 'node:zlib';
const root='src/main/resources/data/scpsurvival/', ns='scpsurvival:';
function save(path,data){
  fs.mkdirSync(root+path.slice(0,path.lastIndexOf('/')),{recursive:true});
  fs.writeFileSync(root+path,data);
}
const json=(path,data)=>save(path+'.json',JSON.stringify(data,null,2)+'\n');
const num=(v,n)=>{let b=Buffer.alloc(n);b.writeIntBE(v,0,n);return b};
const str=v=>Buffer.concat([num(Buffer.byteLength(v),2),Buffer.from(v)]);
const flag=v=>Buffer.of(+v);
const dbl=v=>{let b=Buffer.alloc(8);b.writeDoubleBE(v);return b};
function tag(v){
  if (typeof v==='string')return [8,str(v)];
  if (typeof v==='number')return [3,num(v,4)];
  if (Buffer.isBuffer(v))return [v.length===8?6:1,v];
  if (Array.isArray(v))return [9,Buffer.concat([flag(v.length?tag(v[0])[0]:0),num(v.length,4),...v.map(w=>tag(w)[1])])];
  return [10,Buffer.concat([...Object.entries(v).flatMap(([k,w])=>{let [i,b]=tag(w);return [flag(i),str(k),b]}),flag(0)])];
}
function template(name,size,build){
  const blocks=new Map(),palette=[],states=new Map(),entities=[];
  const set=(x,y,z,block,nbt)=>{
    let [Name,props]=block.split('[');
    if(!Name.includes(':')) Name='minecraft:'+Name;
    if(!states.has(block)){
      states.set(block,palette.length);
      const entry={Name};
      if(props)entry.Properties=Object.fromEntries(props.replace(']','').split(',').map(p=>p.split('=')));
      palette.push(entry);
    }
    const pos=[x,y,z];
    if(pos.some((c,i)=>c<0||c>=size[i]))throw Error(name+' outside '+pos);
    blocks.set(pos.join(),{pos,state:states.get(block),...(nbt?{nbt}:{})});
  };
  const box=(x,y,z,X,Y,Z,b)=>{
    for(let i=x;i<=X;i++)for(let j=y;j<=Y;j++)for(let k=z;k<=Z;k++)set(i,j,k,b);
  };
  function mob(x,y,z,id){
    const pos=[dbl(x+.5),dbl(y),dbl(z+.5)];
    entities.push({pos,blockPos:[x,y,z],nbt:{id:ns+id,PersistenceRequired:flag(true),Pos:pos}});
  }
  function loot(x,y,z,table,chest='barrel'){
    set(x,y,z,chest+'[facing=south]',{id:'minecraft:'+chest,LootTable:ns+'chests/'+table});
  }
  build(set,box,mob,loot);
  const object={DataVersion:4671,size,palette,blocks:Array.from(blocks.values()),entities};
  save('structure/'+name+'.nbt',gzipSync(Buffer.concat([Buffer.of(10,0,0),tag(object)[1]])));
  console.log(name,blocks.size,entities.length);
}

const plain='polished_deepslate',wall='light_gray_concrete',lamp='sea_lantern',trim='gray_concrete',white='white_concrete';
const labs=[
  ['quarantine','bio','red','orderly','049 069 077 158 195 212 343','scp_063 scp_170'],
  ['observatory','optic','cyan','sentinel','090 094 159 179 183 280 141','scp_268 scp_117'],
  ['phase_lab','phase','purple','shade','155 167 216 233 243 259 301','scp_287 scp_288'],
  ['depot','store','yellow','employee','261 294 3008 159 243 216 155','scp_117 scp_288']
];
const spawns=[];
function site(name,offset,weight){
  const key=ns+name;
  json('worldgen/template_pool/'+name,{fallback:'minecraft:empty',elements:[{weight:1,element:{
    element_type:'minecraft:single_pool_element',location:key,processors:'minecraft:empty',projection:'rigid'}}]});
  json('worldgen/structure/'+name,{
    type:'minecraft:jigsaw',biomes:name==='mountain'?'#scpsurvival:highland':'#scpsurvival:sites',step:'surface_structures',spawn_overrides:{},
    terrain_adaptation:'beard_thin',start_pool:key,size:1,start_height:{absolute:offset},
    project_start_to_heightmap:'WORLD_SURFACE_WG',max_distance_from_center:80,use_expansion_hack:false
  });
  spawns.push({structure:key,weight});
}
import {depths} from './depths.mjs';
depths(template,site,labs,ns);
// Separate highland pool keeps lowland site selection stable.
const alpine=['mountain','optic','cyan','sentinel','090 094 159 179 183 280 141','scp_268 scp_117'];
depths(template,site,[alpine],ns);
const summit=spawns.pop();
json('worldgen/structure_set/highland',{structures:[summit],placement:{type:'minecraft:random_spread',salt:1704982,spacing:15,separation:6}});
json('tags/worldgen/biome/highland',{values:['jagged_peaks','frozen_peaks','stony_peaks','snowy_slopes','windswept_hills','windswept_gravelly_hills','windswept_forest','grove'].map(k=>'minecraft:'+k)});

site('factory',0,1);
template('factory',[19,14,17],(s,b,mob,loot)=>{
  b(0,0,0,18,11,15,'bricks');b(1,1,1,17,10,14,'air');
  b(8,1,0,10,4,0,'air');
  for(let x of [2,8,14]){
    b(x,1,3,x+2,4,5,'exposed_copper');
    b(x+1,5,4,x+1,13,4,'polished_basalt');
    s(x,6,2,lamp);
  }
  b(1,6,10,17,6,14,plain);b(1,7,10,17,9,10,'tinted_glass');
  b(10,7,15,11,9,15,'air');
  for(let i=0;i<6;i++)b(4+i,0,16,4+i,i+1,16,'iron_block');
  b(10,6,16,11,6,16,'iron_block');
  s(6,7,11,ns+'scp_176');s(4,7,11,ns+'station_phase');s(8,9,11,ns+'camera_phase');
  loot(14,7,12,'papers');mob(8,1,8,'echo');
});
json('tags/worldgen/biome/sites',{values:['plains','meadow','taiga','forest','desert','savanna','birch_forest','snowy_plains','sunflower_plains','dark_forest'].map(k=>'minecraft:'+k)});
json('worldgen/structure_set/sector',{structures:spawns,placement:{type:'minecraft:random_spread',salt:1704981,spacing:17,separation:7}});
json('tags/worldgen/structure/labs',{values:[...spawns.slice(0,4),summit].map(s=>s.structure)});


for(const dim of ['store','maze']){
  json('dimension/'+dim,{type:'minecraft:overworld',generator:{type:dim==='store'?'scpsurvival:store':'minecraft:flat',settings:{
    biome:'minecraft:the_void',features:false,lakes:false,structure_overrides:[],
    layers:[{block:'minecraft:bedrock',height:1},{block:'minecraft:stone',height:62},{block:'minecraft:smooth_stone',height:1}]
  }}});
  for(let i=0;i<3;i++)template(dim+i,[16,10,16],(s,b,mob,loot)=>{
    const shop=dim==='store';
    b(0,0,0,15,0,15,shop?'smooth_stone':white);
    b(0,9,0,15,9,15,shop?trim:white);
    s(0,0,0,'reinforced_deepslate');
    for(let x of [2,13])for(let z of [2,13]){
      b(x,1,z,x,8,z,shop?'yellow_concrete':wall);
      b(x,8,z,x+1,8,z,lamp);
    }
    if(shop){
      for(let x of [3,10]){
        b(x,1,4,x+2,1,9,['spruce_planks','blue_wool','oak_planks'][i]);
        b(x,2,4,x+2,3,4,['bookshelf','white_wool','birch_planks'][i]);
        b(x,2,8,x+2,2,8,'oak_slab');
        s(x,2,5,'flower_pot');
      }
      for(let z of [1,8,14]) b(6,7,z,9,7,z,lamp);
      if(i===1)loot(4,2,7,'snacks');
      if(i===2)s(12,2,7,ns+'scp_261');
      b(7,0,1,8,0,15,'yellow_concrete');
    }else{
      for(let v of [0,15]){
        b(0,1,v,15,8,v,white);b(v,1,0,v,8,15,white);
        b(7,1,v,8,3,v,'air');b(v,1,7,v,3,8,'air');
      }
      if(i!==1)b(5,1,2,5,7,11,white);
      if(i!==2)b(10,1,4,10,7,13,white);
      b(6,8,6,9,8,9,lamp);
      if(i===2)loot(3,1,7,'drawer');
    }
  });
}
function item(name,count=1){
  return {type:'minecraft:item',name:name.includes(':')?name:ns+name,...(count>1?{functions:[{function:'minecraft:set_count',count}]}:{})};
}
function table(key,entries,rolls=2,always=[]){
  json('loot_table/chests/'+key,{type:'minecraft:chest',pools:[{rolls,entries},...always.map(e=>({rolls:1,entries:[e]}))]});
}
const paper=item('minecraft:paper',4),iron=item('minecraft:iron_ingot',2);
table('supply',[item('cell'),item('bundle'),item('memo')],2,[item('cell',3),item('card2'),item('protocol'),item('blueprint')]);
table('personnel',[item('tape'),item('personnel'),item('interview')],3,[item('memo'),item('card3'),item('ash')]);
table('bio',[item('sample'),item('torn'),item('serum')],2,[item('damp'),item('leaflet'),item('tape')]);
table('papers',[paper,item('lab_map'),item('circuit')],2,[item('lab_map'),paper]);
table('drawer',[item('fibre'),item('minecraft:string',3),item('bandage'),paper,item('sample')],3);
table('common',[item('sample'),iron,item('minecraft:redstone',4),item('circuit'),item('adrenaline'),item('medkit'),item('fibre')],4,[item('bandage',2),item('serum')]);
table('snacks',['bread','cookie','apple','baked_potato'].map(k=>item('minecraft:'+k,3)));
for(const [,topic,,,,gear] of labs)table('rare_'+topic,[item('adrenaline'),item('sample',2),item('fibre',3),item('serum')],3,gear.split(' ').map(k=>item(k,k==='scp_288'?2:1)));
for (const [result,ingredients,count] of [['guide',['paper','black_dye'],1],['bandage',['paper','paper','string'],2]]){
  json('recipe/'+result,{type:'minecraft:crafting_shapeless',category:'misc',ingredients:ingredients.map(k=>'minecraft:'+k),result:{id:ns+result,count}});
}
for(const [,topic] of labs){
  const k='station_'+topic;
  json('loot_table/blocks/'+k,{type:'minecraft:block',pools:[{rolls:1,entries:[item(k)]}]});
}
json('test_instance/grid',{type:'minecraft:function',environment:'minecraft:default',structure:ns+'test_cell',function:ns+'grid',max_ticks:120});
template('test_cell',[6,5,6],(s,b)=>{b(0,0,0,5,0,5,'stone');b(0,1,0,5,4,5,'air')});
template('test_hall',[32,10,16],(s,b)=>b(0,0,0,31,0,15,'stone'));

