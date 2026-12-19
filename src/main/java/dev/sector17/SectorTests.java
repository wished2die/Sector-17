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
        tests.register("portals",()->SectorTests::portals);
        tests.register("blink",()->SectorTests::blink);
        tests.register("workshop",()->SectorTests::workshop);
        tests.register("care",()->SectorTests::care);
        tests.register(bus);
    }
    static ServerPlayer player(GameTestHelper h) {
        var p=new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"Scout"));
        p.snapTo(h.absolutePos(new BlockPos(2,1,2)),0,0);
        return p;
    }
    static void buildings(GameTestHelper h) {
        var manager=h.getLevel().getStructureManager();
        var names=new String[]{"quarantine","observatory","phase_lab","depot","factory"};
        for (int i=0;i<names.length;i++) {
            var t=manager.get(id(names[i])).orElseThrow();
            var place=new StructurePlaceSettings();
            String topic=TOPICS[i==4?2:i];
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
        unlock(p,1);unlock(p,4);
        h.assertTrue(!n.getBooleanOr("dash",false),"research should gate dash");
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
        unlock(p,4);
        h.assertTrue(n.getBooleanOr("dash",false) && n.getBooleanOr("film1",false),"drive unlock");
        int score=n.getIntOr("points",0);
        unlock(p,4);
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
        n.putInt("legs",1);n.putInt("body",2);
        p.addItem(new ItemStack(item("bandage")));
        Gear.dress(p);
        h.assertTrue(n.getIntOr("legs",0)==1 && n.getIntOr("body",0)==1,"treat most severe first");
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
