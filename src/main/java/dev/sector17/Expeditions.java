package dev.sector17;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import static dev.sector17.Profile.*;

final class Expeditions {
    static final ResourceKey<Level> SHOP = ResourceKey.create(Registries.DIMENSION,Sector.id("store"));
    static final ResourceKey<Level> MAZE = ResourceKey.create(Registries.DIMENSION,Sector.id("maze"));
    static final TagKey<Structure> LABS = TagKey.create(Registries.STRUCTURE,Sector.id("labs"));

    static void locate(ServerPlayer p) {
        var n = of(p);
        if (p.level().dimension()!=Level.OVERWORLD) { tip(p,"Поиск только в обычном мире"); return; }
        if (n.getIntOr("readCD",0)>0) {tip(p,"Поиск перезаряжается");return;}
        n.putInt("readCD",600);
        var l=p.level();
        var state=l.getChunkSource().getGeneratorState();
        var here=p.chunkPosition();
        var candidates=new HashSet<ChunkPos>();
        var labs=new HashSet<Structure>();
        for(var holder:l.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(LABS)) {
            labs.add(holder.value());
            for(var placement:state.getPlacementsForStructure(holder)) {
                if (!(placement instanceof RandomSpreadStructurePlacement spread)) continue;
                for(int x=-4;x<=4;x++) for(int z=-4;z<=4;z++)
                    candidates.add(spread.getPotentialStructureChunk(state.getLevelSeed(),
                        here.x+x*spread.spacing(),here.z+z*spread.spacing()));
            }
        }
        var order=candidates.stream().sorted(Comparator.comparingInt(pos->here.distanceSquared(pos))).iterator();
        n.putBoolean("finding",true);
        probe(p,l,n,labs,order);
    }

    // Request just the structure starts. Only the server thread inspects a completed chunk.
    static void probe(ServerPlayer p,ServerLevel l,CompoundTag n,Set<Structure> labs,Iterator<ChunkPos> candidates) {
        if (p.isRemoved() || p.level()!=l || !candidates.hasNext()) {
            n.remove("finding");
            if (!p.isRemoved()) say(p,"Сигнал не найден. Попробуйте другой биом.");
            return;
        }
        var pos=candidates.next();
        var cache=l.getChunkSource();
        CompletableFuture.supplyAsync(()->cache.getChunkFuture(pos.x,pos.z,ChunkStatus.STRUCTURE_STARTS,true))
            .thenCompose(f->f).whenCompleteAsync((result,err)->{
                if (err!=null || p.isRemoved() || p.level()!=l) { n.remove("finding"); return; }
                var chunk=result.orElse(null);
                if(chunk!=null) for (var start:chunk.getAllStarts().values()) {
                    if (!start.isValid() || !labs.contains(start.getStructure())) continue;
                    var loc=start.getBoundingBox().getCenter();
                    n.remove("finding");
                    n.putInt("labX",loc.getX());n.putInt("labZ",loc.getZ());n.putInt("labY",loc.getY());
                    say(p,"§bЛаборатория §fX "+loc.getX()+"  Z "+loc.getZ()+" §7· метка в меню K");
                    return;
                }
                probe(p,l,n,labs,candidates);
            },l.getServer());
    }

