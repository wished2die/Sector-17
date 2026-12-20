import fs from 'node:fs';
import {art} from './store-utils.mjs';
const root='src/main/resources/',dir=root+'lockdown/custom/';
fs.mkdirSync(dir,{recursive:true});
const ink=0x1c1d28, rust=0x732f34, linen=0xd4c9ad,steel=0x62707a, bone=0xe6e1d3;
const tint=(c,n)=>[0,8,16].reduce((a,s)=>a+(Math.max(0,Math.min(255,((c>>s)&255)+n))<<s),0);
function model(name,make){
  const parts=[];let u=0,v=0,row=0;
  art('entity/sector_'+name,r=>{
    function part(key,parent,pivot,box,c,rot=[0,0,0],finish){
      const [x,y,z,w,h,d]=box;
      if(u+2*(w+d)>128){u=0;v+=row+1;row=0}
      if(v+d+h>128)throw Error(name);
      const face=(x,y,w,h,light)=>{
        for(let i=0;i<w;i++)for(let j=0;j<h;j++){
          let grain=Math.sin((i+x)*33+(j+y)*67)*7;
          r(x+i,y+j,1,1,tint(c,Math.round(light+grain-(j===h-1?17:0)+(j===0?8:0))));
        }
      };
      face(u+d,v,w,d,12);face(u+d+w,v,w,d,-28);face(u,v+d,d,h,-12);face(u+d,v+d,w,h,0);
      face(u+d+w,v+d,d,h,-9);face(u+2*d+w,v+d,w,h,-5);
      if(finish)finish((x,y,a,b,color)=>r(u+d+x,v+d+y,a,b,color));
      parts.push({key,parent,pivot,rot,box:[...box,0],u,v,mirror:false});
      u+=2*(w+d)+1;row=Math.max(row,h+d);
    }
    make(part);
  },128);
  fs.writeFileSync(dir+name+'.json',JSON.stringify({tex:[128,128],parts})+'\n');
}
for(const name of ['employee','plague_zombie','scp020zombie','old_man','old_man_d'])model(name,p=>{
  const staff=name==='employee',old=name.startsWith('old_man'),mold=name==='scp020zombie',dark=name==='old_man_d';
  const skin=staff?0xe9c9ae:old?(dark?0x271f2b:0x493a36):mold?0x81937a:0xb6aba1;
  const coat=staff?0xf9c632:old?0x392f2f:mold?0x47604d:0x597980;
  const pants=staff?0x214783:old?0x31282a:0x343a42;
  const hip=staff?8:12;
  p('torso','',[0,hip,0],[-4,staff?-14:-11,-2.5,8,staff?14:11,5],coat,[staff?.03:.18,0,0],r=>{
    if(staff){
      for(let x=0;x<8;x+=2)r(x,0,1,12,0xffdb51);
      r(3,0,2,2,0x1a4383);r(0,12,8,2,0x204582);r(3,12,2,1,steel);
    }else{
      r(3,0,1,11,ink);
      for(let y=1;y<11;y+=2)r(4,y,1,1,linen);
      for(let y=0;y<7;y++)r(y,3+Math.floor(y/2),1,2,mold?0xb7c94d:rust);
    }
  });
  p('neck','torso',[0,staff?-14:-11,0],[-2,-2,-2,4,3,4],skin);
  p('head','neck',[0,-1,old?-2:-.6],[-3.5,-7,-3.5,7,7,7],skin,[0,0,staff?0:-.16],r=>{
    if(staff){r(0,0,7,1,0xd7b394);r(0,1,1,4,0xe2bea2);return}
    r(0,0,7,1,ink);r(1,2,2,2,ink);r(4,2,2,2,ink);
    r(1,3,1,1,mold?0xe7ee75:bone);r(5,3,1,1,old?bone:rust);r(3,4,1,1,ink);
    r(1,5,5,2,old?ink:rust);r(2,5,3,1,linen);r(5,4,1,2,rust);
  });
  if(staff){
    p('badge','torso',[2,-10,-2.5],[-1.5,0,-.55,3,2,1],white(),[0,0,-.06],r=>{r(0,0,3,1,0x194783);r(1,1,1,1,ink)});
    p('collar','torso',[0,-14,0],[-3,-.6,-3,6,1,6],pants);
  }else{
    p('jaw','head',[0,-1,-1],[-3,0,-2.5,6,2,4],old?ink:rust,[.11,0,0],r=>r(1,0,4,1,linen));
    if(old){
      for(let i=0;i<5;i++)p('drip'+i,'torso',[-3+i*1.5,-1,1],[-.5,0,0,1,2+i%3,1],ink);
      if(dark)for(let i=0;i<3;i++)p('spike'+i,'torso',[-3+i*3,-8,2],[0,-3,0,1,5,1],0x746358,[.8,0,0]);
    }else if(mold){
      for(let i=0;i<6;i++)p('fungus'+i,'head',[i-3,-6+i%3,1],[-1,-2,0,3,3,3],i%2?0xaaba68:0x4a6352,[0,0,i*.8]);
    }else{
      p('wrap','head',[0,-5,0],[-4,-1,-4,8,2,8],linen,[0,0,.14],r=>r(4,0,2,2,rust));
      p('strap','torso',[0,-6,0],[-4.5,0,-3,9,2,6],0x653d30,[0,0,-.24],r=>r(3,0,2,2,steel));
      p('tag','torso',[2,-10,-2],[-1,0,-1,3,3,1],linen,[0,0,.18],r=>{r(0,1,3,1,rust);r(1,0,1,3,rust)});
    }
  }
  for(const s of [-1,1]){
    let side=s<0?'R':'L',len=staff?8:6;
    p('thigh'+side,'',[s*2,hip,0],[-1.9,0,-2,4,len,4],pants);
    p('shin'+side,'thigh'+side,[0,len,0],[-1.9,0,-2,4,len-1,4],pants);
    p('shoe'+side,'shin'+side,[0,len-1,0],[-1.9,-1,-3,4,2,5],ink);
    p('arm'+side,'torso',[s*5.5,staff?-12:-9,0],[-1.5,-1.5,-2,3,staff?8:7,4],coat,[0,0,-s*.08]);
    p('forearm'+side,'arm'+side,[0,staff?6:5,0],[-1.5,0,-1.5,3,staff?9:old?8:6,3],skin);
    p('hand'+side,'forearm'+side,[0,staff?9:old?8:6,0],[-1.5,-.4,-1.5,3,3,3],staff?skin:old?ink:rust);
    for(let i=0;i<3;i++)p('finger'+side+i,'hand'+side,[i-1,2.4,-.7],[-.45,0,-.6,1,old?3:2,1],staff?skin:old?ink:skin,[-.3,0,(1-i)*.12]);
    if(!old&&!staff)p('band'+side,'forearm'+side,[0,3,0],[-2,0,-2,4,2,4],mold?0x9ca44d:linen);
  }
});
function white(){return 0xfaf9ee}
model('omnivorous_rabbit',p=>{
 p('body','',[0,21,0],[-3,-3,-4,6,5,9],bone,[0,0,0],r=>r(0,0,3,3,ink));
 p('head','body',[0,-1,-3],[-2.5,-4,-4,5,5,5],bone,[0,0,0],r=>{r(0,0,2,3,ink);r(1,2,1,1,0xf4513a);r(3,2,1,1,ink);r(2,3,1,1,0xc17b77)});
 p('tail','body',[0,-1,4],[-1,-1,0,2,2,2],bone);
 for(let i of [-1,1]){
   p('ear'+i,'head',[i*1.5,-4,-1],[-1,-5,-.5,2,5,1],i<0?ink:bone,[.3,0,i*.22]);
   p('leg'+i,'body',[i*2,0,2],[-1.5,-1,-2,3,4,4],i<0?ink:bone);
   p('paw'+i,'body',[i*1.6,1,-3],[-1,0,-2,2,2,3],bone);
 }
});
model('swarm',p=>{
 for(let i=0;i<7;i++){
   const a=i*2.4;
   p('beetle'+i,'',[Math.sin(a)*4,21-i*1.6,Math.cos(a)*4],[-1,-1,-2,2,2,4],i%2?0x443642:ink,[.15,a,0],r=>r(0,0,2,1,0xff622b));
   for(let s of [-1,1])p('wing'+i+'_'+s,'beetle'+i,[s,0,0],[s<0?-3:0,-.5,-1,3,1,2],0x958465);
 }
});
