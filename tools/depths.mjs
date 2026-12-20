// Floor coordinates refer to walking surfaces. The hatch and every landing stay outside locks.
export function depths(template,site,labs,ns){
 const base='light_gray_concrete', steel='gray_concrete', tile='polished_andesite', edge='polished_deepslate',hazard='factory_blocks:hazard',vent='factory_blocks:grate',frame='factory_blocks:large_plating',glass='tinted_glass',air='air';
 for(const [ordinal,[name,topic,col,kind,codes]] of labs.entries()){
  const mountain=name==='mountain',index=mountain?1:ordinal;
  site(name,-19,3);
  template(name,[31,mountain?41:26,31],(s,b,mob,loot)=>{
   const cam=ns+'camera_'+topic, station=ns+'station_'+topic;
   const sign=(x,y,z,face,code,text)=>s(x,y,z,'dark_oak_wall_sign[facing='+face+']',{id:'minecraft:sign',front_text:{messages:['SECTOR 17',code,'------------',text],color:'yellow',has_glowing_text:Buffer.of(1)}});
   const room=(x,z,X,Z,y)=>{
    b(x-1,y,z-1,X+1,y+5,Z+1,steel);
    b(x-1,y+2,z-1,X+1,y+4,Z+1,base);
    b(x,y+1,z,X,y+4,Z,air);
    b(x,y,z,X,y,Z,tile);
   };
   const passage=(x,z,X,Z,y)=>{
    b(x,y+1,z,X,y+4,Z,air);
    b(x,y,z,X,y,Z,tile);
   };
   const threshold=(x,z,y)=>{
    b(x,y+1,z,x,y+3,z+1,air);
    b(x,y,z,x,y,z+1,hazard);
    b(x,y+4,z,x,y+4,z+1,edge);
    for(let d of [-1,2])b(x,y+1,z+d,x,y+4,z+d,frame);
   };
   const leak=(x,y,z)=>{
    s(x,y+5,z,vent);s(x,y+4,z,'oak_leaves[persistent=true]');
    s(x,y+3,z,'cave_vines[berries=false]');s(x,y+1,z,ns+'spill');
    s(x,y,z,'mossy_stone_bricks');s(x,y,z+1,'cracked_stone_bricks');s(x+1,y,z,'mossy_stone_bricks');
   };
   // Service spine, archive, sterile work bays. Glazing faces the internal corridor only.
   b(0,0,0,30,17,30,steel);
   for(const y of [0,12]){
    room(14,2,16,28,y);
    for(const z of [3,8,13,18,23,27]){
      s(15,y+5,z,z===13?ns+'beacon':ns+'lamp');
      s(14,y+4,z,ns+'rib');s(16,y+4,z,ns+'rib');
    }
    for(const z of [2,21])s(14,y+4,z,cam);
    for(const z of [6,17])s(16,y+4,z,ns+'duct');
   }
   for(const [x,z,X,Z] of [[2,2,12,10],[2,12,12,19],[2,21,12,28],[18,2,28,9],[18,21,28,28]]) {
    room(x,z,X,Z,12);
    threshold(x===2?13:17,z+2,12);
    let mid=x+5;
    s(mid,17,z+3,ns+'lamp');
    b(x===2?13:17,14,z+5,x===2?13:17,15,z+6,glass);
    if(z===2 && x===2){
      for(const row of [3,7]){
       for(let i=3;i<9;i++)s(i,13,row,'mcwfurnitures:dark_oak_desk');
       s(6,14,row,station);s(4,13,row+1,'mcwfurnitures:dark_oak_chair[facing=north]');
       s(7,13,row+1,ns+'sheets');loot(8,14,row,'papers');
      }
    }else if(z===12){
      for(let i=3;i<10;i++)s(i,13,13,'mcwfurnitures:dark_oak_bookshelf[facing=south]');
      loot(4,14,13,'personnel');loot(8,14,13,'drawer');leak(2,12,17);
      s(5,13,15,ns+'sheets');loot(11,13,13,'drawer');s(11,14,13,ns+'locker');
    }else{
      b(x+1,13,z+1,X-1,13,z+1,'smooth_quartz');b(x+1,16,z+1,X-1,16,z+1,vent);
      for(const d of [1,3,7])s(x+d,14,z+1,'brewing_stand');
      s(x+5,14,z+1,station);loot(x+8,14,z+1,'bio');
      b(x+3,13,z+4,x+6,13,z+5,index===0?'smooth_quartz':index===1?'black_concrete':index===2?'polished_diorite':'gray_concrete');
      s(x+3,14,z+4,'water_cauldron[level=2]');s(x+5,14,z+4,'flower_pot');
      s(x+7,13,z+5,ns+'sheets');
    }
   }
   passage(9,8,10,14,12);
   passage(10,9,13,10,12);
   passage(17,9,20,10,12);
   passage(18,9,18,18,12);
   passage(17,16,18,17,12);
   // B2 runs east-west, with a large freight bay, a cage and a narrow plant room.
   room(2,3,12,26,6);room(14,13,27,17,6);
   room(15,2,27,10,6);room(15,20,28,28,6);
   passage(12,14,18,16,6);passage(15,9,16,21,6);
   b(14,6,14,16,6,16,vent);b(2,6,14,12,6,16,'rechiseled:andesite_brick_paving');
   for(const x of [4,8,12]){
     for(const z of [4,18]){
      for(let d=0;d<8;d++){
       if(!d||d===7)b(x,7,z+d,x,10,z+d,'iron_bars');
       else{
        for(let h of [7,9])s(x,h,z+d,'spruce_slab[type=top]');
        if(d%3)s(x,8,z+d,'barrel[facing=east]');
        if(d===3||d===5)loot(x,10,z+d,d===3?'common':'drawer');
       }
      }
     }
   }
   for(const x of [4,10,15,25])s(x,11,15,ns+'lamp');
   s(3,10,14,cam);s(14,10,13,cam);s(15,11,21,ns+'beacon');
   for(let z of [3,6,9]){b(20,7,z,26,9,z,frame);b(20,8,z,26,8,z,'factory_blocks:large_pipes');}
   b(16,7,24,27,10,24,'iron_bars');b(20,7,24,21,9,24,air);
   for(let x of [17,21,25]){loot(x,7,26,'common','chest');s(x,7,23,ns+'sheets');}
   leak(2,6,12);leak(26,6,21);loot(3,7,16,'personnel');s(16,7,4,station);
   // B3. Cells, one interlocked bulkhead and white transit chamber.
   for(const x of [2,18]){
    room(x,2,x+10,9,0);room(x,21,x+10,28,0);
    const wall=x===2?13:17;
    threshold(wall,4,0);threshold(wall,23,0);
    for(let k=0;k<2;k++)for(let h=1;h<=2;h++)s(wall,h,4+k,'iron_door[facing='+(x===2?'west':'east')+',hinge='+(k?'left':'right')+',half='+(h===1?'lower':'upper')+']');
    s(x===2?14:16,2,3,'lever[face=wall,facing='+(x===2?'east':'west')+']');
    if(x===2)b(13,2,7,13,3,8,glass);
    s(x+5,5,6,ns+'beacon');s(x+4,5,25,ns+'lamp');
   }
   sign(16,2,7,'west','SCP-096','НЕ СМОТРЕТЬ');
   sign(14,2,6,'east',['SCP-049','SCP-173','SCP-280','SCP-3008-2'][index],'ИЗОЛЯЦИЯ');
   mob(6,1,6,kind);mob(24,1,6,'echo');
   room(2,12,12,19,0);threshold(13,15,0);
   loot(4,1,18,'rare_'+topic,'chest');loot(9,1,18,'common');s(6,1,12,station);
   codes.split(' ').filter(id=>!['049','069','167','3008','280'].includes(id)).forEach((code,i)=>{
     let [x,z]=[[3,13],[9,13],[3,22],[8,22],[3,27],[8,27],[10,16]][i];
     let flat=code==='183'||code==='301';
     if(!flat)s(x,1,z,frame);s(x,flat?1:2,z,ns+'scp_'+code);
   });
   const shop=topic==='store';
   b(19,1,21,27,4,28,shop?'blue_concrete':'white_concrete');b(20,1,22,26,3,27,air);
   b(18,1,23,20,3,24,air);b(23,1,22,23,4,28,frame);b(23,1,23,23,3,24,air);
   b(24,1,23,24,3,24,ns+(shop?'scp_3008':'scp_167'));b(25,1,22,25,3,25,'black_concrete');
   s(22,4,24,ns+'lamp');sign(16,2,22,'west',shop?'SCP-3008':'SCP-167','ПРОХОД');
   for(const z of [9,11]){s(14,2,z,ns+'reader');s(16,4,z,ns+'beacon');}
   s(14,1,9,'yellow_concrete');sign(16,2,9,'west','EXIT / B3','ПКМ • ВЫХОД');
   b(14,1,10,16,3,10,ns+'seal');b(14,4,10,16,4,10,frame);b(14,0,10,16,0,10,hazard);
   // Two independent 3-wide stair flights. Passage on the west connects all landings.
   for(const y of [0,6]){
     passage(17,10,22,11,y);
     passage(17,18,22,19,y+6);
     for(let i=0;i<6;i++){
      let z=12+i;
      b(19,y+1+i,z,21,y+5+i,z,air);
      b(19,y+1+i,z,21,y+1+i,z,'polished_andesite_stairs[facing=south]');
     }
     s(22,y+3,11,ns+'beacon');
   }
   passage(15,10,18,11,6);passage(15,11,16,18,6);passage(15,18,18,19,6);
   // Cable runs stop at the collapsed vent, damp stays under the fault.
   b(13,15,15,13,16,16,'tinted_glass');
   b(13,13,15,13,13,16,frame);
   b(13,14,15,13,14,16,glass);
   b(13,13,18,13,16,18,frame);
   s(13,14,18,hazard);
   b(13,12,17,14,12,18,'cracked_stone_bricks');
   b(15,17,16,15,17,17,vent);
   s(16,16,16,'oak_leaves[persistent=true]');
   s(16,15,16,'cave_vines[berries=false]');
   s(16,13,16,ns+'spill');
   s(16,12,16,'mossy_stone_bricks');s(16,12,17,'mossy_stone_bricks');
   s(16,13,18,ns+'sheets');s(16,16,20,cam);
   s(13,15,23,ns+'duct');s(14,16,22,'oak_leaves[persistent=true]');
   s(14,15,22,'cave_vines[berries=false]');
   s(14,13,21,'moss_carpet');
   for(const z of [8,12,20,27])for(const x of [13,17]){
     b(x,1,z,x,4,z,frame);s(x,1,z,hazard);
   }
   for(let z=12;z<=19;z++)s(15,0,z,vent);
   for(const x of [4,9,24])s(x,11,16,ns+'duct');
   if(index===1){b(2,7,5,3,9,8,'iron_bars');b(2,7,12,3,8,12,'mossy_cobblestone');}
   if(index===2){b(19,13,25,20,16,25,'factory_blocks:large_pipes');b(18,15,8,18,16,8,'amethyst_block');}
   if(index===3)for(let x of [4,7,10])for(let z of [22,26])loot(x,13,z,'common');
   // Surface bunker and daylight spilling down the entry stair.
   b(11,18,2,19,23,12,steel);
   b(12,19,2,18,22,11,air);
   for(let i=0;i<6;i++){
     b(14,18-i,5+i,16,22-i,5+i,air);
     b(14,18-i,5+i,16,18-i,5+i,'polished_andesite_stairs[facing=north]');
   }
   b(14,17,11,16,24,11,air);
   b(14,19,0,16,22,2,air);b(14,18,0,16,18,2,edge);
   for(let x of [11,19])b(x,24,2,x,24,12,'mcwroofs:gray_concrete_roof[facing='+(x===11?'east':'west')+']');
   b(12,23,2,18,23,2,frame);b(14,18,2,16,18,2,hazard);
   b(12,24,3,18,24,9,'gray_concrete');
   // Open, stepped cut through the slope in front of the checkpoint.
   b(13,19,0,17,25,1,air);
   for(let x of [11,19]){
     b(x,19,0,x,22,2,frame);s(x,20,1,hazard);
   }
   b(13,19,2,13,22,3,edge);b(17,19,2,17,22,3,edge);
   b(14,22,2,16,22,2,frame);
   s(17,20,2,hazard);s(13,20,2,hazard);
   s(16,16,11,'oak_leaves[persistent=true]');
   s(16,15,11,'cave_vines[berries=false]');
   s(16,14,11,'cave_vines[berries=false]');
   b(14,21,6,16,25,7,air);
   s(16,21,6,'oak_leaves[persistent=true]');s(16,20,6,'cave_vines[berries=false]');
   s(14,22,3,cam);
   loot(12,19,4,'supply');s(13,19,4,ns+'sheets');
   s(13,13,12,ns+'grid');s(13,14,12,ns+'beacon');
   loot(14,13,13,'supply');s(16,13,11,ns+'sheets');
   sign(14,14,17,'east','B1  /  ARCHIVE','↓ B2');
   sign(14,2,14,'east','B3  /  GATE','LEVEL 3');
   s(14,16,11,'oak_leaves[persistent=true]');s(14,15,11,'cave_vines[berries=false]');
   b(13,13,11,13,24,11,frame);b(14,13,11,14,24,11,'ladder[facing=east]');
   // A narrow rescue shaft opens over the ridge even when the frontal cut is buried.
   if(mountain){
    b(13,19,9,17,40,12,air);
    for(let i=0;i<5;i++){
      b(10-i,18,0,10-i,22-i,8-i,'tuff');
      b(20+i,18,0,20+i,22-i,8-i,'tuff');
    }
    b(12,18,9,12,36,9,frame);
    b(13,18,9,13,36,9,'ladder[facing=east]');
    b(13,17,9,14,17,9,edge);b(14,18,9,14,21,9,air);
    s(12,37,9,'redstone_torch');
   }
  });
 }
}
