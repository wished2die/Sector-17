package dev.sector17;

import java.util.Set;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;
import static dev.sector17.Profile.*;
import static dev.sector17.Lockdown.*;

final class LockdownRooms {
    static final String[] CHAMBERS_106={
        "cb_labirynth","cb_lootbox1","cb_loot_corridor1","lootbox1","lootbox2","lootbox3","lootbox4","lootbox5",
        "lootbox_dark1","lootbox_gs1","lootbox_gs2","lootbox_rt1","lootbox_rt2","lootbox_rt3","unibox2","unibox_dark",
        "unibox_rt1","unibox_rt2","unibox_rt3","unibox_rt4","unibox_stairs"
    };
    static final ResourceKey<Level> POCKET=ResourceKey.create(Registries.DIMENSION,Sector.id("pocket"));
    static StructureTemplate template(ServerLevel l,String number){
        return l.getStructureManager().get(Sector.id("lockdown/"+number)).orElse(null);
    }
    static final com.google.gson.JsonObject ROTATIONS=Lockdown.read("rotations",com.google.gson.JsonObject.class);
    static boolean build(ServerPlayer p,BlockPos at,String number){
        return build(p,at,number,false,false);
    }
    static void marker(ServerLevel l,BlockPos at,String id){
        if(!l.isEmptyBlock(at))return;
        var block=tile(id);
        l.setBlock(at,block.defaultBlockState(),2);
        l.scheduleTick(at.immutable(),block,300);
    }
    static boolean build(ServerPlayer p,BlockPos at,String number,boolean oriented,boolean preview){
        var l=p.level();
        var room=template(l,number);
        if(room==null&&!Set.of("524","087","1437").contains(number))return false;
        Vec3i size=room!=null?room.getSize():new Vec3i(9,number.equals("087")?23:6,9);
        var settings=new StructurePlaceSettings().setKnownShape(true);
        var anchor=at;
        if(oriented){
            var dir=p.getDirection();
            var rotation=switch(dir){
                case NORTH -> net.minecraft.world.level.block.Rotation.CLOCKWISE_90;
                case SOUTH -> net.minecraft.world.level.block.Rotation.COUNTERCLOCKWISE_90;
                case EAST -> net.minecraft.world.level.block.Rotation.CLOCKWISE_180;
                default -> net.minecraft.world.level.block.Rotation.NONE;
            };
            if(room!=null){
                if(ROTATIONS.has(number))rotation=rotation.getRotated(net.minecraft.world.level.block.Rotation.valueOf(ROTATIONS.get(number).getAsString()));
                settings.setRotation(rotation);size=room.getSize(rotation);
            }
            int x=size.getX(),z=size.getZ();
            at=anchor.offset(dir==Direction.EAST?1:dir==Direction.WEST?-x:-x/2,0,
                             dir==Direction.SOUTH?1:dir==Direction.NORTH?-z:-z/2);
        }
        var origin=room==null?at:room.getZeroPositionWithTransform(at,net.minecraft.world.level.block.Mirror.NONE,settings.getRotation());
        var end=at.offset(size.getX()-1,size.getY()-1,size.getZ()-1);
        if(!l.isInWorldBounds(at)||!l.isInWorldBounds(end)||!l.getWorldBorder().isWithinBounds(at)||!l.getWorldBorder().isWithinBounds(end)){
            tip(p,"Камера выходит за границы мира");return false;
        }
        for(var b:BlockPos.betweenClosed(at,end)){
            if(!l.getBlockState(b).canBeReplaced()||l.getBlockEntity(b)!=null||!l.mayInteract(p,b)||p.getBoundingBox().intersects(new net.minecraft.world.phys.AABB(b))){
                tip(p,"Нужно свободное место · "+size.getX()+" × "+size.getZ()+" · высота "+size.getY());return false;
            }
        }
        if(!l.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,new net.minecraft.world.phys.AABB(at.getX(),at.getY(),at.getZ(),end.getX()+1,end.getY()+1,end.getZ()+1)).isEmpty()){
            tip(p,"Зона строительства занята");return false;
        }
        if(preview){
            var special=new java.util.HashMap<BlockPos,String>();
            if(room!=null)for(var key:DATA.blocks()){
                boolean door=DOORS.contains(key);
                if(door||tile(key) instanceof net.minecraft.world.level.block.EntityBlock)
                    for(var b:room.filterBlocks(origin,settings,tile(key)))special.put(b.pos(),door?"door_preview":"green_preview2");
            }
            for(var b:BlockPos.betweenClosed(at,end)){
                int edges=(b.getX()==at.getX()||b.getX()==end.getX()?1:0)+(b.getY()==at.getY()||b.getY()==end.getY()?1:0)+(b.getZ()==at.getZ()||b.getZ()==end.getZ()?1:0);
                if(special.containsKey(b))marker(l,b,special.get(b));
                else if(edges>=2)marker(l,b,"preview_block");
            }
            if(l.mayInteract(p,anchor))marker(l,anchor,"green_preview");
            return true;
        }
        if(room!=null){
            if(!room.placeInWorld(l,origin,origin,settings,l.random,2))return false;
        }else annex(l,at,number,size.getY());
        learn(p,"ld_"+number,20);
        say(p,"SCP-"+number+" · камера развёрнута");
        return true;
    }
    static void annex(ServerLevel l,BlockPos origin,String number,int height){
        for(int x=0;x<9;x++)for(int z=0;z<9;z++)for(int y=0;y<height;y++){
            if(y!=0&&y!=height-1&&x!=0&&x!=8&&z!=0&&z!=8)continue;
            if(z==0&&x==4&&(y==1||y==2))continue;
            l.setBlock(origin.offset(x,y,z),(y==0?tile("foundationfloora"):tile("foundationwalla")).defaultBlockState(),2);
        }
        l.setBlockAndUpdate(origin.offset(4,height-2,4),Blocks.SEA_LANTERN.defaultBlockState());
        if(number.equals("087")){
            for(int i=0;i<20;i++)l.setBlockAndUpdate(origin.offset(2+Math.min(i%10,10-i%10),1+i,2+i/5),tile("platform087").defaultBlockState());
            Specimen.spawn(l,origin.offset(5,1,6),"ld_scp087-1",true);
        }else if(number.equals("524"))Specimen.spawn(l,origin.offset(4,1,4),"ld_omnivorous_rabbit",true);
        else l.setBlockAndUpdate(origin.offset(4,1,4),tile("item_generator").defaultBlockState());
    }
    static void pocket(ServerPlayer p){
        var l=p.level();var n=of(p);
        if(l.dimension()!=Level.OVERWORLD||p.isCreative()||n.getLongOr("ldPocketCD",0)>l.getGameTime())return;
        var dest=l.getServer().getLevel(POCKET);
        if(dest==null)return;
        for(int i=-1;i<=1;i++)for(int j=-1;j<=1;j++)pocketTile(dest,i,j);
        var to=Expeditions.landing(dest,new BlockPos(8,0,8));
        if(to==null)return;
        var home=p.blockPosition();
        if(p.teleportTo(dest,to.getX()+.5,to.getY(),to.getZ()+.5,Set.of(),0,0,true)){
            n.putLong("home",home.asLong());n.putBoolean("travel",true);
            n.putLong("ldPocketCD",l.getGameTime()+600);
            say(p,"SCP-106 · Ищите светлый выход или нажмите K для эвакуации");
        }
    }
    static void pocketTile(ServerLevel l,int x,int z){
        var at=new BlockPos(x*16,-1,z*16);
        if(!l.getBlockState(at).is(Blocks.SMOOTH_STONE))return;
        String id=x==0&&z==0?"room":"corridor_"+(char)('a'+Math.floorMod(x*13+z*7,4));
        if((x!=0||z!=0)&&Math.floorMod(x,3)==0&&Math.floorMod(z,3)==0)
            id=CHAMBERS_106[Math.floorMod(net.minecraft.util.Mth.getSeed(at)^l.getSeed(),CHAMBERS_106.length)];
        var t=template(l,"dimension106/"+id);
        if(t!=null)t.placeInWorld(l,at,at,new StructurePlaceSettings().setKnownShape(true),l.random,2);
        l.setBlock(at,tile("pdfloor").defaultBlockState(),2);
        if(x==0&&z==0){
            l.setBlockAndUpdate(at.offset(8,1,13),Blocks.SEA_LANTERN.defaultBlockState());
            Specimen.spawn(l,at.offset(3,1,3),"ld_old_man_d",true);
        }
    }
}
