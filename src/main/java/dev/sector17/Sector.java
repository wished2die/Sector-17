package dev.sector17;

import java.util.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.*;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.*;

@Mod(Sector.ID)
public final class Sector {
    public static final String ID = "scpsurvival";
    static Identifier id(String key) { return Identifier.fromNamespaceAndPath(ID, key); }

    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(ID);
    static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);
    static final Map<String, DeferredItem<?>> items = new LinkedHashMap<>();
    static final Map<String, DeferredBlock<LabBlock>> blocks = new LinkedHashMap<>();
    static final Map<String, DeferredHolder<EntityType<?>, EntityType<Specimen>>> mobs = new LinkedHashMap<>();
    static final String[] TOPICS = {"bio", "optic", "phase", "store"};
    static final String[] NAMES = {"Биозащита", "Оптика", "Фазовая физика", "Логистика"};
    static final String[] MOB_IDS = {"orderly", "sentinel", "shade", "employee", "echo", "swarm"};
    static final String[] EXHIBITS = "049 069 077 090 094 141 155 158 159 167 176 179 183 195 212 216 233 243 259 261 280 294 301 343 3008".split(" ");
    static final String[] TOOLS = "guide bandage serum medkit adrenaline lit_energy lab_map scp_063 scp_117 scp_170 scp_268 scp_287 scp_288 soul".split(" ");
    static Item item(String key) { return items.get(key).get(); }
    static LabBlock block(String key) { return blocks.get(key).get(); }

    private static void blockType(String name) {
        var b = BLOCKS.registerBlock(name, props -> name.equals("grid") ? new Facility.GridBlock(props) : new LabBlock(name,props));
        blocks.put(name, b);
        if(!List.of("scp_049","scp_069","scp_167","scp_280","scp_3008").contains(name)) items.put(name, ITEMS.registerSimpleBlockItem(b));
    }

    public Sector(IEventBus bus) {
        for (String key : TOOLS) {
            items.put(key, ITEMS.registerItem(key, p -> new Gear(key, p), props -> {
                if (key.equals("scp_287")) return props.sword(ToolMaterial.IRON, 4, -2.4f);
                return props.stacksTo(key.startsWith("scp") || key.equals("guide") ? 1 : 16);
            }));
        }
        for (String key : List.of("circuit", "sample", "fibre")) items.put(key, ITEMS.registerSimpleItem(key));
        for (String topic : TOPICS) {
            items.put("drive_" + topic, ITEMS.registerSimpleItem("drive_" + topic));
            blockType("station_" + topic);
            blockType("camera_" + topic);
        }
        for(String name:Facility.DEVICES)blockType(name);
        for(String name:List.of("cell","card2","card3"))items.put(name,ITEMS.registerSimpleItem(name));
        for(String name:Facility.NOTES)items.put(name,ITEMS.registerItem(name,p->new Gear(name,p)));
        blockType("camera_empty");
        for (var code : EXHIBITS) blockType("scp_" + code);
        for (int i = 0; i < MOB_IDS.length; i++) {
            String name = MOB_IDS[i];
            var type = ENTITIES.<Specimen>registerEntityType(name,
                (t, l) -> new Specimen(t, l, name), MobCategory.MONSTER,
                builder -> builder.sized(name.equals("echo")?.9f:name.equals("employee")?.8f:.62f, name.equals("employee")?2.45f:name.equals("swarm") ? 0.85f : name.equals("echo") ? 1.9f : 1.94f).clientTrackingRange(12));
            mobs.put(name, type);
            items.put(name + "_spawn_egg", ITEMS.registerItem(name + "_spawn_egg",
                p -> new SpawnEggItem(p.spawnEgg(type.get()))));
        }
        Store.register(bus);
        var coreItems=List.copyOf(items.values());
        LockdownFluids.register(bus);
        Lockdown.register();
        TABS.register("sector", () -> CreativeModeTab.builder()
            .title(Component.literal("SCP RPG  /  Сектор 17"))
            .icon(() -> new ItemStack(item("guide")))
            .displayItems((ctx, out) -> coreItems.forEach(x -> out.accept(x.get()))).build());
        BLOCKS.register(bus);
        Recharge.SERIALIZERS.register(bus); LDMenu.MENUS.register(bus); Facility.TYPES.register(bus); Facility.SOUNDS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        TABS.register(bus);
        SectorTests.register(bus);
        Integration.register();
        bus.addListener(this::attributes);
        bus.addListener(Link::register);
        NeoForge.EVENT_BUS.register(new FieldEvents());
    }

    void attributes(EntityAttributeCreationEvent event) {
        mobs.forEach((key,type)->{
            var stats=Lockdown.STATS.get(key);
            var attributes=Monster.createMonsterAttributes();
            if(stats==null){
                attributes.add(Attributes.FOLLOW_RANGE,36).add(Attributes.MAX_HEALTH,key.equals("swarm")?10:key.equals("employee")?44:28)
                    .add(Attributes.MOVEMENT_SPEED,.29).add(Attributes.ATTACK_DAMAGE,4);
            }else{
                attributes.add(Attributes.FOLLOW_RANGE,stats.range()).add(Attributes.MAX_HEALTH,Math.min(1024,stats.health()))
                    .add(Attributes.MOVEMENT_SPEED,stats.speed()).add(Attributes.ATTACK_DAMAGE,stats.damage())
                    .add(Attributes.ARMOR,stats.armor()).add(Attributes.KNOCKBACK_RESISTANCE,Math.min(1,stats.resistance()));
                if(stats.flight()>0)attributes.add(Attributes.FLYING_SPEED,stats.flight());
            }
            event.put(type.get(),attributes.build());
        });
    }
}