    static boolean safe(ServerLevel l, BlockPos pos) {
        return l.getWorldBorder().isWithinBounds(pos)
            && l.getBlockState(pos.below()).isFaceSturdy(l,pos.below(),net.minecraft.core.Direction.UP)
            && l.isEmptyBlock(pos) && l.isEmptyBlock(pos.above());
    }
    static BlockPos landing(ServerLevel l, BlockPos at) {
        for (var v:BlockPos.withinManhattan(at,4,3,4)) if (safe(l,v)) return v.immutable();
        return null;
    }
    static void shift(ServerPlayer p,int max) {
        for (int i=0;i<20;i++) {
            var r=p.getRandom();
            var pos=landing(p.level(),p.blockPosition().offset(r.nextInt(max*2+1)-max,0,r.nextInt(max*2+1)-max));
            if (pos!=null) {
                p.teleportTo(pos.getX()+.5,pos.getY(),pos.getZ()+.5);
                return;
            }
        }
        tip(p,"Переход прерван · нет места");
    }
    static boolean tile(ServerLevel l,int x,int z,boolean store) {
        BlockPos at=new BlockPos(x*16,-1,z*16);
        if(store&&l.getChunkSource().getGenerator() instanceof Store){l.getChunk(x,z);return false;}
        if (!l.getBlockState(at).is(Blocks.SMOOTH_STONE)) return false;
        return placeRoom(l,at,store,Math.floorMod(x*763+z*359+(x^z)*31,3),x%5==0 && z%5==0, (x+z)%3==0);
    }
    static boolean placeRoom(ServerLevel l,BlockPos at,boolean store,int variant,boolean exit,boolean employee) {
        if(store){
            Store.room(l,at,variant,exit);
            if(employee)Specimen.spawn(l,at.offset(2,1,7),"employee",false);
            return true;
        }
        var template=l.getStructureManager().get(Sector.id("maze"+variant));
        if (template.isEmpty()) return false;
        template.get().placeInWorld(l,at,at,new StructurePlaceSettings().setKnownShape(true),l.random,2);
        mazeEdges(l,at);
        if (exit) {
            for(int dx=6;dx<=10;dx++)for(int y=1;y<=4;y++){
                var material=dx==6||dx==10||y==4?Blocks.LIME_CONCRETE:Sector.block("scp_167");
                l.setBlockAndUpdate(at.offset(dx,y,3),material.defaultBlockState());
            }
        }
        return true;
    }
    // Each room has a parent one step closer to the origin. Both sides
    // of an edge use the same test, independent of chunk load order.
    static boolean parent(int x,int z,int u,int v){
        if(x==0 && z==0)return false;
        boolean horizontal=z==0 || x!=0 && ((x*7349 ^ z*9721 ^ x*z*11)&2)==0;
        return u==x-(horizontal?Integer.signum(x):0) && v==z-(horizontal?0:Integer.signum(z));
    }
    static void mazeEdges(ServerLevel l,BlockPos a){
        int x=a.getX()>>4,z=a.getZ()>>4;
        for(var dir:net.minecraft.core.Direction.Plane.HORIZONTAL){
            int dx=dir.getStepX(),dz=dir.getStepZ();
            boolean back=parent(x,z,x+dx,z+dz);
            int i=dx<0?0:dx>0?15:7,k=dz<0?0:dz>0?15:7;
            if(back)l.setBlockAndUpdate(a.offset(i,4,k),Blocks.RED_CONCRETE.defaultBlockState());
            else if(!parent(x+dx,z+dz,x,z))
                for(int w=0;w<2;w++)for(int y=1;y<=3;y++)
                    l.setBlockAndUpdate(a.offset(i+w*Math.abs(dz),y,k+w*Math.abs(dx)),Blocks.WHITE_CONCRETE.defaultBlockState());
        }
    }
    static void travel(ServerPlayer p,boolean shop){travel(p,shop,p.blockPosition());}
    static void travel(ServerPlayer p,boolean shop,BlockPos crossing) {
        var n=of(p);
        ServerLevel curr=p.level();
        if (curr.dimension()==SHOP || curr.dimension()==MAZE) { back(p); return; }
        if (curr.dimension()!=Level.OVERWORLD) {tip(p,"Вход доступен только в обычном мире");return;}
        var dest=curr.getServer().getLevel(shop?SHOP:MAZE);
        if(dest==null){tip(p,"Измерение недоступно");return;}
        tile(dest,0,0,shop);
        var feet=crossing.atY(p.blockPosition().getY());
        // A jump can intersect any row of the five-block-high entrance.
        if(shop)for(int i=0;i<4&&curr.getBlockState(feet.below()).is(Sector.block("scp_3008"));i++)feet=feet.below();
        var dirIn=shop&&dest.getChunkSource().getGenerator() instanceof Store?Store.entrance(curr,feet):null;
        var target=new BlockPos(8,0,8);
        if(dirIn!=null){
            var center=Store.doorwayCenter(curr,feet,dirIn);
            target=Store.threshold(dirIn).offset(feet.subtract(center));
        }
        var pos=landing(dest,target);
        if(pos==null){tip(p,"Вход заблокирован");return;}
        var origin=p.blockPosition();
        for(var dir:net.minecraft.core.Direction.Plane.HORIZONTAL){
            var out=origin.relative(dir);
            if(safe(curr,out)){origin=out;break;}
        }
        if(shop){
            var entry=p.blockPosition();
            for(int i=2;i<=5;i++){
                var outside=entry.relative((dirIn!=null?dirIn:p.getDirection()).getOpposite(),i);
                if(safe(curr,outside)){origin=outside;break;}
            }
        }
        n.putLong("home",origin.asLong());
        var momentum=p.getDeltaMovement();
        var offset=dirIn!=null&&pos.equals(target)?p.position().subtract(feet.getBottomCenter()).add(dirIn.getStepX()*.35,0,dirIn.getStepZ()*.35):net.minecraft.world.phys.Vec3.ZERO;
        double rise=Math.max(0,offset.y);
        if(!dest.noCollision(p,p.getBoundingBox().move(pos.getX()+.5+offset.x-p.getX(),pos.getY()+rise-p.getY(),pos.getZ()+.5+offset.z-p.getZ()))){
            rise=0;
            offset=net.minecraft.world.phys.Vec3.ZERO;
        }
        if (p.teleportTo(dest,pos.getX()+.5+offset.x,pos.getY()+rise,pos.getZ()+.5+offset.z,Set.of(),shop?p.getYRot():180,shop?p.getXRot():0,true)) {
            if(shop){p.setDeltaMovement(momentum);p.hurtMarked=true;}
            n.putBoolean("travel",true);
            learn(p,shop?"seen3008":"seen167",25);
            say(p,"Зелёные арки отмечают выходы. Аварийный выход — в меню K.");
        }
    }
    static void back(ServerPlayer p) {
        var n=of(p);
        var dest=p.level().getServer().overworld();
        var home=n.contains("home")?BlockPos.of(n.getLongOr("home",0)):dest.getRespawnData().pos();
        var pos=landing(dest,home);
        if(pos==null) pos=landing(dest,dest.getRespawnData().pos());
        if(pos==null){tip(p,"Выход заблокирован");return;}
        if (p.teleportTo(dest,pos.getX()+.5,pos.getY(),pos.getZ()+.5,Set.of(),p.getYRot(),0,true)) {
            n.putInt("gateCD",40);
            n.remove("travel");n.remove("home");n.remove("storeDay");n.remove("storeChunk");
        }
    }
    static void escape(ServerPlayer p) {
        if(p.level().dimension()==SHOP || p.level().dimension()==MAZE || p.level().dimension()==LockdownRooms.POCKET) back(p);
    }
    static void tick(ServerPlayer p,CompoundTag n) {
        var l=p.level();
        var dim=l.dimension();
        if (n.getIntOr("delay",0)>0 && add(n,"delay",-1)==0) shift(p,24);
        if (p.tickCount%5!=0) return;
        if(dim==SHOP)Store.visit(p,n);
        if(dim==MAZE||dim==SHOP&&!(l.getChunkSource().getGenerator() instanceof Store)){
            var c=p.chunkPosition();
            int count=0;
            for (int r=0;r<=2 && count<3;r++) for(int dx=-r;dx<=r && count<3;dx++) for(int dz=-r;dz<=r && count<3;dz++)
                if(Math.max(Math.abs(dx),Math.abs(dz))==r && tile(l,c.x+dx,c.z+dz,dim==SHOP))count++;
        }
        if(dim!=Level.OVERWORLD || p.isCreative()) return;
        // Dawn and dusk crossed once per day per expedition, even with multiple logins.
        long day=l.getDayTime()/24000, time=l.getDayTime()%24000;
        boolean rare=day%5==4;
        if (time>=13000 && time<=13200 && n.getLongOr("eventDay",-1)!=day) {
            n.putLong("eventDay",day);
            say(p,rare?"§cПрорыв зоны! Свет ослабляет тени.":"§eСбой сети · запас энергии снижен.");
            if (!rare) n.putInt("energy",n.getIntOr("energy",0)/2);
            else for (int i=-1;i<=1;i++) {
                var spawn=landing(l,p.blockPosition().offset(i*8,0,10));
                if (spawn!=null) Specimen.spawn(l,spawn,"shade",false);
            }
        }
    }
}
