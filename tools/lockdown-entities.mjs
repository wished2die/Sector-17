import fs from 'node:fs';
import path from 'node:path';
// Mechanical conversion of Forge ModelRenderer pivots, UV offsets and parent links.
const models={
 killer_statue:'Model_173 scp173',old_man:'- old_man',old_man_d:'- old_man',eye_pod:'EyePod scp_131a',
 blob_worm:'SCP111Blobworm blobworm',glow_drake:'SCP111Glowdrake glowdrake',goo_wyvern:'SCP111Goowyvern goowyvern',gunk_wyvern:'SCP111Gunkwyvern gunkwyvern',ooze_drake:'SCP111Oozedrake oozedrake',slimy_belly:'SCP111Slimybelly slimybelly',
 scp966:'SleepKiller scp966','scp087-1':'SCP_087_1 scp087_1',plague_doctor:'SCP_049 049',plague_zombie:'- 020_overlay',black_shuck:'BlackShuck black_shuck',dark_eyes:'EyesInTheDark scp280',bigfoot:'BigFootAdult bigfoot',
 builder_bear:'BuilderBear scp1048',builder_bear_a:'BuilderBear scp1048a',builder_bear_c:'BuilderBear scp1048c',
 spec_ghost:'ModelSpecGhost spec_ghost',shadow_spider:'IceSpider ice_spider',young_girl:'ModelYoungGirl young_girl',cowbell_entity:'SCP513_1 scp513_1',with_many_voices:'ModelManyVoices many_voices',deviant:'ModelDeviantA deviant_a',homunculus:'SCP019A homunculusa',pink_flamingo:'SCP_1507 1507',
 shy_guy:'SCP096Walking shyguy_passive',rat:'Rat rat',mouse:'Mouse mouse',vermin_god:'ModelVerminGod vermin_god',allosaurus:'SCP_250 scp250',pterodactyl:'SCP_346 pterodactyl',absent_shark:'AbsentShark absent_shark',crystal_butterfly:'CrystalButterfly scp553',ice_spider:'IceSpider ice_spider',
 scp_354_1:'SCP_354_1 scp354_1',scp_354_3:'SCP354_3 scp_354_3',scp_354_4:'SCP354_4 scp_354_4',scp_354_14:'SCP354_14 scp_354_14',scp_354_15:'MagmaFeline scp_354_15',scp_354_16:'IcyFeline scp_354_16',scp_354_18:'SCP354_18 scp_354_18',
 dpersonnel:'DClassA dpersonnel/a',scp160:'SCP160 scp160',electric_sheep:'SCP_594 scp594_whooly',elc_sheep_lamb:'SCP_594_Lamb scp594_lamb',plant_cow:'SCP_843 scp843',eyeball:'SCP_718B scp718',swamp_woman:'SCP811 scp811',scp_3199:'SCP3199Normal scp3199',scp3199hatchling:'SCP3199Normal scp3199',scp_josie:'ModelJosieWalking josie',living_armor:'ModelAutonomousArmor living_armor',scp_2295:'PatchworkBear patchwork_bear',scp682:'SCP_682 scp682',heavy_golem:'HeavyGolem2 heavy_golem_neutral',hostile_golem:'HeavyGolem2 heavy_golem_hostile',scp143_fr:'SCP_143_FR scp143_fr2',scp4307:'SCP_4307_standing scp4307',scp059_fr:'SCP_059_FR_1 scp059-fr-1',scp059_blizzard:'IcyFeline scp_354_16',scp098:'SCP_098 098',bananazilla:'Bananazilla 2761',omnivorous_rabbit:'- scp524',scp2521:'SCP2521 scp2521',scp020zombie:'- 020_overlay',scp015boss:'SCP_015_victim scp015victim'
};
const shared={killer_statue:'sentinel',shy_guy:'echo',dark_eyes:'shade',plague_doctor:'orderly'};
function value(s){
  const v=s.replaceAll('(float)','').replace(/[()f ]/g,'').replace('Math.PI',String(Math.PI)).split('/');
  const n=Number(v[0])/Number(v[1]??1);
  if(!Number.isFinite(n))throw Error(s);
  return n;
}
function geometry(s,name){
  const parts={}, order=[];
  const def=s.split(/public void func_78088_a|public void render\(/)[0];
  const tex=[Number(s.match(/field_78090_t = (\d+)/)?.[1]??64),Number(s.match(/field_78089_u = (\d+)/)?.[1]??(name==='Model_173'?64:32))];
  for(const [,key,u,v] of def.matchAll(/(?:this\.|ModelRenderer )(\w+) = new ModelRenderer\(\(ModelBase\)this, (-?\d+), (-?\d+)\);/g))
    parts[key]={key,u:+u,v:+v,pivot:[0,0,0],rot:[0,0,0],parent:''};
  for(const [,key,op,args] of def.matchAll(/this\.(\w+)\.func_(78790_a|78789_a|78793_a|78792_a)\((.*)\);/g)){
    if(!parts[key])continue;
    if(op==='78792_a'){const child=args.slice(5);if(parts[child])parts[child].parent=key;continue}
    const vals=args.split(',').map(value);
    if(op==='78793_a')parts[key].pivot=vals;
    else parts[key].box=vals.length===6?[...vals,0]:vals;
  }
  for(const [,key,angles] of def.matchAll(/this\.(?:setRotateAngle|setRotation|setRotationAngle)\(this\.(\w+), (.*)\);/g)){
    if(parts[key]&&!angles.includes('limbSwing'))parts[key].rot=angles.split(',').map(value);
  }
  for(const [,k] of def.matchAll(/this\.(\w+).field_78809_i = true/g))if(parts[k])parts[k].mirror=true;
  function append(parent){for(const p of Object.values(parts))if(p.parent===parent){order.push(p);append(p.key)}}
  append('');
  if(!order.length||order.some(p=>!p.box)||order.length!==(def.match(/new ModelRenderer\(/g)??[]).length)console.log('geometry',name,order.length,def.match(/new ModelRenderer\(/g)?.length);
  return {tex,parts:order};
}
export function convertMobs({src,a,save,json,copy,A,catalog,modelRef,translate}){
  const files=fs.readdirSync(src+'models',{recursive:true}), entities=fs.readdirSync(src+'entity',{recursive:true});
  const read=f=>fs.readFileSync(src+f,'utf8');
  function add(name){
    if(name==='-')return;
    const file=files.find(f=>path.basename(f)===name+'.java');
    if(!file)throw Error(name);
    json('lockdown/models/'+name,geometry(read('models/'+file),name));
  }
  for(const n of ['SCP096Crying','SCP096Hunting','SCP096Sitting','ModelJosieSitting','SCP3199Hunt','SCP_346_flying','Bananazilla_Swimming','SCP_4307_swimming'])add(n);
  copy('textures/entities/shyguy_active.png','textures/entity/ld_shy_guy_active.png');
  const lookup={};
  const colors=Object.fromEntries([...read('General.java').matchAll(/IntegerColor (\w+) = new IntegerColor\(([^)]+)\)/g)].map(([,k,v])=>[k,Number(v)]));
  for(const [,key,type,args] of read('registration/Entities.java').matchAll(/Entities.registerEntity2\("([^"]+)", (\w+)\.class(.*)\);/g)){
    if(!models[key])continue;
    const file=entities.find(f=>path.basename(f)===type+'.java');
    const s=file?read('entity/'+file):'';
    const dim=s.match(/this.func_70105_a\(([0-9.]+)f, ([0-9.]+)f\)/);
    const [model,skin]=models[key].replace('dpersonnel/a','dperson/dpa').split(' ');
    const kind=shared[key]??'ld_'+key;
    lookup[key]=kind;
    add(model);
    copy('textures/entities/'+skin+'.png','textures/entity/ld_'+key+'.png');
    const tiny=key.startsWith('builder_bear')||key==='scp3199hatchling';
    catalog.mobs[kind]={key,model,width:Number(dim?.[1]??.62),height:Number(dim?.[2]??(tiny?.92:1.9))};
    if(!shared[key]){
      translate('entity',key,'entity.scp.'+key+'.name');
      translate('item',key+'_spawn_egg','','Яйцо призыва · '+key,'Spawn · '+key);
      const palette=[...args.matchAll(/new IntegerColor\(([^)]+)\)|General\.(\w+)/g)].map(([,n,k])=>k?colors[k]:Number(n));
      const rgb=(palette[0]??0xa9bbcaff)>>>8;
      const tint=[16,8,0].reduce((color,shift)=>color|(Math.round(45+((rgb>>>shift)&255)*.82)<<shift),0);
      json(A+'items/ld_'+key+'_spawn_egg',{model:{type:'minecraft:model',model:'minecraft:item/egg',tints:[{type:'minecraft:constant',value:tint}]}});
    }
  }
  return lookup;
}
