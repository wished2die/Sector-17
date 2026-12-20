import fs from 'node:fs';
import {deflateSync, crc32} from 'node:zlib';

const output = new URL('../src/main/resources/assets/scpsurvival/textures/gui/night/', import.meta.url);
fs.mkdirSync(output, {recursive:true});

function writePng(name,width,height,rgba,target=output) {
    const header = Buffer.alloc(13);
    header.writeUInt32BE(width,0);
    header.writeUInt32BE(height,4);
    header[8]=8;
    header[9]=6;
    const stride=width*4;
    const rows=Buffer.alloc((stride+1)*height);
    for(let y=0;y<height;y++) rgba.copy(rows,y*(stride+1)+1,y*stride,(y+1)*stride);
    function chunk(type,data) {
        const payload=Buffer.concat([Buffer.from(type),data]);
        const out=Buffer.alloc(payload.length+8);
        out.writeUInt32BE(data.length,0);
        payload.copy(out,4);
        out.writeUInt32BE(crc32(payload),out.length-4);
        return out;
    }
    fs.writeFileSync(new URL(name+'.png',target),Buffer.concat([
        Buffer.from('89504e470d0a1a0a','hex'),chunk('IHDR',header),chunk('IDAT',deflateSync(rows)),chunk('IEND',Buffer.alloc(0))
    ]));
}

const hash=(x,y,z=0)=> {
    const n=Math.sin(127.1*x+311.7*y+74.7*z)*43758.5453;
    return n-Math.floor(n);
};
const smooth=t=>t*t*(3-2*t);
const mix=(a,b,t)=>a+(b-a)*t;
function noise(x,y) {
    const i=Math.floor(x),j=Math.floor(y),u=smooth(x-i),v=smooth(y-j);
    return mix(mix(hash(i,j),hash(i+1,j),u),mix(hash(i,j+1),hash(i+1,j+1),u),v);
}
function texture(name,w,h,alpha) {
    const rgba=Buffer.alloc(w*h*4,255);
    for(let y=0;y<h;y++)for(let x=0;x<w;x++){
        rgba[(y*w+x)*4+3]=Math.round(255*Math.max(0,Math.min(1,alpha((x+.5)/w,(y+.5)/h))));
    }
    writePng(name,w,h,rgba);
}

texture('mist',512,128,(x,y)=>{
    const envelope=Math.pow(Math.sin(Math.PI*x),1.6)*Math.pow(Math.sin(Math.PI*y),2.8);
    const billows=.56*noise(x*7,y*2.7)+.30*noise(x*19,y*7)+.14*noise(x*39,y*14);
    return envelope*Math.max(0,billows-.19);
});
texture('glow',128,128,(x,y)=>{
    const radius=Math.hypot(x-.5,y-.5)*2;
    return Math.max(0,Math.exp(-5.3*radius*radius)-Math.exp(-5.3));
});

// Orthographic render of a spruce built out of independent 3D cubes.
// The trunk is anchored at the ground. Higher vertices deflect farther under wind.
const tree=[];
function block(x,y,z,side,wood) {tree.push({x,y,z,side,wood});}
for(let y=0;y<20;y++) block(0,y*.5,0,.52,true);
for(let tier=0;tier<7;tier++){
    const y=3.0+tier*.97;
    const radius=4-Math.floor(tier*.52);
    for(let x=-radius;x<=radius;x++)for(let z=-radius;z<=radius;z++){
        const distance=Math.hypot(x,z);
        if(distance>radius+.22 || (distance>radius*.55&&hash(x,z,tier)>.71) || (x===0&&z===0))continue;
        block(x*.56,y+hash(z,x,tier)*.22,z*.56,.57,false);
        if(distance<radius*.54&&hash(x,tier,z)>.26)block(x*.52,y+.48,z*.52,.55,false);
    }
}
for(let y=19;y<=21;y++)block(0,y*.5,0,.53,false);

