package dev.sector17;

import net.minecraft.client.*;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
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
    static Specimen subject;
    static int ticks,age,titleWait,menuStage,finalStage;
    static volatile boolean ready;
    static String code="SectorSmoke-"+System.currentTimeMillis();
    static void report(String s) {System.out.println("S17_CHECK "+s);}
    static void shot(Minecraft mc,String key) {
        Screenshot.grab(mc.gameDirectory,key+".png",mc.getMainRenderTarget(),1, x->report(x.getString()));
    }
    static void clickMenuButton(String label) {
        var client = Minecraft.getInstance();
        for (var element : client.screen.children()) {
            if (!(element instanceof AbstractWidget widget) || !widget.getMessage().getString().equals(label)) continue;
            var click = new MouseButtonEvent(widget.getX() + widget.getWidth() / 2.0,
                widget.getY() + widget.getHeight() / 2.0, new MouseButtonInfo(0, 0));
            if (!widget.mouseClicked(click, false)) throw new IllegalStateException("Disabled menu button: " + label);
            return;
        }
        throw new IllegalStateException("Menu button not found: " + label);
    }
    static void prepare(ServerPlayer p) {
        var l=p.level();
        report("dimensions "+l.getServer().levelKeys());
        Expeditions.locate(p);
        var pos=p.blockPosition().offset(-12,30,6);
        l.getStructureManager().get(Sector.id("quarantine")).orElseThrow().placeInWorld(l,pos,pos,new StructurePlaceSettings(),l.random,2);
        p.getAbilities().flying=true;
        p.onUpdateAbilities();
        p.teleportTo(pos.getX()+15.5,pos.getY()+13,pos.getZ()+11.5);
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
        mc.options.pauseOnLostFocus = false;
        if (++age%400==0)report("status "+age+" "+mc.screen+" "+ticks);
        if(age>3300){report("timeout");mc.stop();return;}
        if (!started && mc.getOverlay()==null && mc.screen instanceof net.minecraft.client.gui.screens.AccessibilityOnboardingScreen onboarding) {
            onboarding.onClose();
            return;
        }
        if(!started && mc.getOverlay()==null && mc.screen!=null){
            if(++titleWait<15)return;
            if (!(mc.screen instanceof SectorMenu)) return;
            if (menuStage == 0) {
                var labels = mc.screen.children().stream().filter(AbstractWidget.class::isInstance)
                    .map(AbstractWidget.class::cast).map(w -> w.getMessage().getString()).toList();
                if (!labels.equals(java.util.List.of("Играть","Архив данных","Настройки","Feedback","Выйти")))
                    throw new IllegalStateException("Incorrect title labels: "+labels);
                shot(mc,"title");
                clickMenuButton("Feedback");
                if (!(mc.screen instanceof net.minecraft.client.gui.screens.ConfirmLinkScreen))
                    throw new IllegalStateException("Feedback should confirm an external link");
                mc.setScreen(new SectorMenu());
                clickMenuButton("Играть");
                shot(mc,"play");
                clickMenuButton("Мультиплеер");
                if (!(mc.screen instanceof net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen))
                    throw new IllegalStateException("Multiplayer not opened");
                mc.screen.onClose();
                clickMenuButton("Одиночная игра");
                if (!(mc.screen instanceof net.minecraft.client.gui.screens.worldselection.SelectWorldScreen))
                    throw new IllegalStateException("Singleplayer not opened");
                mc.setScreen(new SectorMenu());
                clickMenuButton("Настройки");
                if (!(mc.screen instanceof net.minecraft.client.gui.screens.options.OptionsScreen))
                    throw new IllegalStateException("Options not opened");
                mc.screen.onClose();
                clickMenuButton("Архив данных");
                if (MenuArchive.read(mc).isEmpty() && mc.screen.children().stream().filter(AbstractWidget.class::isInstance).map(AbstractWidget.class::cast)
                    .anyMatch(w->w.getMessage().getString().startsWith("SCP-")))
                    throw new IllegalStateException("Undiscovered dossiers appear on a fresh profile");
                var locked = mc.screen.children().stream().filter(AbstractWidget.class::isInstance)
                    .map(AbstractWidget.class::cast).anyMatch(w->w.getMessage().getString().equals("SCP - ???")&&!w.active);
                if(!locked)throw new IllegalStateException("Missing locked placeholders");
                mc.screen.onClose();
                report("title labels, Feedback, Play, Options and locked archive verified");
                menuStage++;
                return;
            }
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
            case 32 -> {report("origin screen "+mc.screen);shot(mc,"origins");}
            case 40 -> {mc.options.hideGui=true;mc.setScreen(null);}
            case 41 -> server.execute(() -> {
                var player = server.getPlayerList().getPlayer(id);
                int count = player.getInventory().countItem(Sector.item("guide"));
                if (count != 1) throw new IllegalStateException("Expected one first-login guide, found " + count);
                new FieldEvents().login(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent(player));
                if (player.getInventory().countItem(Sector.item("guide")) != 1) {
                    throw new IllegalStateException("Repeated login duplicated the guide");
                }
                Sector.item("guide").use(player.level(), player, net.minecraft.world.InteractionHand.MAIN_HAND);
                report("guide issued once");
            });
            case 48 -> {
                if (!(mc.screen instanceof com.klikli_dev.modonomicon.client.gui.book.entry.BookEntryDoublePageScreen page)) {
                    throw new IllegalStateException("Guide item did not open a double-page Modonomicon screen: " + mc.screen);
                }
                report("guide opened as double page " + page.getCurrentPageNumber());
                shot(mc, "guidebook");
                page.goToPage(2, true);
            }
            case 52 -> {shot(mc, "guidebook-next");mc.setScreen(null);}
            case 50 -> server.execute(()->survey(server.getPlayerList().getPlayer(id)));
            case 60 -> {shot(mc,"lab");mc.options.hideGui=false;}
            case 70 -> {mc.options.hideGui=true;mc.setScreen(new Tablet(1));}
            case 80 -> shot(mc,"profile");
            case 90 -> {
                FieldClient.send(100);mc.setScreen(null);
                server.execute(()->{
                    var player=server.getPlayerList().getPlayer(id);
                    var layer=io.github.apace100.origins.origin.OriginLayers.getLayers().iterator().next();
                    report("origins "+layer.getOrigins());
                    io.github.apace100.origins.registry.ModComponents.get(player).setOrigin(layer,io.github.apace100.origins.origin.OriginRegistry.get(Sector.id("medic")));
                    Integration.sync(player);
                    report("role "+Profile.of(player).getIntOr("origin",0));
                    Integration.injury(player,true);
                    report("fracture "+Profile.of(player).getIntOr("fractures",0));
                    Gear.dress(player);
                    report("dressed "+Profile.of(player).getIntOr("fractures",0));
                });
            }
            case 99 -> mc.setScreen(new Tablet(2));
            case 110 -> shot(mc,"field");
            case 120 -> {var t=new Tablet(1);t.entry=2;t.go(3);mc.setScreen(t);}
            case 130 -> shot(mc,"archive");
            case 138 -> mc.setScreen(new Tablet(10));
            case 146 -> shot(mc,"document");
            case 150 -> {
                mc.options.hideGui=false;mc.setScreen(null);
                server.execute(()->{
                    var p=server.getPlayerList().getPlayer(id);
                    var a=BlockPos.of(Profile.of(p).getLongOr("landing",0));
                    var f=Facility.nearby(p.level(),a.offset(15,13,11));
                    if(f!=null){
                        report("grid "+f.mode+" units "+f.units.size()+" cameras "+f.channels.size());
                        f.transition(p.level(),Facility.Mode.POWERED);
                        report("lights "+f.units.stream().filter(u->p.level().getBlockState(u).getValue(LabBlock.ACTIVE)).count());
                    }
                    p.connection.teleport(a.getX()+6.5,a.getY()+13,a.getZ()+5.9,180,4);
                });
            }
            case 200 -> {shot(mc,"terminal");server.execute(()->{var p=server.getPlayerList().getPlayer(id);report("target "+FieldEvents.target(p)+" progress "+Profile.of(p).getIntOr("scan",0));});}
            case 265 -> {report("station "+FieldClient.flag("tech0"));shot(mc,"craft");}
            case 270 -> {
                mc.setScreen(null);mc.options.hideGui=true;
                server.execute(()->{
                    var p=server.getPlayerList().getPlayer(id);
                    var a=BlockPos.of(Profile.of(p).getLongOr("landing",0));
                    p.connection.teleport(a.getX()+15.5,a.getY()+13,a.getZ()+11.5,0,4);
                });
            }
            case 276 -> mc.setScreen(new Tablet(1));
            case 277 -> ((Tablet)mc.screen).go(7);
            case 284 -> shot(mc,"live");
            case 288 -> mc.setScreen(null);
            case 290 -> server.execute(()->{
                var p=server.getPlayerList().getPlayer(id);
                var a=BlockPos.of(Profile.of(p).getLongOr("landing",0));
                var f=Facility.nearby(p.level(),p.blockPosition());
                if(f!=null)f.transition(p.level(),Facility.Mode.LOCKDOWN);
                p.connection.teleport(a.getX()+15.5,a.getY()+1,a.getZ()+17.5,180,0);
            });
            case 310 -> {
                shot(mc,"lockdown");
                server.execute(()->ArchiveCatalog.study(server.getPlayerList().getPlayer(id),Sector.id("scp_3008")));
            }
            case 330 -> {
                mc.options.hideGui=false;
                report("end "+mc.level.dimension()+" origin "+FieldClient.value("origin")+" mode "+FieldClient.value("grid"));
                mc.disconnectFromWorld(net.minecraft.client.multiplayer.ClientLevel.DEFAULT_QUIT_MESSAGE);}
        }
    }
    @SubscribeEvent public static void finish(net.neoforged.neoforge.client.event.ClientTickEvent.Pre e){
        if(ticks<=330 || !Boolean.getBoolean("sector.smoke"))return;
        var mc=Minecraft.getInstance();
        if(mc.level!=null||mc.getOverlay()!=null)return;
        if(++finalStage==5){
            mc.setScreen(new SectorMenu());
            var sources=MenuArchive.read(mc);
            if(sources.stream().noneMatch(source->source.label().equals(code)&&source.flags().getBooleanOr("3008",false)))
                throw new IllegalStateException("Discovered SCP-3008 was not synced");
            clickMenuButton("Архив данных");
            for (var source : sources) {
                if (source.label().equals(code)) break;
                clickMenuButton("›");
            }
        }
        if(finalStage==10)shot(mc,"menu-archive");
        if(finalStage==15){
            var labels=mc.screen.children().stream().filter(AbstractWidget.class::isInstance)
                .map(AbstractWidget.class::cast).map(w->w.getMessage().getString()).toList();
            if(labels.stream().noneMatch(s->s.startsWith("SCP-3008"))||labels.stream().anyMatch(s->s.startsWith("SCP-096")))
                throw new IllegalStateException("Archive locked/unlocked dossiers incorrect after logout: "+labels);
            report("archive unlock after logout verified");
            mc.stop();
        }
    }
}
