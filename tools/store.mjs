import fs from 'node:fs';
import {art,template} from './store-utils.mjs';
const a='src/main/resources/assets/scpsurvival/',d='src/main/resources/data/scpsurvival/',ns='scpsurvival:';
const write=(k,obj)=>{fs.mkdirSync(k.slice(0,k.lastIndexOf('/')),{recursive:true});fs.writeFileSync(k+'.json',JSON.stringify(obj,null,2)+'\n')};
const ru=JSON.parse(fs.readFileSync(a+'lang/ru_ru.json')),en=JSON.parse(fs.readFileSync(a+'lang/en_us.json'));
const blue=0x134992,yellow=0xffcb22,white=0xf5f2e7,edge=0x283444;
const keys='tile arrow stripe blue column beam ceiling light exit rack boxes counter oak glass price cafe beds chairs stock checkout sofa cushion mattress'.split(' ');
const names='Плитка торгового зала|Маршрут|Разметка|Синяя панель|Опора|Балка|Подвесной потолок|Люминесцентная лампа|Аварийный выход|Стеллаж|Коробки|Прилавок|Дубовый шпон|Витрина|Ценник|Кафе|Спальни|Гостиные|Склад|Касса|Диван|Спинка дивана|Матрас'.split('|');
const colors=[0xc3bdb3,blue,yellow,blue,yellow,0x535b63,0x868988,0xfffce4,0x188953,0x445774,0xc79962,0xf6f0db,0xd4a470,0x8cacbf,white,blue,blue,blue,blue,blue,0xa84c32,0xc36242,white,0x595c5c];
const icons={
 cafe:['1111101','1000111','1000111','0111000','0000000','1111111'],
 beds:['1000000','1011111','1111111','1111111','1000001'],
 chairs:['0111110','0100010','1100011','1111111','0100010'],
 stock:['1110111','1010101','1110111','0000000','1111111'],
 checkout:['0011100','0010100','1111111','1000001','1111111'],
 exit:['0001000','0001100','1111110','1111111','1111110','0001100','0001000'],
 arrow:['0001000','0011100','0110110','1101011','0110110','0011100','0001000']
};
let seed=3008;
function tint(c,n){return [16,8,0].reduce((v,s)=>v+(Math.max(0,Math.min(255,((c>>s)&255)+n))<<s),0)}
for(const [i,k] of [...keys,'off'].entries()){
 const id='store_'+k,tex=ns+'block/'+id;
 art('block/'+id,(r)=>{
   let base=colors[i];
   for(let y=0;y<16;y++)for(let x=0;x<16;x++){
     seed=(1664525*seed+1013904223)>>>0;
     let value=(seed>>>29)-4;
     if(!x||!y)value-=22;
     if(k==='oak'||k==='boxes')value+=Math.round(7*Math.sin(x*5+.3*y));
     if(k!=='glass'||!x||!y||x===15||y===15||x+y===8||x+y===19)r(x,y,1,1,tint(base,value));
   }
   if(k==='tile'){r(1,1,15,1,0xd6d2c8);r(1,2,1,14,0xd6d2c8)}
   if(k==='rack'||k==='boxes'){
     r(0,13,16,3,0xda7029);r(0,15,16,1,edge);r(0,0,2,15,0x294974);r(14,0,2,15,0x294974);
     if(k==='boxes'){r(7,0,2,13,0xe4c492);r(3,6,5,4,white);r(4,7,3,1,edge);r(4,9,2,1,edge)}
     else for(let j=2;j<13;j+=4)r(3,j,10,1,edge);
   }
   if(k==='column'||k==='blue')for(let x=1;x<16;x+=4)r(x,0,1,16,tint(base,-19));
   if(k==='stripe'){r(0,1,16,1,white);r(0,14,16,1,white)}
   if(k==='ceiling'||k==='beam')for(let y of [0,14]){r(0,y,16,1,edge);r(0,y+1,16,1,0xa6a7a4)}
   if(k==='price'){r(0,0,16,4,blue);r(2,1,6,2,yellow);r(1,5,11,1,edge);r(1,7,7,1,edge);r(6,9,10,6,yellow);for(let x of [7,9,12,13])r(x,10,1,4,edge)}
   if(k==='counter'){r(0,1,16,2,0xd5c4ad);r(0,4,16,1,0x867869);r(6,6,4,1,edge)}
   if(k==='sofa'||k==='cushion'||k==='mattress'){r(1,1,14,1,tint(base,18));r(0,14,16,2,tint(base,-44));r(7,7,2,2,tint(base,-18))}
   if(k==='light'||k==='off'){r(0,0,16,16,0x484c53);for(let j of [2,7,12])r(j,0,3,16,base)}
   if(icons[k])icons[k].forEach((line,y)=>[...line].forEach((v,x)=>{if(v==='1')r(1+x*2,8-icons[k].length+y*2,2,2,k==='exit'?white:yellow)}));
 });
 write(a+'models/block/'+id,{parent:'minecraft:block/cube_all',textures:{all:tex},...(k==='glass'?{render_type:'minecraft:cutout'}:{})});
 if(k==='off')continue;
 const model=ns+'block/'+id;
 write(a+'blockstates/'+id,{variants:k==='light'?{'lit=true':{model},'lit=false':{model:ns+'block/store_off'}}:{'':{model}}});
 write(a+'items/'+id,{model:{type:'minecraft:model',model}});
 if(k!=='ceiling')write(d+'loot_table/blocks/'+id,{type:'minecraft:block',pools:[{rolls:1,entries:[{type:'minecraft:item',name:ns+id}]}]});
 ru['block.scpsurvival.'+id]='3008 · '+names[i];en['block.scpsurvival.'+id]='3008 · '+k;
}
for(const [id,n] of Object.entries({employee:'SCP-3008-2',ld_plague_zombie:'SCP-049-2',ld_scp020zombie:'SCP-020',ld_omnivorous_rabbit:'SCP-524'})){
 for(const lang of [ru,en]){
   lang['entity.scpsurvival.'+id]=n;
   lang['item.scpsurvival.'+id+'_spawn_egg']=(lang===ru?'Яйцо призыва · ':'Spawn · ')+n;
 }
}
for(const [lang,code] of [[ru,'ru_ru'],[en,'en_us']]){
 const file='build/lockdown-assets/lang/'+code+'.lang';
 if(fs.existsSync(file))for(const line of fs.readFileSync(file,'utf8').split(/\r?\n/)){
   if(line.startsWith('scp.plague.doctor.'))lang[line.split('=')[0]]=line.slice(line.indexOf('=')+1);
 }
}
write(a+'lang/ru_ru',ru);write(a+'lang/en_us',en);
const name=ns+'storefront';
write(d+'tags/worldgen/biome/storefront_terrain',{values:[
 'minecraft:plains','minecraft:sunflower_plains','minecraft:meadow','minecraft:savanna'
]});
write(d+'worldgen/structure/storefront',{type:'minecraft:jigsaw',biomes:'#scpsurvival:storefront_terrain',step:'surface_structures',spawn_overrides:{},terrain_adaptation:'beard_thin',start_pool:name,size:1,start_height:{absolute:-3},project_start_to_heightmap:'WORLD_SURFACE_WG',max_distance_from_center:80,use_expansion_hack:false});
write(d+'worldgen/structure_set/storefront',{structures:[{structure:name,weight:1}],placement:{type:'minecraft:random_spread',spacing:80,separation:30,salt:3008002}});
write(d+'worldgen/template_pool/storefront',{fallback:'minecraft:empty',elements:[{weight:1,element:{element_type:'minecraft:single_pool_element',location:name,processors:'minecraft:empty',projection:'rigid'}}]});
// One local aisle, copied into the facade and rotated into the four arrival chunks.
const aisle=[];
function put(x,y,z,block){aisle.push({x,y,z,block})}
for(let z=-1;z<=12;z++){
 for(let x=-5;x<=5;x++){
   put(x,-1,z,Math.abs(x)===3?'stripe':x===0&&z%4===0&&z<10?'arrow':'tile');
   // The end panel hides the change in draw distance. Leave both sides open.
   if(z===12)for(let y=0;y<8;y++){
     const chevron=y>=1&&y<=5&&Math.abs(x)===4-Math.abs(y-3);
     put(x,y,z,chevron?'stripe':y===3&&x===0?'stock':'blue');
   }
   put(x,8,z,'ceiling');
   if(Math.abs(x)===2&&z%5!==0)put(x,7,z,'light');
   if(Math.abs(x)===5&&z>=3&&z<=9&&z!==6){
     for(let y=0;y<5;y++)put(x,y,z,y%2?'boxes':'rack');
   }
   if(Math.abs(x)===4&&[1,10].includes(z))for(let y=0;y<8;y++)put(x,y,z,y===2?'blue':y===3?'price':'column');
   if(z===6&&Math.abs(x)<=2)put(x,5,z,x===0?'stock':'blue');
   if(z===6&&Math.abs(x)===2){put(x,6,z,'beam');put(x,7,z,'beam')}
 }
}
write('src/main/resources/lockdown/aisle',aisle);template('storefront',[45,22,39],(set,box)=>{
 const t=k=>ns+'store_'+k;
 const center=22, gate=23;
 const s=(x,y,z,block)=>set(x,y+2,z,block);
 const b=(x,y,z,X,Y,Z,block)=>box(x,y+2,z,X,Y+2,Z,block);
 const rust='factory_blocks:rust_plates', grate='factory_blocks:rgrate', scaffold='factory_blocks:rusty_scaffold';
 // The retaining wall sits two blocks below grade. Keep the outer landscape unfilled.
 b(4,-2,3,40,0,29,'cobbled_deepslate');
 b(5,1,3,39,19,29,'air');
 b(5,0,4,39,0,28,t('tile'));
 for(let [x,z,X,Z] of [[4,3,40,3],[4,4,4,27],[40,4,40,27]])b(x,1,z,X,9,Z,'blue_terracotta');
 for(let x of [6,12,32,38]){
   b(x,1,27,x,8,27,t('column'));
   if(x<38)for(let i=1;i<=5;i++)for(let y=2;y<=6;y++)
     s(x+i,y,27,(i+y+x)%7<2?'air':y===4?grate:t('glass'));
 }
 b(4,8,27,40,9,31,'yellow_terracotta');
 b(4,7,30,40,7,31,'cyan_terracotta');
 b(9,8,30,11,9,31,'air');b(32,9,29,34,9,31,'air');
 for(let x of [6,15,29,38]){
   b(x,1,29,x,6,29,x===29?scaffold:'polished_deepslate');
   if(x!==29)b(x-1,6,30,x+1,6,30,t('light'));
 }
 // Curved roof and rusted exposed ribs.
 const roof=[10,13,15,16,17,18,18,18,17,16,15,13,10];
 for(let z=4;z<=26;z++){
   const height=roof[Math.min(12,Math.round((z-4)*12/22))];
   const next=roof[Math.min(12,Math.round((z-3)*12/22))];
   for(let x=4;x<=40;x++){
     const rib=(x-4)%6===0;
     const hole=(x>=10&&x<=17&&z>=10&&z<=16)||(x>=32&&x<=37&&z>=20&&z<=24);
     if(!hole||rib&&z%4!==0)b(x,Math.min(height,next),z,x,Math.max(height,next),z,rib?(hole?rust:t('blue')):z%5===0?'cracked_deepslate_tiles':'deepslate_tiles');
   }
   for(let x of [4,40])if(height>10)b(x,10,z,x,height-1,z,z%4===0?rust:'light_blue_stained_glass');
 }
 b(4,9,4,40,9,5,'gray_terracotta');
 b(4,9,26,40,9,27,'gray_terracotta');
 for(let x of [7,11,32,36])b(x,1,7,x+1,3,18,t('rack'));
 for(let [x,z] of [[8,22],[12,26],[31,22],[36,25],[8,30],[35,29]]){
   b(x,1,z,x+2,1,z+1,'cobbled_deepslate');
   s(x+1,2,z,'cracked_stone_bricks');s(x+2,1,z+1,rust);
 }
 for(const cell of aisle)s(center+cell.x,1+cell.y,gate-cell.z,t(cell.block));
 b(19,1,gate,25,5,gate,ns+'scp_3008');
 for(let z=gate+1;z<=34;z++){
   for(let x=20;x<=24;x++)s(x,0,z,z%4===(gate+4)%4?t('arrow'):t('tile'));
   s(19,0,z,t('stripe'));s(25,0,z,t('stripe'));
 }
 // Parking lot, recessed curb, driveway, old planters and a damaged fence.
 b(5,-1,30,39,0,37,'gray_concrete');
 b(5,1,30,39,4,37,'air');
 for(let z=30;z<=38;z++)for(let x=19;x<=25;x++)s(x,0,z,z<=34?t(x===19||x===25?'stripe':z%4===(gate+4)%4?'arrow':'tile'):'gray_concrete');
 for(let x of [6,11,16,29,34,39])for(let z=32;z<=36;z++)if((x+z)%8!==0)s(x,0,z,'light_gray_concrete');
 for(let x of [6,16,29,39])s(x,0,37,'andesite');
 for(let [x,z] of [[8,35],[15,34],[28,35],[37,32]]){
   s(x,0,z,'cracked_deepslate_bricks');s(x+1,0,z-1,'cracked_deepslate_tiles');
   s(x,1,z,'short_grass');
 }
 for(let [x,z] of [[5,32],[17,36],[28,31],[39,35]]){
   b(x,1,z,x,3,z,scaffold);
   if(x===17||x===39)b(x-1,4,z,x+1,4,z,t('light'));
 }
 for(let [x,z] of [[2,25],[42,24],[3,36],[41,37]]){
   b(x-1,0,z-1,x+1,0,z+1,'coarse_dirt');
   s(x,0,z,'moss_block');s(x+1,1,z,'fern');s(x,1,z+1,'short_grass');
   if(z<30){
     b(x,1,z,x,4,z,'oak_log[axis=y]');
     b(x-1,3,z-1,x+1,5,z+1,'oak_leaves[persistent=true]');
   }else{
     s(x,1,z,'azalea');s(x-1,1,z,'oxeye_daisy');
   }
 }
 for(let x of [5,7,9,11,13,15,30,32,34,36,38])s(x,1,38,x%3===0?grate:'mossy_cobblestone_wall');
});