const frameW=112,frameH=144,columns=12,rows=6;
const atlasW=frameW*columns,atlasH=frameH*rows;
const atlas=Buffer.alloc(atlasW*atlasH*4);
const sides=[
    [[0,2,6,4],.70],[[1,5,7,3],.90],[[0,4,5,1],.54],
    [[2,3,7,6],1.22],[[0,1,3,2],.70],[[4,6,7,5],.98]
];
function renderFrame(frame) {
    const offsets=[(frame%columns)*frameW,Math.floor(frame/columns)*frameH];
    const depth=new Float32Array(frameW*frameH).fill(Infinity);
    const phase=2*Math.PI*frame/(columns*rows);
    function project(x,y,z) {
        const lean=Math.max(0,y/10.5)**2;
        x+=lean*(.49*Math.sin(phase)+.12*Math.sin(2*phase-.7));
        z+=lean*.21*Math.sin(phase+.9);
        const horizontal=x*.835-z*.55;
        const forward=x*.55+z*.835;
        return [56+horizontal*10.4,136-y*11.4+forward*3.1,-forward-y*.26];
    }
    function triangle(a,b,c,rgb) {
        const [ax,ay,az]=a,[bx,by,bz]=b,[cx,cy,cz]=c;
        const area=(bx-ax)*(cy-ay)-(by-ay)*(cx-ax);
        if(Math.abs(area)<.00001)return;
        for(let y=Math.max(1,Math.floor(Math.min(ay,by,cy)));y<Math.min(frameH-1,Math.ceil(Math.max(ay,by,cy)));y++){
            for(let x=Math.max(1,Math.floor(Math.min(ax,bx,cx)));x<Math.min(frameW-1,Math.ceil(Math.max(ax,bx,cx)));x++){
                const px=x+.5-ax,py=y+.5-ay;
                const u=(px*(cy-ay)-py*(cx-ax))/area;
                const v=((bx-ax)*py-(by-ay)*px)/area;
                if(u<0||v<0||u+v>1)continue;
                const z=az+(bz-az)*u+(cz-az)*v;
                const i=y*frameW+x;
                if(z>=depth[i])continue;
                depth[i]=z;
                const index=((y+offsets[1])*atlasW+x+offsets[0])*4;
                const grain=.82+.29*hash(Math.floor(x/2),Math.floor(y/2));
                for(let channel=0;channel<3;channel++)atlas[index+channel]=Math.round(rgb[channel]*grain);
                atlas[index+3]=255;
            }
        }
    }
    for(const {x,y,z,side,wood} of tree){
        const points=Array.from({length:8},(_,i)=>project(x+(i&1?side/2:-side/2),
            y+(i&2?side:0),z+(i&4?side/2:-side/2)));
        const tone=.74+.48*hash(x*5,y*5,z*5);
        for(const [[a,b,c,d],light] of sides){
            const color=(wood?[25,28,30]:[21,39,42]).map(channel=>channel*light*tone);
            triangle(points[a],points[b],points[c],color);
            triangle(points[a],points[c],points[d],color);
        }
    }
}
for(let frame=0;frame<columns*rows;frame++)renderFrame(frame);
writePng('spruce',atlasW,atlasH,atlas);
const widgetOutput=new URL('../src/main/resources/assets/minecraft/textures/gui/sprites/widget/',import.meta.url);
fs.mkdirSync(widgetOutput,{recursive:true});
for(const [name,fill,edge,accent] of [
    ['button',[21,31,42],[56,72,84],[107,127,137]],
    ['button_highlighted',[62,73,78],[150,157,150],[208,163,99]],
    ['button_disabled',[20,26,34],[40,48,54],[65,74,79]]
]){
    const width=200,height=20;
    const rgba=Buffer.alloc(width*height*4,255);
    for(let y=0;y<height;y++)for(let x=0;x<width;x++){
        const rgb=x===1&&y>=2&&y<=17?accent:(x===0||x===width-1||y===0||y===height-1)?edge:fill;
        rgba.set(rgb,(y*width+x)*4);
    }
    writePng(name,width,height,rgba,widgetOutput);
    fs.writeFileSync(new URL(name+'.png.mcmeta',widgetOutput),JSON.stringify({gui:{scaling:{
        type:'nine_slice',width,height,border:3
    }}},null,2)+'\n');
}
