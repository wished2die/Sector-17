package dev.sector17;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.registries.DeferredRegister;
import static dev.sector17.Profile.*;
import static dev.sector17.Sector.*;

final class SectorTests {
    static void register(IEventBus bus) {
        DeferredRegister<Consumer<GameTestHelper>> tests=DeferredRegister.create(Registries.TEST_FUNCTION,ID);
        tests.register("store",()->SectorTests::store);
        tests.register("lockdown",()->SectorTests::lockdown);
        tests.register("buildings",()->SectorTests::buildings);
        tests.register("archive",()->SectorTests::archive);
        tests.register("body",()->SectorTests::body);
        tests.register("mobs",()->SectorTests::mobs);
        tests.register("portals",()->SectorTests::portals);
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
    static void store(GameTestHelper h){
        var level=h.getLevel();
        var facade=level.getStructureManager().get(id("storefront")).orElseThrow();
        h.assertTrue(facade.filterBlocks(BlockPos.ZERO,new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings(),
            block("scp_3008")).size()==35,"storefront is an automatic portal");
        h.assertTrue(facade.getSize().equals(new net.minecraft.core.Vec3i(45,22,39)),"compact roof and parking lot template");
        h.assertTrue(!facade.filterBlocks(BlockPos.ZERO,new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings(),
            net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.parse("factory_blocks:rust_plates"))).isEmpty(),
            "storefront uses Factory Blocks");
        var set=level.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET)
            .getOrThrow(ResourceKey.create(Registries.STRUCTURE_SET,id("storefront"))).value();
        h.assertTrue(set.placement() instanceof net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement spread
            && spread.spacing()==80,"storefront uses rare placement");
        h.assertTrue(Store.decor.size()==23,"storefront block registry");
        h.succeed();
    }
    static void lockdown(GameTestHelper h){
        h.assertTrue(ArchiveCatalog.files().size()>Manual.FILES.length,"archive includes the expanded SCP catalog");
        h.assertTrue("049".equals(ArchiveCatalog.id(id("scp_049"))),"archive normalizes SCP numbers");
        h.assertTrue("3008-2".equals(ArchiveCatalog.id(id("employee"))),"employee dossier is separate from the store");
        var archiveProgress=new net.minecraft.nbt.CompoundTag();
        h.assertTrue(!ArchiveCatalog.known(archiveProgress,"096"),"undiscovered dossier remains closed");
        archiveProgress.putBoolean("ld_096",true);
        h.assertTrue(ArchiveCatalog.known(archiveProgress,"096"),"legacy discovery opens the dossier");
        h.assertTrue(Lockdown.DATA.mobs().containsKey("echo"),"SCP-096 key remains registered");
        h.assertTrue(Lockdown.DATA.mobs().keySet().stream().allMatch(mobs::containsKey),"legacy entity registry");
        for(var name:java.util.List.of("SCP096Walking","SCP096Sitting","SCP096Crying","SCP096Hunting"))
            h.assertTrue(Lockdown.read("models/"+name,com.google.gson.JsonObject.class).has("parts"),"missing pose "+name);
        h.succeed();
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
    static void ultimateIntegration(GameTestHelper h) {
        var registry = h.getLevel().registryAccess();
        var sets = registry.lookupOrThrow(Registries.STRUCTURE_SET);
        h.assertTrue(sets.get(ResourceKey.create(Registries.STRUCTURE_SET,id("sector"))).isEmpty()
            && sets.get(ResourceKey.create(Registries.STRUCTURE_SET,id("highland"))).isEmpty(),
            "old structures have no automatic placement");
        var labs = registry.lookupOrThrow(Registries.STRUCTURE).getOrThrow(Expeditions.LABS);
        h.assertTrue(labs.size()==6 && labs.stream().allMatch(holder ->
            holder.unwrapKey().orElseThrow().identifier().getNamespace().equals(UltimateContent.MOD_ID)),
            "tablet targets six Ultimate facilities");

        var player = player(h);
        h.assertTrue(UltimateContent.clearance(player)==0,"starts without clearance");
        var thirdLevel = BuiltInRegistries.ITEM.getValue(
            Identifier.fromNamespaceAndPath(UltimateContent.MOD_ID,"level_3_keycard"));
        player.addItem(new ItemStack(thirdLevel));
        h.assertTrue(UltimateContent.clearance(player)==3,"Ultimate card opens old level 3 reader");
        player.getInventory().clearContent();
        player.addItem(new ItemStack(item("card2")));
        h.assertTrue(UltimateContent.clearance(player)==2,"old level 2 card preserved");
        var level = h.getLevel();
        var params = new LootParams.Builder(level)
            .withParameter(LootContextParams.ORIGIN,player.position()).create(LootContextParamSets.CHEST);
        var loot = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE,
            Identifier.fromNamespaceAndPath(UltimateContent.MOD_ID,"loot1"))).getRandomItems(params,17L);
        h.assertTrue(loot.stream().anyMatch(stack -> java.util.Arrays.stream(Facility.NOTES)
            .anyMatch(note -> stack.is(item(note)))), "Ultimate container supplies an archive document");
        var ultimateChest = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(
            Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath(UltimateContent.MOD_ID,"loot1")));
        var found = new java.util.HashSet<net.minecraft.world.item.Item>();
        for (long seed = 1; seed <= 512; seed++) {
            for (var stack : ultimateChest.getRandomItems(params, seed)) {
                found.add(stack.getItem());
            }
        }
        for (String exhibit : UltimateContent.RECOVERABLE_EXHIBITS) {
            h.assertTrue(found.contains(item(exhibit)), "Ultimate loot supplies " + exhibit);
            var position = new BlockPos(3,1,2);
            var state = block(exhibit).defaultBlockState();
            h.setBlock(position, state);
            var absolute = h.absolutePos(position);
            h.assertTrue(state.getDestroySpeed(level, absolute) >= 0, "exhibit can be dismantled " + exhibit);
            var drops = net.minecraft.world.level.block.Block.getDrops(state, level, absolute, null);
            h.assertTrue(drops.stream().anyMatch(stack -> stack.is(item(exhibit))), "exhibit drops itself " + exhibit);
        }
        for (String device : java.util.List.of("grid", "reader", "seal", "locker")) {
            h.assertTrue(level.getServer().getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, id(device))).isPresent(),
                "craftable facility device " + device);
        }
        var extractor = new BlockPos(3,1,2);
        h.setBlock(extractor, block("scp_158"));
        h.spawn(net.minecraft.world.entity.EntityType.ZOMBIE, new BlockPos(4,1,2));
        player.addItem(new ItemStack(net.minecraft.world.item.Items.GLASS_BOTTLE));
        Anomalies.use(player, h.absolutePos(extractor), "158");
        h.assertTrue(Research.has(player, item("soul"), 1), "SCP-158 extracts a soul");
        mobs.forEach((key, type) -> {
            String eggId = key + "_spawn_egg";
            var egg = item(eggId);
            h.assertTrue(egg instanceof net.minecraft.world.item.SpawnEggItem spawnEgg
                && spawnEgg.spawnsEntity(new ItemStack(egg), type.get()), "spawn egg for " + key);
            h.assertTrue(!UltimateContent.legacyOnly(eggId), "spawn egg visible in creative and JEI for " + key);
        });
    }
    static void archive(GameTestHelper h) {
        ultimateIntegration(h);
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
        guard.discard();
        h.setBlock(2,2,3,net.minecraft.world.level.block.Blocks.AIR);
        var echo=h.spawn(mobs.get("echo").get(),2,1,5);
        echo.setYHeadRot(180);
        echo.setXRot(0);
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,echo.getEyePosition());
        h.assertTrue(echo.seesFace(p),"face must trigger alarm");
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
