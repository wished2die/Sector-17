import fs from 'node:fs';
import {deflateSync,crc32} from 'node:zlib';
const root='src/main/resources/assets/scpsurvival/', ns='scpsurvival:';
function save(path,data){
  fs.mkdirSync(root+path.slice(0,path.lastIndexOf('/')),{recursive:true});
  fs.writeFileSync(root+path,data);
}
function u32(n){let b=Buffer.alloc(4);b.writeUInt32BE(n);return b}
function chunk(t,d){
  const payload=Buffer.concat([Buffer.from(t),d]);
  return Buffer.concat([u32(d.length),payload,u32(crc32(payload))]);
}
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
import {gzipSync} from 'node:zlib';
const dataRoot='src/main/resources/data/scpsurvival/';
function writeData(path,data){
  fs.mkdirSync(dataRoot+path.slice(0,path.lastIndexOf('/')),{recursive:true});
  fs.writeFileSync(dataRoot+path,data);
}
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
  writeData('structure/'+name+'.nbt',gzipSync(Buffer.concat([Buffer.of(10,0,0),tag(object)[1]])));
  console.log(name,blocks.size,entities.length);
}
export {art,template};
