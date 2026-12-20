import fs from 'node:fs';
for(const id of ['bio','optic','phase','store','empty']){
 const elements=[];
 function box(from,to,tex,tilt=false){
   const faces=Object.fromEntries(['up','down','north','south','east','west'].map(k=>[k,{texture:'#'+tex,uv:[0,0,16,16]}]));
   elements.push({from,to,faces,...(tilt?{rotation:{origin:[8,8,8],axis:'x',angle:22.5}}:{})});
 }
 box([4,15,5],[12,16,11],'dark');
 box([6,11,7],[10,15,9],'shell');
 box([5,10,6],[11,12,10],'dark');
 box([4,5,1],[12,11,13],'shell',true);
 box([3.5,11,0],[12.5,12,15],'shell',true);
 box([4.3,5.3,13],[11.7,10.7,13.4],'rim',true);
 box([5.6,5.6,13.4],[10.4,10.4,14.4],'dark',true);
 box([6.7,6.7,14.4],[9.3,9.3,14.7],'lens',true);
 box([10.3,9.3,13.4],[11,10,13.7],id==='empty'?'rim':'led',true);
 for(let k=0;k<4;k++)box([3.9,7,2+k],[12.1,9,2.4+k],'rim',true);
 box([7,9,.5],[8,15,1.3],'rim');
 box([7,14,1],[8,15,7],'rim');
 const textures={shell:'minecraft:block/iron_block',rim:'minecraft:block/gray_concrete',dark:'minecraft:block/black_concrete',lens:'minecraft:block/blue_ice',led:'minecraft:block/redstone_block',particle:'minecraft:block/iron_block'};
 fs.writeFileSync('src/main/resources/assets/scpsurvival/models/block/camera_'+id+'.json',JSON.stringify({parent:'minecraft:block/block',textures,elements},null,2)+'\n');
}
