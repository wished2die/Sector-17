package dev.sector17;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
import static dev.sector17.Lockdown.*;
import static dev.sector17.Profile.*;

class LockdownBlock extends Block {
    static final EnumProperty<Direction> FACING=BlockStateProperties.HORIZONTAL_FACING;
    static final BooleanProperty UPPER=BooleanProperty.create("upper"),OPEN=BlockStateProperties.OPEN;
    static final Set<String> LIQUID=Set.of("corrosion106","scp020");
    final String key;
    LockdownBlock(String k,Properties props){
        super((k.equals("telekill_ore")?props.requiresCorrectToolForDrops():props).strength(k.startsWith("sign_")?.4f:2.5f,12).noOcclusion().sound(SoundType.METAL)
            .lightLevel(s->k.equals("ceiling_lamp")?s.getValue(BlockStateProperties.LEVEL):k.contains("lamp")&&!k.startsWith("damaged")||k.equals("light_block")?14:0));
        key=k;
        registerDefaultState(defaultBlockState().setValue(FACING,Direction.NORTH));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACING);}
    @Override protected BlockState rotate(BlockState state,Rotation rotation){
        return state.setValue(FACING,rotation.rotate(state.getValue(FACING)));
    }
    @Override protected BlockState mirror(BlockState state,Mirror mirror){
        return rotate(state,mirror.getRotation(state.getValue(FACING)));
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c){
        return defaultBlockState().setValue(FACING,c.getHorizontalDirection().getOpposite());
    }
    static VoxelShape panel(BlockState s,int depth){
        return switch(s.getValue(FACING)){
            case NORTH -> box(0,0,16-depth,16,16,16);
            case SOUTH -> box(0,0,0,16,16,depth);
            case WEST -> box(16-depth,0,0,16,16,16);
            default -> box(0,0,0,depth,16,16);
        };
    }
    @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos pos,CollisionContext ctx){
        if(key.startsWith("sign_"))return panel(s,1);
        if(key.equals("card_reader")||key.equals("heavy_button")||key.equals("scp1074"))return panel(s,3);
        if(key.equals("scp020")||key.equals("item_plate")||key.equals("corrosion106"))return box(0,0,0,16,2,16);
        if(key.contains("stairs"))return Shapes.or(box(0,0,0,16,8,16),panel(s,8));
        if(key.equals("small_lamp")||key.equals("ceiling_lamp"))return box(0,12,0,16,16,16);
        return Shapes.block();
    }
    @Override protected VoxelShape getCollisionShape(BlockState s,BlockGetter l,BlockPos pos,CollisionContext ctx){
        return LIQUID.contains(key)||key.startsWith("sign_")||key.equals("light_block")?Shapes.empty():getShape(s,l,pos,ctx);
    }
    @Override protected void entityInside(BlockState s,Level level,BlockPos pos,Entity e,InsideBlockEffectApplier effects,boolean moving){
        if(!(e instanceof ServerPlayer p)||p.isSpectator()||p.tickCount%20!=0)return;
        switch(key){
            case "scp020" -> {if(!protectedSuit(p))p.addEffect(new MobEffectInstance(MobEffects.POISON,100));}
            case "corrosion106" -> LockdownRooms.pocket(p);
        }
    }
    static boolean protectedSuit(ServerPlayer p){return p.getItemBySlot(EquipmentSlot.CHEST).is(get("hazard_suit"));}
    static void spawn(ServerLevel l,BlockPos pos,String kind){
        if(l.getEntitiesOfClass(Specimen.class,new AABB(pos).inflate(10),m->m.kind.equals("ld_"+kind)).size()>=3)return;
        var at=Expeditions.landing(l,pos.above());
        if(at!=null)Specimen.spawn(l,at,"ld_"+kind,true);
    }
    static void effect(Player p,net.minecraft.core.Holder<MobEffect> effect,int ticks){p.addEffect(new MobEffectInstance(effect,ticks));}
    static void give(ServerPlayer p,String k){FieldEvents.give(p,new ItemStack(get(k)));}
    static void play(ServerLevel l,BlockPos pos,String k){l.playSound(null,pos,sound(k),SoundSource.BLOCKS,.7f,1);}
    static int access(ServerPlayer p){
        if(p.isCreative())return 5;
        int tier=0;
        for(var hand:InteractionHand.values()){
            var stack=p.getItemInHand(hand);
            if(stack.is(get("skeleton_key")))return 5;
            for(int i=1;i<=5;i++)if(stack.is(get("level"+i+"card")))tier=Math.max(tier,i);
            if(stack.is(Sector.item("card2")))tier=Math.max(tier,2);
            if(stack.is(Sector.item("card3")))tier=Math.max(tier,3);
        }
        return tier;
    }
    static int required(ServerLevel l,BlockPos at,int minimum){
        int need=minimum;
        for(var pos:BlockPos.betweenClosed(at.offset(-2,-1,-2),at.offset(2,1,2))){
            var state=l.getBlockState(pos);
            if(state.getBlock() instanceof Reader)need=Math.max(need,state.getValue(Reader.ACCESS));
        }
        return need;
    }
    static void open(ServerLevel l,BlockPos at,int distance,int tier){
        for(BlockPos b:BlockPos.betweenClosed(at.offset(-distance,-2,-distance),at.offset(distance,2,distance))){
            var state=l.getBlockState(b);
            if(state.getBlock() instanceof Gate gate && tier>=required(l,b,gate.key.equals("anti106door")?3:0)){
                l.setBlockAndUpdate(b,state.setValue(OPEN,true));
                l.scheduleTick(b.immutable(),gate,80);
            }
        }
        play(l,at,"sliding_door_opened");
    }
    @Override protected InteractionResult useItemOn(ItemStack stack,BlockState s,Level l,BlockPos pos,Player p,InteractionHand hand,BlockHitResult hit){
        if(stack.getItem() instanceof BlockItem && !p.isShiftKeyDown() && !key.equals("control_panel"))return InteractionResult.PASS;
        if(hand==InteractionHand.OFF_HAND)return InteractionResult.PASS;
        return useWithoutItem(s,l,pos,p,hit);
    }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos pos,Player player,BlockHitResult hit){
        if(!(player instanceof ServerPlayer p))return InteractionResult.SUCCESS;
        if(p.isSpectator())return InteractionResult.PASS;
        var l=p.level();var n=of(p);
        if(key.startsWith("sign_")){LockdownItem.readFile(p,key.substring(5));return InteractionResult.SUCCESS;}
        if(this instanceof Gate||key.equals("card_reader")||key.equals("heavy_button")){
            int need=this instanceof Reader?s.getValue(Reader.ACCESS):required(l,pos,key.equals("office_door")||key.equals("heavy_button")?0:key.equals("anti106door")?3:1);
            if(key.equals("door860")&&p.getMainHandItem().is(get("blue_key")))need=0;
            if(access(p)<need)tip(p,"§eНужна ключ-карта уровня "+need);
            else {if(this instanceof Reader)Reader.pulse(l,pos,s);play(l,pos,"keycard_swipe");open(l,pos,this instanceof Gate?1:3,access(p));}
            return InteractionResult.SUCCESS;
        }
        if(l.getGameTime()<n.getLongOr("ldUse",0))return InteractionResult.SUCCESS;
        switch(key){
            case "008_container","020_container" -> {
                if(!protectedSuit(p)){n.putBoolean("plague",true);effect(p,MobEffects.POISON,160);}
                else if(Research.pay(p,get("syringe_empty"),1))give(p,key.startsWith("008")?"syringe":"scp020vial");
                else tip(p,"Нужен пустой шприц");
            }
            case "scp012","scp1074" -> {effect(p,MobEffects.DARKNESS,100);effect(p,MobEffects.WITHER,80);}
            case "scp079" -> LDStation.screen(p,pos,93);
            case "computer","personal_computer" -> {if(l.getBlockEntity(pos) instanceof LDStation t)t.computer(p);}
            case "data_bank" -> {
                if(l.getBlockEntity(pos) instanceof LDStation t)t.printBlank(p);
            }
            case "infinite_pizza" -> give(p,"pizza");
            case "scp330" -> {
                int count=add(n,"ldCandy",1);
                if(count<=2)give(p,"330"+(char)('a'+l.random.nextInt(7)));
                else {effect(p,MobEffects.MINING_FATIGUE,300);Integration.injury(p,true);tip(p,"§cБрать не больше двух");}
            }
            case "scp902" -> {play(l,pos,"clockticking");effect(p,MobEffects.DARKNESS,60);}
            case "hole_in_the_wall","vending_machine" -> {
                if(Research.pay(p,key.equals("vending_machine")?Items.GOLD_NUGGET:Items.IRON_NUGGET,1)){
                    give(p,List.of("battery","paper_scrap","cheese","syringe_empty","tree_petals","unusual_ingot").get(l.random.nextInt(6)));
                    play(l,pos,"item_dispense");
                }else tip(p,key.equals("vending_machine")?"Нужен кусочек золота":"Нужен кусочек железа");
            }
            case "coffeemachine" -> {var held=p.getMainHandItem();
                if(held.is(Items.BUCKET)||held.is(Items.GLASS_BOTTLE)||held.is(Items.IRON_INGOT)&&held.getCount()>=3){
                    learn(p,"ld_294",15);LDStation.screen(p,pos,92);
                }else tip(p,"Требуется 3 железных слитка, пузырёк или ведро");}
            case "cooler" -> {
                p.clearFire();
                play(l,pos,"item_dispense");
            }
            case "document_machine","file_cabinet","desk" -> {
                if(l.getBlockEntity(pos) instanceof LDStation station){
                    boolean press=key.equals("document_machine");
                    p.openMenu(new SimpleMenuProvider((id,inv,user)->new LDMenu(id,inv,station,press),getName()));
                }
            }
            case "siren" -> play(l,pos,"siren");
            case "monster_pot" -> spawn(l,pos,"homunculus");
            case "butterfly_nest" -> spawn(l,pos,"crystal_butterfly");
            case "hunter_in_the_dark" -> {if(l.getMaxLocalRawBrightness(pos)<9)spawn(l,pos,"spec_ghost");}
            case "vermin_suppressor" -> l.getEntitiesOfClass(Specimen.class,new AABB(pos).inflate(9),
                m->Set.of("ld_mouse","ld_rat","ld_shadow_spider").contains(m.kind)).forEach(Entity::discard);
            case "control_panel" -> LDStation.screen(p,pos,91);
            case "bloodstone" -> {effect(p,MobEffects.STRENGTH,200);effect(p,MobEffects.HUNGER,300);}
            case "replicating_crystal","red_ice" -> {p.setTicksFrozen(220);effect(p,MobEffects.SLOWNESS,180);}
            case "explosive_cactus" -> l.explode(null,pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5,2,Level.ExplosionInteraction.NONE);
            default -> {return InteractionResult.PASS;}
        }
        n.putLong("ldUse",l.getGameTime()+20);
        return InteractionResult.SUCCESS;
    }
    @Override protected void onPlace(BlockState state,Level level,BlockPos pos,BlockState prior,boolean moving){
        super.onPlace(state,level,pos,prior,moving);
        if(level instanceof ServerLevel l&&!prior.is(this)){
            if(key.equals("scp087_spawner"))l.scheduleTick(pos,this,10);
            if(key.equals("item_generator")&&isCenter(l,pos))l.scheduleTick(pos,this,600+l.random.nextInt(10)*20);
        }
    }
    private boolean isCenter(ServerLevel level,BlockPos pos){
        for(var dir:Direction.Plane.HORIZONTAL)if(!level.getBlockState(pos.relative(dir)).is(this))return false;
        return true;
    }
    @Override protected void tick(BlockState state,ServerLevel l,BlockPos pos,RandomSource random){
        if(key.equals("scp087_spawner")){
            var players=l.getEntitiesOfClass(Player.class,new AABB(pos).inflate(3,0,3).expandTowards(0,3,0),p->!p.isSpectator());
            if(!players.isEmpty()){
                var player=players.get(random.nextInt(players.size()));
                var behind=player.position().subtract(player.getLookAngle().multiply(1,0,1));
                var mob=Specimen.spawn(l,BlockPos.containing(behind),"ld_scp087-1",true);
                if(mob!=null){
                    mob.snapTo(behind.x,behind.y,behind.z,player.getYRot(),0);
                    l.setBlockAndUpdate(pos,tile("platform087").defaultBlockState());return;
                }
            }
            l.scheduleTick(pos,this,10);
        }else if(key.equals("item_generator")&&isCenter(l,pos)){
            l.scheduleTick(pos,this,600+random.nextInt(10)*20);
            int loaded=0;
            for(var entity:l.getAllEntities())if(++loaded>=300)return;
            var registry=net.minecraft.core.registries.BuiltInRegistries.ITEM;
            var item=registry.getRandom(random).orElseThrow().value();
            if(item==Items.AIR||item instanceof LockdownItem)return;
            var stack=new ItemStack(item);
            if(item instanceof PotionItem)stack=net.minecraft.world.item.alchemy.PotionContents.createItemStack(item,
                net.minecraft.core.registries.BuiltInRegistries.POTION.getRandom(random).orElseThrow());
            if(item==Items.ENCHANTED_BOOK){
                var ench=l.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).getRandom(random).orElseThrow();
                stack.enchant(ench,1+random.nextInt(ench.value().getMaxLevel()));
            }
            int depth=l.getBlockEntity(pos) instanceof LDStation station?station.holeDepth:0;
            var entity=new net.minecraft.world.entity.item.ItemEntity(l,pos.getX()+.5,pos.getY()+1.05,pos.getZ()+.5,stack);
            entity.lifespan=600;
            entity.setDeltaMovement(0,depth/22.0,0);
            l.addFreshEntity(entity);play(l,pos,"item_emerges");
        }
    }
    static final class Lamp extends LockdownBlock {
        Lamp(Properties p){super("ceiling_lamp",p);registerDefaultState(defaultBlockState().setValue(BlockStateProperties.LEVEL,15));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){super.createBlockStateDefinition(b);b.add(BlockStateProperties.LEVEL);}
        @Override protected InteractionResult useItemOn(ItemStack stack,BlockState s,Level level,BlockPos at,Player p,InteractionHand hand,BlockHitResult hit){
            if(!stack.is(get("screwdriver")))return InteractionResult.PASS;
            if(!level.isClientSide()){
                var state=s.cycle(BlockStateProperties.LEVEL);
                level.setBlockAndUpdate(at,state);tip(p,"Яркость · "+state.getValue(BlockStateProperties.LEVEL));
            }
            return InteractionResult.SUCCESS;
        }
    }
    static final class Beam extends LockdownBlock {
        Beam(Properties p){super("light_block",p.noCollision().replaceable().noLootTable());}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos pos,CollisionContext ctx){return Shapes.empty();}
        @Override protected RenderShape getRenderShape(BlockState s){return RenderShape.INVISIBLE;}
        @Override protected void tick(BlockState state,ServerLevel l,BlockPos pos,RandomSource random){
            if(l.players().stream().anyMatch(p->p.isAlive()&&p.isHolding(get("flashlight"))&&of(p).getLongOr("ldBeam",Long.MIN_VALUE)==pos.asLong()))
                l.scheduleTick(pos,this,20);
            else l.removeBlock(pos,false);
        }
    }
    static final class Preview extends LockdownBlock {
        Preview(String k,Properties props){super(k,props.noCollision().replaceable().noLootTable());}
        @Override protected VoxelShape getCollisionShape(BlockState s,BlockGetter l,BlockPos pos,CollisionContext ctx){return Shapes.empty();}
        @Override protected void tick(BlockState state,ServerLevel l,BlockPos pos,RandomSource random){l.removeBlock(pos,false);}
        @Override protected InteractionResult useItemOn(ItemStack stack,BlockState s,Level level,BlockPos at,Player p,InteractionHand hand,BlockHitResult hit){return InteractionResult.PASS;}
        @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos pos,Player p,BlockHitResult hit){return InteractionResult.PASS;}
    }
    static final class Reader extends LockdownBlock {
        static final IntegerProperty ACCESS=IntegerProperty.create("access",0,5);
        Reader(Properties p){super("card_reader",p);registerDefaultState(defaultBlockState().setValue(ACCESS,1).setValue(BlockStateProperties.POWERED,false));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){super.createBlockStateDefinition(b);b.add(ACCESS,BlockStateProperties.POWERED);}
        static void pulse(ServerLevel l,BlockPos at,BlockState state){
            l.setBlockAndUpdate(at,state.setValue(BlockStateProperties.POWERED,true));
            l.scheduleTick(at,state.getBlock(),60);
        }
        @Override protected boolean isSignalSource(BlockState s){return true;}
        @Override protected int getSignal(BlockState s,BlockGetter l,BlockPos pos,Direction d){return s.getValue(BlockStateProperties.POWERED)?15:0;}
        @Override protected int getDirectSignal(BlockState s,BlockGetter l,BlockPos pos,Direction d){return getSignal(s,l,pos,d);}
        @Override protected void tick(BlockState state,ServerLevel l,BlockPos pos,RandomSource random){
            l.setBlockAndUpdate(pos,state.setValue(BlockStateProperties.POWERED,false));
        }
        @Override protected InteractionResult useItemOn(ItemStack stack,BlockState s,Level level,BlockPos at,Player p,InteractionHand hand,BlockHitResult hit){
            if(stack.is(get("screwdriver"))&&level.mayInteract(p,at)){
                if(!level.isClientSide()){
                    var state=s.setValue(ACCESS,s.getValue(ACCESS)%5+1);
                    level.setBlockAndUpdate(at,state);tip(p,"Уровень допуска · "+state.getValue(ACCESS));
                }
                return InteractionResult.SUCCESS;
            }
            return super.useItemOn(stack,s,level,at,p,hand,hit);
        }
    }
    static class DoublePart extends LockdownBlock {
        DoublePart(String k,Properties props){super(k,props);registerDefaultState(defaultBlockState().setValue(UPPER,false));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){super.createBlockStateDefinition(b);b.add(UPPER);}
        private BlockPos pair(BlockPos pos,BlockState s){
            var dir=key.equals("desk")?s.getValue(FACING).getCounterClockWise():Direction.UP;
            return pos.relative(s.getValue(UPPER)?dir.getOpposite():dir);
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c){
            var s=super.getStateForPlacement(c);
            var pair=pair(c.getClickedPos(),s);
            return c.getLevel().isInWorldBounds(pair)&&c.getLevel().getBlockState(pair).canBeReplaced(c)?s:null;
        }
        @Override public void setPlacedBy(Level level,BlockPos pos,BlockState s,LivingEntity placer,ItemStack stack){
            level.setBlockAndUpdate(pair(pos,s),s.setValue(UPPER,true));
        }
        @Override protected void affectNeighborsAfterRemoval(BlockState s,ServerLevel l,BlockPos pos,boolean moved){
            var at=pair(pos,s);var other=l.getBlockState(at);
            if(other.is(this)&&other.getValue(UPPER)!=s.getValue(UPPER)&&pair(at,other).equals(pos))l.removeBlock(at,false);
        }
    }
    static final class Gate extends DoublePart {
        Gate(String k,Properties props){super(k,props);registerDefaultState(defaultBlockState().setValue(OPEN,false));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){super.createBlockStateDefinition(b);b.add(OPEN);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos pos,CollisionContext ctx){
            return s.getValue(OPEN)?Shapes.empty():panel(s,3);
        }
        @Override protected RenderShape getRenderShape(BlockState s){return s.getValue(OPEN)?RenderShape.INVISIBLE:RenderShape.MODEL;}
        @Override protected void tick(BlockState s,ServerLevel l,BlockPos pos,RandomSource random){
            if(!l.getEntitiesOfClass(LivingEntity.class,new AABB(pos)).isEmpty()){l.scheduleTick(pos,this,10);return;}
            l.setBlockAndUpdate(pos,s.setValue(OPEN,false));
            if(!s.getValue(UPPER))play(l,pos,"sliding_door_closed");
        }
    }
}
