package dev.sector17;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.registries.DeferredRegister;
import static dev.sector17.Profile.*;
import static dev.sector17.Sector.*;

final class SectorTests {
    static void register(IEventBus bus) {
        DeferredRegister<Consumer<GameTestHelper>> tests=DeferredRegister.create(Registries.TEST_FUNCTION,ID);
        tests.register("buildings",()->SectorTests::buildings);
        tests.register("archive",()->SectorTests::archive);
        tests.register("body",()->SectorTests::body);
        tests.register("mobs",()->SectorTests::mobs);
        tests.register("store",()->SectorTests::store);
        tests.register("portals",()->SectorTests::portals);
        tests.register("lockdown",()->SectorTests::lockdown);
        tests.register("blink",()->SectorTests::blink);
        tests.register("workshop",()->SectorTests::workshop);
        tests.register("grid",()->SectorTests::grid);
        tests.register("care",()->SectorTests::care);
        tests.register(bus);
    }
    static ServerPlayer player(GameTestHelper h) {
        var p=new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"Scout"));
        p.snapTo(h.absolutePos(new BlockPos(2,1,2)),0,0);
        return p;
    }
    static void grid(GameTestHelper h){
        var at=new BlockPos(2,1,2);
        var cam=at.east();var lamp=at.west();var door=at.south();
        h.setBlock(at,block("grid"));h.setBlock(cam,block("camera_bio"));
        h.setBlock(lamp,block("lamp"));h.setBlock(door,block("seal"));
        var l=h.getLevel();var ctrl=(Facility)l.getBlockEntity(h.absolutePos(at));
        h.assertTrue(ctrl!=null && ctrl.mode==Facility.Mode.ABANDONED,"initial outage");
        ctrl.transition(l,Facility.Mode.POWERED);
        h.assertTrue(h.getBlockState(cam).getValue(LabBlock.ACTIVE)&&h.getBlockState(lamp).getValue(LabBlock.ACTIVE),"grid supplies lamps and cameras");
        h.assertTrue(!h.getBlockState(door).getValue(LabBlock.ACTIVE),"closed until access granted");
        ctrl.opened=l.getGameTime()+20;ctrl.apply(l);
        h.assertTrue(h.getBlockState(door).getValue(LabBlock.ACTIVE),"access granted");
        ctrl.transition(l,Facility.Mode.LOCKDOWN);
        h.assertTrue(!h.getBlockState(cam).getValue(LabBlock.ACTIVE)&&!h.getBlockState(door).getValue(LabBlock.ACTIVE),"lockdown cuts feeds and closes seal");
        ctrl.eject(l,h.absolutePos(at));
        h.assertTrue(h.getBlockState(door).getValue(LabBlock.ACTIVE)&&!h.getBlockState(cam).getValue(LabBlock.ACTIVE),"emergency exit without power");
        ctrl.until=l.getGameTime();ctrl.tick(l);
        h.assertTrue(!h.getBlockState(door).getValue(LabBlock.ACTIVE),"reseal after reset");
        h.assertTrue(ctrl.mode==Facility.Mode.ABANDONED && ctrl.outages==1,"outage after alarm");
        h.succeed();
    }
    static void buildings(GameTestHelper h) {
        var manager=h.getLevel().getStructureManager();
        var names=new String[]{"quarantine","observatory","phase_lab","depot","factory","mountain"};
        for (int i=0;i<names.length;i++) {
            var t=manager.get(id(names[i])).orElseThrow();
            var place=new StructurePlaceSettings();
            String topic=TOPICS[i==4?2:i==5?1:i];
            h.assertTrue(!t.filterBlocks(BlockPos.ZERO,place,block("station_"+topic)).isEmpty(),"station "+names[i]);
            h.assertTrue(!t.filterBlocks(BlockPos.ZERO,place,block("camera_"+topic)).isEmpty(),"camera "+names[i]);
            h.assertTrue(java.util.Arrays.stream(EXHIBITS).anyMatch(k -> !t.filterBlocks(BlockPos.ZERO,place,block("scp_"+k)).isEmpty()),"SCP missing");
        }
        h.succeed();
    }
    static void archive(GameTestHelper h) {
        var p=player(h);
        var n=of(p);
        n.putInt("origin",2);
        int dash=java.util.stream.IntStream.range(0,Talents.NODES.size()).filter(i->Talents.NODES.get(i).key().equals("dash")).findFirst().orElseThrow();
        Talents.buy(p,dash);
        h.assertTrue(!n.getBooleanOr("dash",false),"branch should gate dash");
        var pos=new BlockPos(2,2,4);
        var at=h.absolutePos(pos);
        var camera=block("camera_optic");
        h.setBlock(pos,camera);
        Research.finish(p,at,camera);
        Research.finish(p,at,camera);
        h.assertTrue(p.getInventory().countItem(item("drive_optic"))==1,"one extraction");
        h.assertTrue(h.getBlockState(pos).is(block("camera_empty")),"camera empty");
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(item("drive_optic")));
        Research.finish(p,at,block("station_bio"));
        Talents.buy(p,0);Talents.buy(p,Talents.NODES.get(dash).parent());Talents.buy(p,dash);
        h.assertTrue(n.getBooleanOr("dash",false) && n.getBooleanOr("film1",false),"drive unlock");
        int score=n.getIntOr("points",0);
        Talents.buy(p,dash);
        h.assertTrue(score==n.getIntOr("points",0),"avoid duplicate purchase");
        h.succeed();
    }
    static void body(GameTestHelper h) {
        var p=player(h);
        var n=of(p);
        int base=stat(n,0);
        boost(p,0);boost(p,1000);boost(p,7200000);
        h.assertTrue(!n.getBooleanOr("heart",false),"expired dose");
        h.assertTrue(stat(n,0)==2*base,"double strength");
        int max=stamina(n),energy=energy(n);
        boost(p,7200001);
        h.assertTrue(stamina(n)==max/3 && energy(n)==energy/2,"failure penalties");
        n.putInt("failure",2399);p.setHealth(10);
        Profile.tick(p,n);p.heal(4);
        h.assertTrue(Math.abs(p.getHealth()-9.8f)<.01,"heart damage and heal cancellation");
        h.succeed();
    }
    static void mobs(GameTestHelper h) {
        for (var name:MOB_IDS) {
            var m=h.spawn(mobs.get(name).get(),2,1,3);
            h.assertTrue(m.isAlive() && m.kind.equals(name),name);
            m.discard();
        }
        h.succeed();
    }
    static void blink(GameTestHelper h) {
        var p=player(h);
        var guard=h.spawn(mobs.get("sentinel").get(),2,1,4);
        p.snapTo(h.absolutePos(new BlockPos(2,1,1)),0,0);
        h.assertTrue(guard.observedBy(p),"guardian should freeze under direct observation");
        of(p).putInt("blink",6);
        h.assertTrue(!guard.observedBy(p),"blink breaks observation");
        of(p).putInt("blink",0);
        h.setBlock(2,2,3,net.minecraft.world.level.block.Blocks.STONE);
        h.assertTrue(!guard.observedBy(p),"wall blocks sight");
        h.assertTrue(guard.getMaxHealth()==80,"173 health");
        h.assertTrue(!guard.hurtServer(h.getLevel(),p.damageSources().playerAttack(p),1),"173 ignores bare hands");
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(net.minecraft.world.item.Items.DIAMOND_PICKAXE));
        h.assertTrue(guard.hurtServer(h.getLevel(),p.damageSources().playerAttack(p),1),"173 vulnerable to diamond pickaxe");
        h.assertTrue(LockdownAI.mentions2521("SCP-2 5 2 1")&&LockdownAI.mentions2521("two FIVE two one")&&!LockdownAI.mentions2521("2512"),"2521 trigger");
        guard.discard();
        h.setBlock(2,2,3,net.minecraft.world.level.block.Blocks.AIR);
        var echo=h.spawn(mobs.get("echo").get(),2,1,5);
        echo.setYHeadRot(180);
        echo.setXRot(0);
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,echo.getEyePosition());
        h.assertTrue(echo.seesFace(p),"face must trigger alarm");
        var sight=new BlockPos(2,2,4);
        h.setBlock(sight,net.minecraft.world.level.block.Blocks.GLASS);
        h.assertTrue(echo.seesFace(p),"096 sees through glass");
        h.setBlock(sight,net.minecraft.world.level.block.Blocks.STONE);
        h.assertTrue(!echo.seesFace(p),"096 cannot see through stone");
        h.setBlock(sight,net.minecraft.world.level.block.Blocks.AIR);
        echo.setYHeadRot(0);
        h.assertTrue(!echo.seesFace(p),"back of head must be safe");
        echo.discard();
        h.succeed();
    }
    static void workshop(GameTestHelper h) {
        var p=player(h);
        var n=of(p);
        h.setBlock(2,2,4,block("station_bio"));
        p.addItem(new ItemStack(item("bandage")));
        p.addItem(new ItemStack(item("sample")));
        Research.craft(p,2);
        h.assertTrue(p.getInventory().countItem(item("sample"))==1,"locked recipe must not charge");
        for(int i=0;i<30;i++) {
            n.putInt("hold",6);
            FieldEvents.scan(p,n);
        }
        h.assertTrue(n.getIntOr("scan",0)==30 && !n.getBooleanOr("tech0",false),"early scan");
        p.setYHeadRot(180);
        FieldEvents.scan(p,n);
        h.assertTrue(n.getIntOr("scan",0)==0,"turn away cancels");
        p.setYHeadRot(0);
        for(int i=0;i<110;i++) {
            n.putInt("hold",6);
            FieldEvents.scan(p,n);
        }
        h.assertTrue(n.getBooleanOr("tech0",false),"scan should unlock recipe");
        Research.craft(p,2);
        Research.craft(p,2);
        h.assertTrue(p.getInventory().countItem(item("sample"))==0 && p.getInventory().countItem(item("serum"))==1,"one craft per ingredient set");
        h.succeed();
    }
    static void care(GameTestHelper h) {
        var p=player(h);
        var n=of(p);
        Integration.injury(p,false);
        h.assertTrue(n.getIntOr("fractures",0)!=0,"leg fracture");
        p.addItem(new ItemStack(item("bandage")));
        Gear.dress(p);
        h.assertTrue(n.getIntOr("fractures",0)==0,"treat most severe first");
        n.putBoolean("plague",true);heart(p);
        n.putBoolean("tech0",true);
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(item("serum")));
        item("serum").use(h.getLevel(),p,InteractionHand.MAIN_HAND);
        h.assertTrue(!n.contains("heart") && !n.contains("plague"),"serum");
        h.succeed();
    }
    static void lockdown(GameTestHelper h) {
        var l=h.getLevel();
        h.assertTrue(Lockdown.DATA.tokens().size()==77,"token catalog");
        long recipes=l.getServer().getRecipeManager().getRecipes().stream()
            .filter(r->r.id().identifier().toString().startsWith("scpsurvival:lockdown/")).count();
        h.assertTrue(recipes==314,"expected 314 Lockdown recipes, found "+recipes);
        for(var site:java.util.List.of("facility_original","facility_cb","facility_flooded")){
            var t=LockdownRooms.template(l,"generated/"+site);
            h.assertTrue(t!=null&&t.getSize().getX()>=40,"load "+site);
        }
        for(var number:Lockdown.DATA.rooms()){
            var room=LockdownRooms.template(l,number);
            h.assertTrue(room!=null && room.getSize().getY()>0,"read chamber "+number);
        }
        for(var name:Lockdown.DATA.mobs().keySet()){
            var m=h.spawn(mobs.get(name).get(),2,1,2);
            h.assertTrue(m.isAlive() && m.kind.equals(name),"spawn "+name);
            var stats=Lockdown.STATS.get(name);
            h.assertTrue(stats!=null&&m.getMaxHealth()==(float)Math.min(1024,stats.health()),"Lockdown health "+name);
            h.assertTrue(m.getAttributeBaseValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)==stats.damage(),"damage "+name);
            m.discard();
        }
        var door=new BlockPos(3,1,3);
        h.setBlock(door,Lockdown.tile("sliding_door"));
        h.setBlock(door.east(),Lockdown.tile("card_reader").defaultBlockState().setValue(LockdownBlock.Reader.ACCESS,3));
        LockdownBlock.open(l,h.absolutePos(door),1,2);
        h.assertTrue(!h.getBlockState(door).getValue(LockdownBlock.OPEN),"deny low clearance");
        LockdownBlock.open(l,h.absolutePos(door),1,3);
        h.assertTrue(h.getBlockState(door).getValue(LockdownBlock.OPEN),"card opens gate");
        var p=player(h);
        var printPos=new BlockPos(6,1,3);
        h.setBlock(printPos,Lockdown.tile("document_machine"));
        var printer=(LDStation)l.getBlockEntity(h.absolutePos(printPos));
        var menu=new LDMenu(1,p.getInventory(),printer,true);
        printer.inventory.setItem(0,new ItemStack(Lockdown.get("token_shy_guy")));
        printer.inventory.setItem(1,new ItemStack(Lockdown.get("blank_document"),2));
        h.assertTrue(menu.clickMenuButton(p,0)&&!menu.clickMenuButton(p,0),"print once");
        h.assertTrue(printer.inventory.getItem(2).is(Lockdown.get("document_euclid"))&&printer.inventory.getItem(1).getCount()==1,"096 document");
        var device=new ItemStack(Lockdown.get("flashlight"));device.setDamageValue(11000);
        var charge=new Recharge(net.minecraft.world.item.crafting.CraftingBookCategory.MISC);
        var input=net.minecraft.world.item.crafting.CraftingInput.of(2,1,java.util.List.of(device,new ItemStack(Lockdown.get("battery"))));
        h.assertTrue(charge.assemble(input,l.registryAccess()).getDamageValue()==7000&&device.getDamageValue()==11000,"battery adds 4000 charge");
        var reader=h.absolutePos(door.east());
        LockdownBlock.Reader.pulse(l,reader,l.getBlockState(reader));
        h.assertTrue(l.getBlockState(reader).getSignal(l,reader,net.minecraft.core.Direction.EAST)==15,"card reader output");
        h.assertTrue(LDStation.choices().stream().anyMatch(x->x.stack().is(net.minecraft.world.item.Items.WATER_BUCKET)),"294 water");
        for(var fluid:LockdownFluids.ALL.values()){
            var state=fluid.block.get().defaultBlockState().getFluidState();
            h.assertTrue(state.isSource()&&state.getType()==fluid.source.get(),"source "+fluid.key);
            h.assertTrue(fluid.source.get().getBucket()==fluid.bucket.get(),"bucket "+fluid.key);
            boolean allowed=!java.util.Set.of("red_liquid","fountain_of_youth_liquid").contains(fluid.key);
            h.assertTrue(LDStation.choices().stream().anyMatch(x->x.stack().is(fluid.bucket.get()))==allowed,"294 "+fluid.key);
            var source=h.absolutePos(new BlockPos(6,3,6));
            l.setBlockAndUpdate(source,fluid.block.get().defaultBlockState());
            state.tick(l,source,l.getBlockState(source));
            h.assertTrue(l.getFluidState(source.below()).getType()==fluid.flowing.get(),"flow "+fluid.key);
            h.assertTrue(fluid.block.get().pickupBlock(p,l,source,l.getBlockState(source)).is(fluid.bucket.get()),"collect "+fluid.key);
            l.removeBlock(source.below(),false);
        }
        var shaft=new LockdownShafts();
        shaft.hole(new BlockPos(0,66,0));
        h.assertTrue(shaft.plan.size()==549&&shaft.plan.values().stream().filter(s->s.is(Lockdown.tile("item_generator"))).count()==9,"1437 shaft and ejectors");
        for(var direction:net.minecraft.core.Direction.Plane.HORIZONTAL){
            var stair=new LockdownShafts();
            stair.stairs(new BlockPos(0,66,0),direction);
            h.assertTrue(stair.plan.values().stream().filter(s->s.is(Lockdown.tile("scp087_spawner"))).count()==1,"087 bottom trigger");
            h.assertTrue(stair.plan.values().stream().anyMatch(s->s.is(net.minecraft.world.level.block.Blocks.CHEST)),"087 chest");
        }
        var panel=new BlockPos(7,1,7);
        h.setBlock(panel,Lockdown.tile("control_panel").defaultBlockState().setValue(LockdownBlock.FACING,net.minecraft.core.Direction.EAST));
        var at=h.absolutePos(panel);
        var station=(LDStation)l.getBlockEntity(at);
        station.mode=3;
        LDStation.drop(l,at.north(5),new ItemStack(net.minecraft.world.item.Items.APPLE,2));
        station.start(l);
        h.assertTrue(station.remaining==60&&station.result.is(net.minecraft.world.item.Items.GOLDEN_APPLE),"914 apples");
        for(int i=0;i<60;i++)station.step(l);
        h.assertTrue(!l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(at.south(5)),
            x->x.getItem().is(net.minecraft.world.item.Items.GOLDEN_APPLE)&&x.getItem().getCount()==2).isEmpty(),"914 output cabin");
        h.assertTrue(Clockworks.output(new ItemStack(Lockdown.get("level1card")),3).isEmpty(),"914 no invented upgrades");
        h.assertTrue(Clockworks.output(new ItemStack(Lockdown.get("level5card")),0).getCount()==3,"914 card diamonds");
        h.assertTrue(Clockworks.output(new ItemStack(net.minecraft.world.item.Items.EMERALD_ORE),1).getCount()==40,"914 emerald ore");
        h.assertTrue(Clockworks.output(new ItemStack(net.minecraft.world.item.Items.GOLDEN_SHOVEL),0).is(net.minecraft.world.item.Items.GOLD_INGOT),"914 shovel");
        h.assertTrue(Clockworks.output(new ItemStack(net.minecraft.world.item.Items.DIAMOND_LEGGINGS),1).getCount()==7,"914 armor");
        var tool=new ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE);
        h.assertTrue(Clockworks.output(tool,0).getCount()==27,"914 recovers nuggets");
        h.assertTrue(Clockworks.output(tool,1).getCount()==3,"914 recovers ingots");
        h.assertTrue(Clockworks.output(tool,2).isEmpty(),"914 refuses unsupported item");
        tool.setDamageValue(80);
        h.assertTrue(Clockworks.output(tool,1).isEmpty(),"914 damage mismatch");
        var repaired=Clockworks.output(tool,3);
        h.assertTrue(repaired.is(tool.getItem())&&!repaired.isDamaged()&&tool.isDamaged(),"914 repairs a copy");
        h.assertTrue(LockdownRooms.template(l,"dimension106/room")!=null,"106 arrival");
        var ammo=new ItemStack(Lockdown.get("tranq_arrow"));
        h.assertTrue(ammo.is(net.minecraft.tags.ItemTags.ARROWS),"tranquilizer is bow ammunition");
        var arrow=((net.minecraft.world.item.ArrowItem)ammo.getItem()).createArrow(l,ammo,p,null);
        var subject=h.spawn(mobs.get("ld_scp682").get(),4,1,4);
        float hp=subject.getHealth();
        subject.hurtServer(l,l.damageSources().arrow(arrow,p),5);
        h.assertTrue(subject.getHealth()==hp&&subject.getPersistentData().getLongOr("ldSedated",0)>l.getGameTime(),"tranquilizer stops SCP-682 without damage");
        subject.discard();
        h.succeed();
    }
    static void store(GameTestHelper h){
        var level=h.getLevel();var p=player(h);
        var origin=h.absolutePos(new BlockPos(0,0,0));
        Store.room(level,origin,0,true);
        h.assertTrue(Expeditions.safe(level,origin.offset(8,1,8)),"store landing");
        h.assertTrue(level.getBlockState(origin.offset(8,1,3)).is(block("scp_3008")),"store exit");
        h.assertTrue(level.getBlockState(origin.offset(5,8,1)).getBlock() instanceof Store.Strip,"3008 lights");
        for(var dir:net.minecraft.core.Direction.Plane.HORIZONTAL){
            var start=Store.threshold(dir);
            for(var cell:Store.AISLE){
                var pos=start.relative(dir,cell.z()).relative(dir.getClockWise(),cell.x());
                h.assertTrue((pos.getX()>>4)==dir.getStepX()&&(pos.getZ()>>4)==dir.getStepZ(),"entrance stays within chunk");
            }
        }
        var facade=level.getStructureManager().get(id("storefront")).orElseThrow();
        h.assertTrue(facade.filterBlocks(BlockPos.ZERO,new StructurePlaceSettings(),block("scp_3008")).size()==35,"entrance portal");
        var patient=Specimen.reanimate(level,p);
        h.assertTrue(patient!=null&&patient.getType()==mobs.get("ld_plague_zombie").get()&&patient.isShiftKeyDown(),"049 conversion and rise");
        h.assertTrue(patient.getPersistentData().getStringOr("patient","").equals(p.getStringUUID()),"049 patient identity");
        patient.discard();
        for(String sound:Store.sounds)h.assertTrue(Lockdown.sound(sound)!=null,"sound "+sound);
        h.succeed();
    }
    static void portals(GameTestHelper h) {
        var level=h.getLevel();
        for (var store:java.util.List.of(true,false)) {
            var origin=h.absolutePos(new BlockPos(store?0:16,0,0));
            h.assertTrue(Expeditions.placeRoom(level,origin,store,0,true,false),"room placement");
            h.assertTrue(level.getBlockState(origin.offset(8,1,3)).is(block(store?"scp_3008":"scp_167")),"return gate");
            h.assertTrue(Expeditions.safe(level,origin.offset(8,1,8)),"safe arrival");
        }
        h.succeed();
    }
}
