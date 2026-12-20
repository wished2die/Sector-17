import {depths} from './depths.mjs';
import fs from 'node:fs';
const labs=Function('return '+fs.readFileSync('tools/world.mjs','utf8').match(/const labs=(\[[\s\S]*?\]);/)[1])();
labs.push(["mountain",...labs[1].slice(1)]);
depths((name,size,build)=>{
 const m=new Map(),put=(x,y,z,id)=>m.set([x,y,z].join(),id);
 function box(x,y,z,X,Y,Z,id){for(;x<=X;x++)for(let j=y;j<=Y;j++)for(let k=z;k<=Z;k++)put(x,j,k,id)}
 build(put,box,()=>{},(x,y,z)=>put(x,y,z,'barrel'));
 const get=(x,y,z)=>m.get([x,y,z].join())??'air';
 const clear=(x,y,z)=>/^(air|scpsurvival:(spill|sheets)|dark_oak_wall_sign|lever|cave_vines)/.test(get(x,y,z));
 const space=(x,y,z)=>clear(x,y,z)&&clear(x,y+1,z);
 const nodes=new Set(),q=[[15,19,2]];
 for(let k=0;k<q.length;k++){
   let [x,y,z]=q[k];if(nodes.has(q[k].join()))continue;nodes.add(q[k].join());
   for(let [i,j] of [[1,0],[-1,0],[0,1],[0,-1]])for(let dy of [-1,0,1]){
     let a=x+i,b=y+dy,c=z+j;
     if(a<1||c<1||a>29||c>29||!space(a,b,c)||clear(a,b-1,c))continue;
     if(dy && (!space(a,Math.max(y,b),c)||!space(x,Math.max(y,b),z)))continue;
     if(dy && !get(dy>0?a:x,Math.max(b,y)-1,dy>0?c:z).includes('stairs'))continue;
     q.push([a,b,c]);
   }
 }
 for(const p of [[15,13,11],[14,13,12],[6,13,5],[15,7,15],[6,7,15],[15,1,13],[15,1,11],[15,1,23],[21,1,23]]){
   if(!nodes.has(p.join())){console.error(name,'unreachable',p,'walkable',nodes.size,[19,13,7,1].map(y=>[y,[...nodes].filter(k=>+k.split(',')[1]===y).length]));process.exitCode=1;break}
 }
 console.log(name,nodes.size);
},()=>{},labs,'scpsurvival:');
