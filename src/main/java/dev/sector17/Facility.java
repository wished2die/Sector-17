package dev.sector17;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.registries.*;
import static dev.sector17.Profile.*;
import static dev.sector17.Sector.*;

final class Facility extends BlockEntity {
    enum Mode { ABANDONED, POWERED, LOCKDOWN }
    static final DeferredRegister<BlockEntityType<?>> TYPES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,ID);
    static final DeferredHolder<BlockEntityType<?>,BlockEntityType<Facility>> TYPE=TYPES.register("grid",()->new BlockEntityType<>(Facility::new,block("grid")));
    static final DeferredRegister<SoundEvent> SOUNDS=DeferredRegister.create(Registries.SOUND_EVENT,ID);
    static final Map<String,DeferredHolder<SoundEvent,SoundEvent>> FX=new HashMap<>();
    static final String[] NOTES={"protocol","torn","damp","ash","interview","personnel","memo","blueprint","leaflet","bundle","tape"};
    static final String[] DEVICES={"grid","reader","seal","lamp","beacon","sheets","rib","duct","spill","locker"};
    static {
        for(String k:List.of("relay","drip","step","cry","page","clang"))FX.put(k,SOUNDS.register(k,()->SoundEvent.createVariableRangeEvent(id(k))));
    }
    static class GridBlock extends LabBlock implements EntityBlock {
        GridBlock(Properties props){super("grid",props);}
        @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new Facility(pos,state);}
    }
    Mode mode=Mode.ABANDONED;
    long until,opened,alarmAt;
    int outages;
    final List<BlockPos> units=new ArrayList<>();
    final List<BlockPos> channels=new ArrayList<>();
    long lastTick=-1;
    Facility(BlockPos pos,BlockState state){super(TYPE.get(),pos,state);}
    @Override protected void saveAdditional(ValueOutput out){
        super.saveAdditional(out);out.putString("mode",mode.name());out.putLong("until",until);
        out.putLong("opened",opened);out.putLong("alarmAt",alarmAt);out.putInt("outages",outages);
    }
    @Override protected void loadAdditional(ValueInput in){
        super.loadAdditional(in);mode=Mode.valueOf(in.getStringOr("mode","ABANDONED"));
        until=in.getLongOr("until",0);opened=in.getLongOr("opened",0);alarmAt=in.getLongOr("alarmAt",0);outages=in.getIntOr("outages",0);
    }
    static Facility nearby(ServerLevel l,BlockPos pos){
        for(int i=-2;i<=2;i++)for(int j=-2;j<=2;j++){
            var chunk=l.getChunkSource().getChunkNow((pos.getX()>>4)+i,(pos.getZ()>>4)+j);
            if(chunk==null)continue;
            for(var be:chunk.getBlockEntities().values())if(be instanceof Facility f && !f.isRemoved()
                && f.worldPosition.distManhattan(pos)<60 && Math.abs(f.worldPosition.getX()-pos.getX())<=22
                && Math.abs(f.worldPosition.getZ()-pos.getZ())<=22 && Math.abs(f.worldPosition.getY()-pos.getY())<=19)return f;
        }
        return null;
    }
    void index(ServerLevel l){
        if(!units.isEmpty())return;
        for(var a:BlockPos.betweenClosed(worldPosition.offset(-20,-15,-20),worldPosition.offset(20,12,20))){
            if(l.getBlockState(a).getBlock() instanceof LabBlock b){
                if(b.camera || b.topic>=0 || List.of(DEVICES).contains(b.key))units.add(a.immutable());
                if(b.camera && b.topic>=0)channels.add(a.immutable());
            }
        }
        channels.sort(Comparator.comparingInt((BlockPos p)->p.getY()).reversed().thenComparingLong(BlockPos::asLong));
        // Reserve one monitor per elevation before filling spare channels.
        var order=new java.util.LinkedHashSet<BlockPos>();
        var levels=new HashSet<Integer>();
        for(var at:channels)if(levels.add(at.getY()))order.add(at);
        order.addAll(channels);channels.clear();channels.addAll(order);
    }
    void apply(ServerLevel l){
        index(l);
        for(var pos:units){
            var s=l.getBlockState(pos);
            if(!(s.getBlock() instanceof LabBlock b))continue;
            boolean active=switch(b.key){
                case "seal" -> opened>0;
                case "beacon" -> mode==Mode.LOCKDOWN;
                case "lamp","grid","reader" -> mode==Mode.POWERED;
                default -> b.topic>=0 && mode==Mode.POWERED;
            };
            if(s.getValue(LabBlock.ACTIVE)!=active)l.setBlockAndUpdate(pos,s.setValue(LabBlock.ACTIVE,active));
        }
        setChanged();
    }
    boolean occupied(ServerLevel l){
        return units.stream().anyMatch(a->l.getBlockState(a).is(block("seal"))&&!l.getEntitiesOfClass(Player.class,new AABB(a)).isEmpty());
    }
    void eject(ServerLevel l,BlockPos at){
        opened=l.getGameTime()+120;
        apply(l);sound(l,at,"relay",.6f,.83f);
    }
    void transition(ServerLevel l,Mode next){
        mode=next;opened=opened>0 && occupied(l)?l.getGameTime()+10:0;
        until=l.getGameTime()+(next==Mode.LOCKDOWN?500:12000);
        if(next==Mode.LOCKDOWN){
            alarmAt=l.getGameTime();outages++;
            for(var a:units)if(l.getBlockState(a).is(block("spill"))){
                for(var b:BlockPos.withinManhattan(a,2,1,2))
                    if(l.getBlockState(b).is(Blocks.POLISHED_ANDESITE))l.setBlockAndUpdate(b,Blocks.MOSSY_STONE_BRICKS.defaultBlockState());
            }
        }
        apply(l);
        sound(l,worldPosition,"relay",.7f,.8f);
    }
    static void sound(ServerLevel l,BlockPos at,String name,float vol,float pitch){
        l.playSound(null,at,FX.get(name).get(),SoundSource.BLOCKS,vol,pitch);
    }
    void tick(ServerLevel l){
        long now=l.getGameTime();
        if(lastTick==now)return;
        lastTick=now;
        if(units.isEmpty())apply(l);
        if(mode==Mode.POWERED && now%10==0){
            for(var entity:l.getEntitiesOfClass(Specimen.class,new AABB(worldPosition).inflate(20,15,20))){
                if(entity.kind.equals("echo") && entity.getPersistentData().contains("watcher")){
                    transition(l,Mode.LOCKDOWN);break;
                }
            }
        }
        if(mode!=Mode.ABANDONED && now>=until)transition(l,Mode.ABANDONED);
        if(opened!=0 && now>=opened){
            if(!occupied(l)){opened=0;apply(l);}
        }
        if(mode==Mode.LOCKDOWN && now%60==0)l.playSound(null,worldPosition,SoundEvents.BELL_BLOCK,SoundSource.BLOCKS,1.2f,.58f);
        if(now%100==0 && !units.isEmpty()){
            var pools=units.stream().filter(a->l.getBlockState(a).is(block("spill"))).toList();
            if(!pools.isEmpty() && l.random.nextBoolean())sound(l,pools.get(l.random.nextInt(pools.size())),"drip",.48f,1);
            int k=l.random.nextInt(22);
            if(k<4)sound(l,units.get(l.random.nextInt(units.size())),k==0?"cry":"clang",k==0?.35f:.44f,.83f);
        }
    }
    static void update(ServerPlayer p){
        var n=of(p);
        if(p.tickCount%5!=0)return;
        int access=Research.has(p,item("card3"),1)?3:Research.has(p,item("card2"),1)?2:0;
        n.putInt("access",access);
        var l=p.level();
        Facility f=nearby(l,p.blockPosition());
        if(f==null){n.remove("stride");n.remove("grid");n.remove("floor");n.remove("cameraMask");return;}
        f.tick(l);
        int dy=p.getBlockY()-f.worldPosition.getY();
        n.putInt("floor",dy>=5?0:dy>=-1?1:dy>=-7?2:3);
        n.putInt("grid",f.mode.ordinal()+1);
        n.putInt("outages",f.outages);
        n.putInt("seconds",f.mode==Mode.ABANDONED?0:(int)Math.max(0,(f.until-l.getGameTime())/20));
        n.putInt("gridX",f.worldPosition.getX());n.putInt("gridZ",f.worldPosition.getZ());
        int mask=0;
        for(int i=0;i<Math.min(4,f.channels.size());i++){
            var at=f.channels.get(i);
            var state=l.getBlockState(at);
            if(state.getBlock() instanceof LabBlock cam && cam.topic>=0 && state.getValue(LabBlock.ACTIVE)){
                mask|=1<<i;
                n.putInt("motion"+i,l.getEntitiesOfClass(Specimen.class,new AABB(at).inflate(8,4,8)).size());
                n.putInt("camY"+i,at.getY());
                n.putLong("camPos"+i,at.asLong());
            }
        }
        n.putInt("cameraMask",mask);
        if(p.onGround() && dy<=5 && !p.isShiftKeyDown()){
            var pos=p.blockPosition();
            if(n.contains("stride") && BlockPos.of(n.getLongOr("stride",0)).distSqr(pos)>=2)
                sound(l,pos,"step",.27f,.85f+l.random.nextFloat()*.25f);
            else if(n.contains("stride"))return;
            n.putLong("stride",pos.asLong());
        }
    }
    static void control(ServerPlayer p,int key){
        var pos=FieldEvents.target(p);
        var l=p.level();
        if(p.isSpectator()||pos==null||!l.mayInteract(p,pos))return;
        if(key==61 && l.getBlockState(pos).is(block("locker"))){
            if(l.getBlockEntity(pos.below()) instanceof BarrelBlockEntity bin)p.openMenu(bin);
            return;
        }
        var f=nearby(l,pos);
        if(f==null)return;
        if(key==60 && l.getBlockState(pos).is(block("grid"))){
            if(f.mode==Mode.LOCKDOWN){tip(p,"Дождитесь сброса тревоги");return;}
            if(f.mode==Mode.POWERED)f.transition(l,Mode.ABANDONED);
            else if(p.isCreative() || Research.pay(p,item("cell"),1))f.transition(l,Mode.POWERED);
            else tip(p,"Нужна батарея из шкафа B1");
        }else if(key>=10000 && key<=19999 && l.getBlockState(pos).is(block("reader"))){
            if(f.mode!=Mode.POWERED){tip(p,"Нет питания · щит на B1");return;}
            if(key==14821 || Research.has(p,item("card3"),1)){
                f.opened=l.getGameTime()+240;f.apply(l);sound(l,pos,"relay",.6f,1.1f);
                tip(p,"Шлюз открыт на 12 с");
            }else{
                f.transition(l,Mode.LOCKDOWN);tip(p,"Ошибка допуска · тревога");
            }
        }
    }
}

