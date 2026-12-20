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
write(d+'worldgen/structure/storefront',{type:'minecraft:jigsaw',biomes:'#scpsurvival:sites',step:'surface_structures',spawn_overrides:{},terrain_adaptation:'beard_thin',start_pool:name,size:1,start_height:{absolute:-1},project_start_to_heightmap:'WORLD_SURFACE_WG',max_distance_from_center:80,use_expansion_hack:false});
write(d+'worldgen/structure_set/storefront',{structures:[{structure:name,weight:1}],placement:{type:'minecraft:random_spread',spacing:23,separation:9,salt:3008002}});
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
write('src/main/resources/lockdown/aisle',aisle);
template('storefront',[35,14,26],(s,b)=>{
 const t=k=>ns+'store_'+k;
 b(0,0,0,34,0,25,'gray_concrete');b(0,1,0,34,13,25,'air');
 b(1,0,1,33,0,17,t('tile'));b(1,1,1,33,12,17,t('blue'));b(2,1,2,32,10,16,'air');
 b(2,11,2,32,11,16,t('ceiling'));
 for(let x of [4,10,16,22,28])for(let z of [4,10])b(x,10,z,x+2,10,z+3,t('light'));
 for(let x of [2,8,12,22,26,32])b(x,1,18,x,6,18,t('column'));
 for(let x of [3,9,23,27])b(x,1,17,x+4,4,17,t('glass'));
 b(11,1,13,23,5,16,t('blue'));b(14,1,13,20,5,17,'air');
 b(12,1,2,22,9,15,'air');
 for(const cell of aisle)s(17+cell.x,1+cell.y,14-cell.z,t(cell.block));
 b(14,1,14,20,5,14,ns+'scp_3008');
 for(let x of [13,21])b(x,1,15,x,5,21,t('column'));
 b(10,6,17,24,6,22,t('stripe'));b(14,6,16,20,6,20,t('light'));
 for(let x of [14,20])b(x,0,15,x,0,25,t('stripe'));
 for(let x=15;x<=19;x++)for(let z=15;z<=25;z++)s(x,0,z,z%3===0?t('arrow'):t('tile'));
 for(let x of [2,6,10,24,28,32])b(x,0,20,x,0,25,'white_concrete');
 for(let x of [2,32]){b(x,1,23,x,4,23,t('beam'));b(x-1,5,23,x+1,5,23,t('light'))}
 for(let i=0;i<4;i++){
   let shape=['111','101','101','101','111'];
   if(i===0)shape=['111','001','111','001','111'];
   if(i===3)shape[2]='111';
   shape.forEach((row,j)=>[...row].forEach((v,k)=>{if(v==='1')s(10+i*4+k,12-j,18,t('stripe'))}));
 }
 for(let x of [4,8,24,28])b(x,1,3,x+1,4,10,t('boxes'));
});
