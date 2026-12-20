package dev.sector17;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.AABB;
import static dev.sector17.Profile.*;
import static dev.sector17.Lockdown.*;

final class LDStation extends BlockEntity {
    static final java.util.function.Supplier<BlockEntityType<LDStation>> TYPE=Facility.TYPES.register("ld_station",
        ()->new BlockEntityType<>(LDStation::new,tile("control_panel"),tile("scp079"),tile("file_cabinet"),tile("document_machine"),tile("data_bank"),tile("computer"),tile("personal_computer"),tile("desk"),tile("item_generator")));
    static class Desk extends LockdownBlock.DoublePart implements EntityBlock {
        Desk(Properties p){super("desk",p);}
        @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return state.getValue(UPPER)?null:new LDStation(pos,state);}
    }
    String url="",caption="";
    static void configure(ServerPlayer p,Link.Computer packet){
        var pos=FieldEvents.target(p);
        var data=of(p);
        if(!p.isAlive()||p.isSpectator()||pos==null||!p.level().mayInteract(p,pos)
            ||data.getIntOr("ldUI",0)!=97||pos.asLong()!=data.getLongOr("ldStation",Long.MIN_VALUE)
            ||!(p.level().getBlockEntity(pos) instanceof LDStation t)
            ||!t.isComputer()||!t.url.isEmpty()&&!p.isHolding(get("screwdriver")))return;
        data.remove("ldUI");
        try {
            var uri=java.net.URI.create(packet.url());
            if(uri.getHost()==null||!("http".equalsIgnoreCase(uri.getScheme())||"https".equalsIgnoreCase(uri.getScheme())))
                throw new IllegalArgumentException();
            t.url=packet.url();t.caption=packet.caption();t.setChanged();
            tip(p,"Адрес сохранён");
        }catch(IllegalArgumentException ex){tip(p,"Нужна ссылка HTTP или HTTPS");}
    }
    boolean isComputer(){return getBlockState().is(tile("computer"))||getBlockState().is(tile("personal_computer"));}
    void computer(ServerPlayer p){
        if(url.isEmpty()||p.isHolding(get("screwdriver"))){
            var n=of(p);n.putString("pcUrl",url);n.putString("pcCaption",caption);screen(p,worldPosition,97);
            n.remove("pcUrl");n.remove("pcCaption");return;
        }
        p.sendSystemMessage(net.minecraft.network.chat.Component.literal(caption.isEmpty()?url:caption)
            .withStyle(s->s.withColor(0x5555ff).withUnderlined(true)
                .withClickEvent(new net.minecraft.network.chat.ClickEvent.OpenUrl(java.net.URI.create(url)))
                .withHoverEvent(new net.minecraft.network.chat.HoverEvent.ShowText(net.minecraft.network.chat.Component.literal(url)))));
    }
    static class Machine extends LockdownBlock implements EntityBlock {
        Machine(String k,Properties props){super(k,props);}
        @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new LDStation(pos,state);}
        @Override protected void tick(BlockState state,ServerLevel l,BlockPos pos,RandomSource random){
            if(key.equals("item_generator"))super.tick(state,l,pos,random);
            else if(l.getBlockEntity(pos) instanceof LDStation station)station.step(l);
        }
    }
    int uses=java.util.concurrent.ThreadLocalRandom.current().nextInt(3,7);
    long readyAt;
    int elapsed,holeDepth;
    int mode=2,range=10,remaining,quantity;
    boolean dictionary,on;
    ItemStack result=ItemStack.EMPTY;
    final net.minecraft.world.SimpleContainer inventory;
    LDStation(BlockPos pos,BlockState state){
        super(TYPE.get(),pos,state);
        inventory=new net.minecraft.world.SimpleContainer(state.is(tile("desk"))?12:state.is(tile("file_cabinet"))?18:state.is(tile("document_machine"))?3:0);
        inventory.addListener(c->setChanged());
    }
    @Override protected void saveAdditional(ValueOutput out){
        super.saveAdditional(out);
        if(holeDepth>0)out.putInt("Height",holeDepth);
        for(int i=0;i<inventory.getContainerSize();i++)out.store("Slot"+i,ItemStack.OPTIONAL_CODEC,inventory.getItem(i));
        if(isComputer()){out.putString("URL",url);out.putString("DisplayText",caption);}
        out.putInt("Uses",uses);out.putLong("Ready",readyAt);
        out.putInt("Mode",mode);out.putInt("Range",range);
        out.putBoolean("Dictionary",dictionary);out.putBoolean("On",on);
        out.putInt("Elapsed",elapsed);out.putInt("Time",remaining);out.putInt("Quantity",quantity);
        out.store("Result",ItemStack.OPTIONAL_CODEC,result);
    }
    @Override protected void loadAdditional(ValueInput in){
        super.loadAdditional(in);
        holeDepth=in.getIntOr("Height",0);
        for(int i=0;i<inventory.getContainerSize();i++)inventory.setItem(i,in.read("Slot"+i,ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        url=in.getStringOr("URL","");caption=in.getStringOr("DisplayText","");
        uses=in.getIntOr("Uses",uses);readyAt=in.getLongOr("Ready",0);
        mode=in.getIntOr("Mode",2);range=Math.clamp(in.getIntOr("Range",10),1,50);
        dictionary=in.getBooleanOr("Dictionary",false);on=in.getBooleanOr("On",false);
        elapsed=in.getIntOr("Elapsed",0);remaining=in.getIntOr("Time",0);quantity=in.getIntOr("Quantity",0);
        result=in.read("Result",ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
    }
    @Override public void onLoad(){
        super.onLoad();
        if(level instanceof ServerLevel l&&(remaining>0||on)&&!l.getBlockTicks().hasScheduledTick(worldPosition,getBlockState().getBlock()))
            l.scheduleTick(worldPosition,getBlockState().getBlock(),1);
    }
    static void screen(ServerPlayer p,BlockPos at,int id){
        var n=of(p);
        if(p.level().getBlockEntity(at) instanceof LDStation t){
            if(t.remaining>0){tip(p,"914 · "+(t.remaining+19)/20+" с");return;}
            n.putInt("ldSetting",id==91?t.mode:t.range);
            n.putBoolean("ldSwitch",id==91?t.dictionary:t.on);
        }
        n.putLong("ldStation",at.asLong());n.putInt("ldUI",id);
        Link.send(p,id);
    }
    record Choice(String label,ItemStack stack,boolean fluid){}
    static List<Choice> choices(){
        var list=new ArrayList<Choice>();
        for(var f:BuiltInRegistries.FLUID)if(f instanceof FlowingFluid flow&&flow==flow.getSource()&&flow.getBucket()!=Items.AIR){
            var id=BuiltInRegistries.FLUID.getKey(f);
            if(id.equals(Sector.id("ld_fountain_of_youth_liquid"))||id.equals(Sector.id("ld_red_liquid")))continue;
            String name=id.getNamespace().equals(Sector.ID)?id.getPath().replaceFirst("^ld_",""):id.getPath();
            list.add(new Choice(Character.toUpperCase(name.charAt(0))+name.substring(1),new ItemStack(flow.getBucket()),true));
        }
        BuiltInRegistries.POTION.listElements().forEach(h->list.add(new Choice(h.key().identifier().toString(),
            PotionContents.createItemStack(Items.POTION,h),false)));
        return list;
    }
    static void input(ServerPlayer p,int key){
        var n=of(p);var l=p.level();
        if(n.getIntOr("ldUI",0)==98){n.remove("ldUI");LockdownItem.travel(p,key);return;}
        var pos=FieldEvents.target(p);
        if(pos==null||pos.asLong()!=n.getLongOr("ldStation",Long.MIN_VALUE)||!l.mayInteract(p,pos))return;
        int id=n.getIntOr("ldUI",0);n.remove("ldUI");
        var state=l.getBlockState(pos);
        if(id==92&&state.is(tile("coffeemachine"))){
            var menu=choices();
            if(key<0||key>=menu.size())return;
            var option=menu.get(key);var held=p.getMainHandItem();
            int cost=option.fluid?(held.is(Items.BUCKET)?1:held.is(Items.IRON_INGOT)?3:0):held.is(Items.GLASS_BOTTLE)?1:0;
            if(cost==0||held.getCount()<cost){tip(p,"Неподходящая ёмкость");return;}
            held.consume(cost,p);
            drop(l,pos.relative(state.getValue(LockdownBlock.FACING)),option.stack.copy());
            LockdownBlock.play(l,pos,"item_dispense");return;
        }
        if(!(l.getBlockEntity(pos) instanceof LDStation t))return;
        if(id==93&&state.is(tile("scp079"))&&key>=0&&key<100){
            t.range=key%50+1;t.on=key>=50;t.setChanged();
            if(t.on)l.scheduleTick(pos,state.getBlock(),1);
        }else if(id==91&&state.is(tile("control_panel"))&&key>=0&&key<10&&t.remaining==0){
            t.mode=key%5;t.dictionary=key>=5;t.setChanged();
            t.start(l);
        }
    }
    static void drop(ServerLevel l,BlockPos pos,ItemStack stack){
        l.addFreshEntity(new ItemEntity(l,pos.getX()+.5,pos.getY()+.1,pos.getZ()+.5,stack,0,0,0));
    }
    void start(ServerLevel l){
        if(remaining>0)return;
        var face=getBlockState().getValue(LockdownBlock.FACING);
        var intake=worldPosition.relative(face.getCounterClockWise(),5);
        var drops=l.getEntitiesOfClass(ItemEntity.class,new AABB(intake),ItemEntity::isAlive);
        // The original checks every explicit recipe before falling back to repairs.
        for(int pass=0;pass<2;pass++)for(var item:drops){
            var in=item.getItem();
            elapsed=0;
            if(pass==0){
                var match=Clockworks.process(in,mode,dictionary,l.random);
                if(match==null)continue;
                int count=in.getItem() instanceof LockdownItem token&&Lockdown.DATA.tokens().containsKey(token.key)?1:in.getCount();
                quantity=count*match.stack().getCount();result=match.stack().copyWithCount(1);
                remaining=match.ticks()*count;
            }else{
                var fixed=Clockworks.repair(in,mode);
                if(fixed.isEmpty())continue;
                quantity=1;result=fixed;remaining=in.getDamageValue()+1;
            }
            item.discard();setChanged();
            l.scheduleTick(worldPosition,getBlockState().getBlock(),1);
            return;
        }
        for(var item:drops)item.push(face.getStepX()*.2,.2,face.getStepZ()*.2);
    }
    void printBlank(ServerPlayer p){
        var l=p.level();
        if(l.getGameTime()<readyAt||remaining>0){tip(p,"Банк данных занят");return;}
        var hand=p.getMainHandItem();
        if(!hand.is(Items.PAPER)){tip(p,"Вставьте бумагу");return;}
        hand.consume(1,p);remaining=40;setChanged();
        LockdownBlock.play(l,worldPosition,"printing");
        l.scheduleTick(worldPosition,getBlockState().getBlock(),1);
    }
    void step(ServerLevel l){
        if(getBlockState().is(tile("data_bank"))){
            if(remaining<=0)return;
            if(--remaining==0){
                drop(l,worldPosition.above(),new ItemStack(get("blank_document")));
                if(--uses==0){uses=3+l.random.nextInt(4);readyAt=l.getGameTime()+uses*24000L;}
            }else l.scheduleTick(worldPosition,getBlockState().getBlock(),1);
            setChanged();return;
        }
        if(on&&getBlockState().is(tile("scp079"))){
            var r=l.random;
            var at=worldPosition.offset(r.nextIntBetweenInclusive(-range,range),r.nextIntBetweenInclusive(-range,range),r.nextIntBetweenInclusive(-range,range));
            if(l.hasChunkAt(at)){
                while(at.getY()>Math.max(l.getMinY(),worldPosition.getY()-range)&&l.isEmptyBlock(at))at=at.below();
                var s=l.getBlockState(at);
                if(s.getBlock() instanceof LockdownBlock.Reader){LockdownBlock.Reader.pulse(l,at,s);LockdownBlock.open(l,at,3,5);}
                else if(s.hasProperty(BlockStateProperties.POWERED)){
                    l.setBlockAndUpdate(at,s.cycle(BlockStateProperties.POWERED));
                    l.scheduleTick(at,s.getBlock(),1);
                }
            }
        }else if(remaining>0){
            remaining--;setChanged();
            var face=getBlockState().getValue(LockdownBlock.FACING);
            if(remaining==0){release(l,worldPosition.relative(face.getClockWise(),5));return;}
            if(elapsed>0&&elapsed%15==0)LockdownBlock.play(l,worldPosition.relative(face.getOpposite(),6),elapsed%30==0?"tick":"click");
            elapsed++;
        }else return;
        l.scheduleTick(worldPosition,getBlockState().getBlock(),1);
    }
    void release(ServerLevel l,BlockPos at){
        while(quantity>0&&!result.isEmpty()){
            int count=Math.min(quantity,result.getMaxStackSize());quantity-=count;
            drop(l,at,result.copyWithCount(count));
        }
        result=ItemStack.EMPTY;remaining=0;setChanged();
    }
    @Override public void preRemoveSideEffects(BlockPos pos,BlockState state){
        if(level instanceof ServerLevel l){release(l,pos);net.minecraft.world.Containers.dropContents(l,pos,inventory);}
        super.preRemoveSideEffects(pos,state);
    }
}
