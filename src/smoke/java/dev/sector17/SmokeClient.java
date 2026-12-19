package dev.sector17;

import net.minecraft.client.*;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.*;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid=Sector.ID,value=Dist.CLIENT)
public class SmokeClient {
    static boolean started;
    static int ticks,age;
    static volatile boolean ready;
    static String code="SectorSmoke-"+System.currentTimeMillis();
    static void report(String s) {System.out.println("S17_CHECK "+s);}
    static void shot(Minecraft mc,String key) {
        Screenshot.grab(mc.gameDirectory,key+".png",mc.getMainRenderTarget(),1, x->report(x.getString()));
    }
    static void prepare(ServerPlayer p) {
        var l=p.level();
        report("dimensions "+l.getServer().levelKeys());
        Expeditions.locate(p);
        var pos=p.blockPosition().offset(-12,30,6);
        l.getStructureManager().get(Sector.id("quarantine")).orElseThrow().placeInWorld(l,pos,pos,new StructurePlaceSettings(),l.random,2);
        p.getAbilities().flying=true;
        p.onUpdateAbilities();
        p.teleportTo(pos.getX()+12.5,pos.getY()+9,pos.getZ()-17);
        p.connection.teleport(p.getX(),p.getY(),p.getZ(),0,7);
        Profile.of(p).putLong("landing",pos.asLong());
        ready=true;
    }
    static void survey(ServerPlayer p) {
        var l=p.level();
        var n=Profile.of(p);
        var loc=new BlockPos(n.getIntOr("labX",0),n.getIntOr("labY",0),n.getIntOr("labZ",0));
        report("lab "+loc);
        int count=0,containers=0;
        for(var pos:BlockPos.betweenClosed(loc.offset(-14,-9,-14),loc.offset(14,9,14))){
            if(l.getBlockState(pos).getBlock() instanceof LabBlock) count++;
            if(l.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity box
                && box.getLootTable()!=null && box.getLootTable().identifier().getNamespace().equals(Sector.ID)) {
                box.unpackLootTable(p);
                if(!box.isEmpty())containers++;
            }
        }
        report("natural blocks "+count+", filled containers "+containers);
    }
    @SubscribeEvent public static void test(ClientTickEvent.Post e) {
        if(!Boolean.getBoolean("sector.smoke"))return;
        Minecraft mc=Minecraft.getInstance();
        if (++age%400==0)report("status "+age+" "+mc.screen+" "+ticks);
        if(age>3300){report("timeout");mc.stop();return;}
        if(!started && mc.screen instanceof TitleScreen && mc.getOverlay()==null){
            started=true;
            var config=WorldDataConfiguration.DEFAULT;
            report("create "+code);
            mc.createWorldOpenFlows().createFreshLevel(code,new LevelSettings(code,GameType.CREATIVE,false,Difficulty.NORMAL,true,
                new GameRules(config.enabledFeatures()),config),new WorldOptions(371924,true,false),WorldPresets::createNormalWorldDimensions,mc.screen);
            return;
        }
        var server=mc.getSingleplayerServer();
        if(!started || server==null || !server.getWorldData().getLevelName().equals(code) || mc.player==null || mc.level==null || mc.getOverlay()!=null)return;
        if(ticks==1 && !ready)return;
        var id=mc.player.getUUID();
        if(ticks%40==0)report("phase "+ticks+" "+mc.level.dimension()+" "+mc.player.position());
        if(ticks>=155 && ticks<=260 && ticks%3==0)FieldClient.send(1);
        switch(ticks++) {
            case 0 -> server.execute(()->prepare(server.getPlayerList().getPlayer(id)));
            case 40 -> {mc.options.hideGui=true;mc.setScreen(null);}
            case 50 -> server.execute(()->survey(server.getPlayerList().getPlayer(id)));
            case 60 -> {shot(mc,"lab");mc.options.hideGui=false;}
            case 70 -> mc.setScreen(new Tablet(1));
            case 80 -> shot(mc,"profile");
            case 90 -> {FieldClient.send(12);mc.setScreen(null);}
            case 99 -> mc.setScreen(new Tablet(1));
            case 110 -> shot(mc,"field");
            case 120 -> {var t=new Tablet(1);t.go(3);mc.setScreen(t);}
            case 130 -> shot(mc,"archive");
            case 138 -> {mc.setScreen(null);server.execute(()->{
                var p=server.getPlayerList().getPlayer(id);
                var a=BlockPos.of(Profile.of(p).getLongOr("landing",0));
                p.connection.teleport(a.getX()+5.5,a.getY()+7,a.getZ()+5.9,180,3);
            });}
            case 200 -> shot(mc,"terminal");
            case 265 -> {report("station "+FieldClient.flag("tech0"));shot(mc,"craft");}
            case 270 -> {mc.setScreen(null);FieldClient.send(2);FieldClient.send(20);}
            case 275 -> {FieldClient.send(23);var t=new Tablet(1);t.go(1);mc.setScreen(t);}
            case 289 -> shot(mc,"tree");
            case 300 -> {mc.setScreen(null);server.execute(()->Expeditions.travel(server.getPlayerList().getPlayer(id),true));}
            case 340 -> mc.options.hideGui=true;
            case 360 -> shot(mc,"store");
            case 370 -> FieldClient.send(32);
            case 420 -> server.execute(()->Expeditions.travel(server.getPlayerList().getPlayer(id),false));
            case 475 -> shot(mc,"maze");
            case 480 -> {mc.options.hideGui=false;FieldClient.send(32);}
            case 540 -> {report("end "+mc.level.dimension()+" origin "+FieldClient.value("origin")+" roll "+FieldClient.flag("roll"));
                mc.disconnectFromWorld(net.minecraft.client.multiplayer.ClientLevel.DEFAULT_QUIT_MESSAGE);}
        }
    }
    @SubscribeEvent public static void finish(net.neoforged.neoforge.client.event.ClientTickEvent.Pre e){
        if(ticks>540 && Boolean.getBoolean("sector.smoke")) Minecraft.getInstance().stop();
    }
}
