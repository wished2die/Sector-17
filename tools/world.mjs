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
    type:'minecraft:jigsaw',biomes:'#scpsurvival:sites',step:'surface_structures',spawn_overrides:{},
    terrain_adaptation:'beard_thin',start_pool:key,size:1,start_height:{absolute:offset},
    project_start_to_heightmap:'WORLD_SURFACE_WG',max_distance_from_center:80,use_expansion_hack:false
  });
  spawns.push({structure:key,weight});
}
for(const [index,[name,topic,col,kind,codes,gear]] of labs.entries()){
  const line=col+'_concrete',glass=col+'_stained_glass';
  site(name,-6,3);
  template(name,[25,15,21],(s,b,mob,loot)=>{
    b(0,0,0,24,12,20,'air');
    for(let y of [0,6]){
      b(0,y,0,24,y,20,plain);
      b(1,y,1,23,y,19,wall);
      b(11,y,1,13,y,19,trim);
      for(let x of [0,24]) b(x,y+1,0,x,y+5,20,wall);
      for(let z of [0,20]) b(0,y+1,z,24,y+5,z,wall);
      for(let x of [0,10,14,24]){
        b(x,y+1,1,x,y+5,19,trim);
        for(let z of [2,8,11,17]) b(x,y+2,z,x,y+3,z+1,glass);
        if(x>0 && x<24)for(let z of [4,13]) b(x,y+1,z,x,y+3,z+2,'air');
      }
      for(let x of [1,15]) {
        b(x,y+1,10,x+8,y+5,10,trim);
        b(x+1,y+2,10,x+7,y+3,10,glass);
        for(let z of [0,20]) {
          b(x+1,y+2,z,x+7,y+3,z,y?'tinted_glass':trim);
          b(x,y+4,z,x+8,y+4,z,line);
        }
      }
      for(let x of [0,10,14,24])for(let z of [0,20])b(x,y+1,z,x,y+5,z,plain);
      for(let x of [5,12,19]) for(let z of [3,8,13,17]) b(x,y+5,z,x,y+5,z+1,lamp);
      for(let z=1;z<20;z+=2)s(12,y,z,line);
      for(let z of [3,12]) for(let x of [10,14]) b(x,y+1,z,x,y+4,z,line);
      s(11,y+4,2,ns+'camera_'+topic);
    }
    b(0,12,0,24,12,20,plain);
    b(1,12,1,23,12,19,trim);
    for(let x of [2,17])b(x,13,3,x+4,13,5,'cut_copper');
    for(let x of [2,22])b(x,13,17,x,14,17,'iron_bars');
    b(11,7,0,13,10,0,'air');b(10,11,0,14,11,0,line);
    for(let x of [10,14])s(x,9,0,lamp);
    // Stairwell rises to the main level on the south end of the hallway.
    b(11,6,11,13,6,16,'air');
    for(let i=0;i<6;i++)b(11,1+i,11+i,13,1+i,11+i,'smooth_stone');
    b(11,6,9,13,6,9,'yellow_concrete');
    for(let x of [10,14]) b(x,7,10,x,8,11,'yellow_concrete');
    for(let x of [3,20])for(let y of [7,11])b(x,y,0,x+1,y,0,plain);
    for(let x of [7,17]) b(x,13,1,x,14,1,'iron_bars');
    b(10,12,0,14,12,0,line);
    for(let x of [11,13]) s(x,12,0,lamp);
    for(let x of [2,16]){
      b(x,7,2,x+6,7,2,plain); b(x,7,12,x+6,7,12,plain);
      s(x+3,8,2,ns+'station_'+topic);
      loot(x+1,8,2,'papers');
      s(x+5,8,2,'flower_pot');
      b(x,7,18,x+6,9,18,'bookshelf');
      loot(x+3,8,18,'drawer');
      loot(x+2,8,12,'common','chest');
      for(let z of [4,14])s(x+3,7,z,'smooth_stone_slab');
    }
    // Sector-specific silhouettes, contents and internal partitions.
    if(index===0)for(let x of [3,6,17,20])b(x,7,6,x+1,7,7,'white_wool');
    if(index===1)for(let x of [4,19]){b(x,13,8,x,14,8,'lightning_rod');b(x-2,12,8,x+2,12,10,glass)}
    if(index===2)for(let z of [6,15])for(let x of [3,7,17,21])b(x,7,z,x,10,z,'amethyst_block');
    if(index===3)for(let x of [2,16])for(let z of [6,15])b(x,7,z,x+5,8,z,'oak_planks');
    const slots=[[3,3],[7,3],[17,3],[21,3],[3,15],[7,15],[17,15]];
    codes.split(' ').forEach((code,i)=>{
      const [x,z]=slots[i];
      if(code==='183'||code==='301'){s(x,1,z,ns+'scp_'+code);return}
      b(x-1,1,z-1,x+1,1,z+1,plain);
      s(x,1,z+1,line); s(x,code==='094'?3:2,z,ns+'scp_'+code);
      if(code==='158')b(x,3,z,x,5,z,'iron_bars');
    });
    loot(22,1,18,'rare_'+topic,'chest');loot(16,1,18,'common');
    s(20,1,17,ns+'station_'+topic);
    s(19,4,11,ns+'camera_'+topic);
    mob(5,1,7,kind);
    mob(19,1,8,index===0?'echo':kind);
    if(index===1)mob(5,1,18,'shade');
  });
}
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
json('tags/worldgen/structure/labs',{values:spawns.slice(0,4).map(s=>s.structure)});


for(const dim of ['store','maze']){
  json('dimension/'+dim,{type:'minecraft:overworld',generator:{type:'minecraft:flat',settings:{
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
template('test_cell',[6,5,6],(s,b)=>{b(0,0,0,5,0,5,'stone');b(0,1,0,5,4,5,'air')});
template('test_hall',[32,10,16],(s,b)=>b(0,0,0,31,0,15,'stone'));

