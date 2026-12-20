// Read the subset of 1.12 structure NBT used by Lockdown without loading legacy classes.
import fs from 'node:fs';
import {gunzipSync,gzipSync} from 'node:zlib';
export function readStructure(file){
  const raw=fs.readFileSync(file), b=raw[0]===31?gunzipSync(raw):raw;
  let i=0;
  function num(size){const n=b.readIntBE(i,size); i+=size;return n}
  function str(){const n=num(2);i+=n;return b.toString('utf8',i-n,i)}
  function val(t){
    switch(t){
      case 1:return num(1);
      case 2:return num(2);
      case 3:return num(4);
      case 4:i+=8;return b.readBigInt64BE(i-8);
      case 5:i+=4;return b.readFloatBE(i-4);
      case 6:i+=8;return b.readDoubleBE(i-8);
      case 7:case 11:case 12:{const n=num(4);i+=n*({7:1,11:4,12:8}[t]);return null}
      case 8:return str();
      case 9:{const type=num(1);return Array.from({length:num(4)},()=>val(type))}
      case 10:{const v=Object.create(null);for(let t;t=num(1);)v[str()]=val(t);return v}
      default:throw Error('NBT '+t+' at '+i+' in '+file);
    }
  }
  const type=num(1);str();return val(type);
}
const num=(v,n)=>{const b=Buffer.alloc(n);b.writeIntBE(v,0,n);return b};
const str=v=>Buffer.concat([num(Buffer.byteLength(v),2),Buffer.from(v)]);
const byte=v=>Buffer.of(+v);
export function double(n){const b=Buffer.alloc(8);b.writeDoubleBE(n);return b}
function tag(v){
  if(typeof v==='string')return [8,str(v)];
  if(typeof v==='number')return [3,num(v,4)];
  if(Buffer.isBuffer(v))return [v.length===8?6:1,v];
  if(Array.isArray(v))return [9,Buffer.concat([byte(v.length?tag(v[0])[0]:0),num(v.length,4),...v.map(w=>tag(w)[1])])];
  return [10,Buffer.concat([...Object.entries(v).flatMap(([k,w])=>{const [i,b]=tag(w);return [byte(i),str(k),b]}),byte(0)])];
}
export function encode(v){return gzipSync(Buffer.concat([byte(10),str(''),tag(v)[1]]))}
