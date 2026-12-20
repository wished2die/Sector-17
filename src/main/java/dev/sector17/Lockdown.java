package dev.sector17;

import com.google.gson.Gson;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;
import static dev.sector17.Sector.*;

final class Lockdown {
    record Creature(String key,String model,float width,float height) {}
    record Catalog(List<String> blocks,List<String> items,Map<String,String> tokens,List<String> sounds,
                   Map<String,Creature> mobs,List<String> rooms) {}
    static <T> T read(String file,Class<T> type){
        try(var stream=Lockdown.class.getResourceAsStream("/lockdown/"+file+".json")){
            if(stream==null) throw new IllegalStateException("Missing Lockdown resource "+file);
            return new Gson().fromJson(new InputStreamReader(stream,StandardCharsets.UTF_8),type);
        }catch(IOException ex){throw new UncheckedIOException(ex);}
    }
    record Stats(double health,double speed,double range,double damage,double armor,double resistance,double flight,double melee,boolean pursue){}
    static final Map<String,Stats> STATS=new Gson().fromJson(read("stats",com.google.gson.JsonObject.class),
        new com.google.gson.reflect.TypeToken<Map<String,Stats>>(){}.getType());
    static final Catalog DATA=read("catalog",Catalog.class);
    static final Map<String,DeferredBlock<? extends Block>> BLOCKS_LD=new LinkedHashMap<>();
    static final Set<String> DOORS=Set.of("002_door","door087","door860","sliding_door","sliding_door2","blast_door","valve_door","office_door","anti106door");
    static final Set<String> DOUBLE=Set.of("vending_machine","coffeemachine","monster_pot","living_room_lamp","living_room_arm_chair","desk");
    static Item get(String k){return item("ld_"+k);}
    static Block tile(String k){return BLOCKS_LD.get(k).get();}
    static SoundEvent sound(String k){return Facility.FX.get("ld_"+k).get();}
    static void register(){
        Objects.requireNonNull(LDStation.TYPE);
        for(String key:DATA.sounds)Facility.FX.put(key,Facility.SOUNDS.register(key,()->SoundEvent.createVariableRangeEvent(id(key))));
        for(String key:DATA.blocks){
            String name="ld_"+key;
            DeferredBlock<? extends Block> b;
            if(LockdownFluids.ALL.containsKey(key))b=LockdownFluids.ALL.get(key).block;
            else if(key.equals("ceiling_lamp")) b=BLOCKS.registerBlock(name,LockdownBlock.Lamp::new);
            else if(key.equals("light_block")) b=BLOCKS.registerBlock(name,LockdownBlock.Beam::new);
            else if(key.contains("preview")) b=BLOCKS.registerBlock(name,p->new LockdownBlock.Preview(key,p));
            else if(key.equals("card_reader")) b=BLOCKS.registerBlock(name,LockdownBlock.Reader::new);
            else if(Set.of("item_generator","scp079","control_panel","file_cabinet","document_machine","data_bank","computer","personal_computer").contains(key)) b=BLOCKS.registerBlock(name,p->new LDStation.Machine(key,p));
            else if(DOORS.contains(key)) b=BLOCKS.registerBlock(name,p->new LockdownBlock.Gate(key,p));
            else if(key.equals("desk")) b=BLOCKS.registerBlock(name,LDStation.Desk::new);
            else if(DOUBLE.contains(key)) b=BLOCKS.registerBlock(name,p->new LockdownBlock.DoublePart(key,p));
            else b=BLOCKS.registerBlock(name,p->new LockdownBlock(key,p));
            BLOCKS_LD.put(key,b);
            if(!key.contains("preview"))items.put(name,ITEMS.registerSimpleBlockItem(b));
        }
        var portable=new ArrayList<>(DATA.items);
        portable.addAll(DATA.tokens.keySet());
        for(String key:portable){
            String name="ld_"+key;
            if(key.equals("tranq_arrow"))items.put(name,ITEMS.registerItem(name,ArrowItem::new));
            else items.put(name,ITEMS.registerItem(name,p->new LockdownItem(key,p),p->properties(key,p)));
        }
        var eggs=new ArrayList<String>();
        DATA.mobs.forEach((name,def)->{
            if(mobs.containsKey(name))return;
            var type=ENTITIES.<Specimen>registerEntityType(name,(t,l)->new Specimen(t,l,name),LockdownAI.passive(name)?MobCategory.CREATURE:MobCategory.MONSTER,
                b->b.sized(name.equals("ld_omnivorous_rabbit")?.5f:def.width,name.equals("ld_omnivorous_rabbit")?.56f:def.height).clientTrackingRange(10));
            mobs.put(name,type);
            String egg=name+"_spawn_egg";
            items.put(egg,ITEMS.registerItem(egg,p->new SpawnEggItem(p.spawnEgg(type.get()))));
            eggs.add(egg.substring(3));
        });
        tab("tokens","Жетоны","token_shy_guy",DATA.tokens.keySet());
        TABS.register("ld_documents",()->CreativeModeTab.builder().title(Component.literal("Lockdown · Документы"))
            .icon(()->LDMenu.document("096")).displayItems((ctx,out)->DATA.tokens.values().stream().sorted()
                .forEach(id->out.accept(LDMenu.document(id)))).build());
        tab("equipment","Снаряжение","level3card",DATA.items);
        tab("building","Комплекс","foundationwalla",DATA.blocks.stream().filter(k->!k.startsWith("sign_")&&!k.contains("preview")).toList());
        tab("signs","Таблички","sign_096",DATA.blocks.stream().filter(k->k.startsWith("sign_")).toList());
        tab("entities","Существа","scp682_spawn_egg",eggs);
    }
    static void tab(String id,String title,String icon,Collection<String> keys){
        TABS.register("ld_"+id,()->CreativeModeTab.builder().title(Component.literal("Lockdown · "+title))
            .icon(()->new ItemStack(get(icon))).displayItems((ctx,out)->{
                if(id.equals("equipment"))LockdownFluids.ALL.values().forEach(f->out.accept(f.bucket.get()));
                keys.forEach(k->out.accept(get(k)));
                if(id.equals("entities"))for(String shared:List.of("echo","sentinel","orderly","shade"))out.accept(item(shared+"_spawn_egg"));
            }).build());
    }
    static Item.Properties properties(String k,Item.Properties p){
        if(DATA.tokens.containsKey(k)){
            return p.stacksTo(1).component(net.minecraft.core.component.DataComponents.LORE,
                new net.minecraft.world.item.component.ItemLore(List.of(
                    Component.translatable("hint.scpsurvival.ld_dossier"),
                    Component.translatable("hint.scpsurvival.ld_chamber"))));
        }
        if(k.equals("flashlight"))return p.durability(24000);
        if(k.startsWith("document_"))return p.stacksTo(1);
        if(k.equals("blank_document"))return p.stacksTo(24);
        ToolMaterial mat=k.startsWith("telekill")?ToolMaterial.DIAMOND:ToolMaterial.IRON;
        if(k.endsWith("_sword")||k.equals("baton")||k.equals("chefs_knife"))return p.sword(mat,k.equals("baton")?1:4,-2.4f);
        if(k.endsWith("_pickaxe"))return p.pickaxe(mat,1,-2.8f);
        if(k.endsWith("_axe"))return p.axe(mat,5,-3);
        if(k.endsWith("_hoe"))return p.hoe(mat,-2,0);
        if(k.endsWith("_shovel"))return p.shovel(mat,1.5f,-3);
        var slot=switch(k){
            case "sturdy_helmet","telekill_diamond_helmet","swat_helmet","nightvision_goggles","3d_specs" -> EquipmentSlot.HEAD;
            case "sturdy_chestplate","telekill_diamond_chestplate","swat_chest","hazard_suit","arrow_proof_vest" -> EquipmentSlot.CHEST;
            case "sturdy_leggings","telekill_diamond_leggings","swat_leggings" -> EquipmentSlot.LEGS;
            case "sturdy_boots","telekill_diamond_boots","swat_boots" -> EquipmentSlot.FEET;
            default -> null;
        };
        if(slot!=null){
            var type=switch(slot){
                case HEAD -> net.minecraft.world.item.equipment.ArmorType.HELMET;
                case LEGS -> net.minecraft.world.item.equipment.ArmorType.LEGGINGS;
                case FEET -> net.minecraft.world.item.equipment.ArmorType.BOOTS;
                default -> net.minecraft.world.item.equipment.ArmorType.CHESTPLATE;
            };
            var material=k.startsWith("telekill")?net.minecraft.world.item.equipment.ArmorMaterials.DIAMOND:net.minecraft.world.item.equipment.ArmorMaterials.IRON;
            String asset=k.startsWith("telekill")?"148diamond":k.startsWith("sturdy")?"scp143armor":k.startsWith("swat")?"swatarmor":k.equals("nightvision_goggles")?"nightvision":k;
            p.humanoidArmor(material,type);
            if(k.equals("nightvision_goggles"))p.durability(12000);
            return p.component(net.minecraft.core.component.DataComponents.EQUIPPABLE,
                net.minecraft.world.item.equipment.Equippable.builder(slot).setAsset(ResourceKey.create(net.minecraft.world.item.equipment.EquipmentAssets.ROOT_ID,id("ld_"+asset))).build());
        }
        return k.startsWith("token") || k.endsWith("card") || List.of("water_canteen","flashlight","skeleton_key","info_tablet","blue_key").contains(k)?p.stacksTo(1):p;
    }
}
