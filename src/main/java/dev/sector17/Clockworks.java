package dev.sector17;

import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.*;
import static dev.sector17.Lockdown.get;

final class Clockworks {

    private record Rule(int mode,Item item){}
    private static final Map<Rule,ItemStack> OUTPUT=new HashMap<>();
    private static void recipe(int mode,Item input,Item out,int count){
        OUTPUT.put(new Rule(mode,input),new ItemStack(out,count));
    }
    static void init(){
        recipe(0,get("level5card"),Items.DIAMOND,3);
        recipe(1,Items.EMERALD_BLOCK,Items.EMERALD,40);
        recipe(1,Items.DIAMOND_ORE,Items.DIAMOND,2);
        recipe(1,Items.COAL_ORE,Items.COAL,2);
        recipe(1,Items.LAPIS_ORE,Items.LAPIS_LAZULI,7);
        recipe(1,Items.REDSTONE_ORE,Items.REDSTONE,5);
        recipe(1,Items.EMERALD_ORE,Items.EMERALD,2);
        recipe(1,Items.NETHER_QUARTZ_ORE,Items.QUARTZ,2);
        recipe(1,Items.POPPY,Items.RED_DYE,2);
        recipe(1,Items.DANDELION,Items.YELLOW_DYE,2);
        recipe(1,Items.CACTUS,Items.GREEN_DYE,2);
        recipe(1,Items.BONE,Items.BONE_MEAL,4);
        recipe(1,Items.SANDSTONE,Items.SAND,1);
        recipe(1,Items.GLASS,Items.SAND,1);
        recipe(1,Items.GRAVEL,Items.SAND,1);
        recipe(1,Items.GRASS_BLOCK,Items.MYCELIUM,1);
        recipe(3,Items.COBBLESTONE,Items.STONE,1);
        recipe(3,Items.IRON_ORE,Items.IRON_INGOT,2);
        recipe(3,Items.GOLD_ORE,Items.GOLD_INGOT,2);
        recipe(3,Items.GRAVEL,Items.FLINT,1);
        recipe(3,Items.SAND,Items.GLASS,1);
        recipe(3,Items.POISONOUS_POTATO,Items.POTATO,1);
        recipe(3,Items.APPLE,Items.GOLDEN_APPLE,1);
        recipe(4,Items.GOLDEN_APPLE,Items.ENCHANTED_GOLDEN_APPLE,1);
        recipe(4,Items.IRON_HORSE_ARMOR,Items.GOLDEN_HORSE_ARMOR,1);
        recipe(4,Items.GOLDEN_HORSE_ARMOR,Items.DIAMOND_HORSE_ARMOR,1);
        var colors=DyeColor.values();
        for(int i=0;i<colors.length;i++){
            var from=colors[i];var to=colors[(i+1)%colors.length];
            recipe(2,vanilla(from.getName()+"_wool"),vanilla(to.getName()+"_wool"),1);
            recipe(2,DyeItem.byColor(from),DyeItem.byColor(to),1);
        }
        var cost=Map.of("helmet",5,"chestplate",8,"leggings",7,"boots",4,"pickaxe",3,"axe",3,"shovel",1,"sword",2);
        for(var part:cost.keySet()){
            int count=cost.get(part);
            recipe(0,vanilla("iron_"+part),Items.IRON_NUGGET,count*9);
            recipe(0,vanilla("golden_"+part),Items.GOLD_NUGGET,count*9);
            if(count>=4)recipe(4,vanilla("chainmail_"+part),vanilla("iron_"+part),1);
            if(count<=3)for(var tier:List.of("iron","golden","diamond","wooden","stone")){
                var material=switch(tier){
                    case "wooden" -> Items.OAK_PLANKS;
                    case "stone" -> Items.COBBLESTONE;
                    case "iron" -> Items.IRON_INGOT;
                    case "golden" -> Items.GOLD_INGOT;
                    default -> Items.DIAMOND;
                };
                recipe(count==1?2:1,vanilla(tier+"_"+part),material,count);
            }
        }
        for(int i=1;i<=5;i++)for(int mode=0;mode<5;mode++){
            if(mode==0&&i==5)continue;
            recipe(mode,get("level"+i+"card"),get("level"+Math.clamp(i+mode-2,1,5)+"card"),1);
        }
        for(int mode=3;mode<=4;mode++){
            recipe(mode,get("battery"),get("unusual_battery"),1);
            recipe(mode,get("paper_scrap"),get("blank_document"),1);
            recipe(mode,Items.IRON_INGOT,get("unusual_ingot"),1);
        }
    }
    static Item vanilla(String key){
        return BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(key));
    }
    static ItemStack output(ItemStack input,int mode){
        if(OUTPUT.isEmpty())init();
        if(input.isDamaged()&&mode==3&&!OUTPUT.containsKey(new Rule(mode,input.getItem()))){
            var repaired=input.copyWithCount(1);repaired.setDamageValue(0);return repaired;
        }
        if(mode==1&&input.is(ItemTags.WOOL))return new ItemStack(Items.STRING,4);
        var result=OUTPUT.get(new Rule(mode,input.getItem()));
        return result==null?ItemStack.EMPTY:result.copy();
    }
    static int duration(ItemStack stack,int mode){
        if(stack.is(Items.COBBLESTONE))return 4;
        if(stack.is(Items.GRASS_BLOCK)||stack.is(get("level5card"))&&mode==0)return 200;
        if(stack.is(ItemTags.WOOL)||stack.getItem() instanceof DyeItem)return 20;
        if(stack.isDamageableItem())return mode==3?Math.max(1,stack.getDamageValue()):Math.max(1,stack.getMaxDamage()/2);
        return stack.is(Items.DIAMOND_ORE)||stack.is(Items.EMERALD_BLOCK)||stack.getItem() instanceof LockdownItem?60:40;
    }
    static ItemStack process(ItemStack stack,int mode,boolean dictionary,net.minecraft.util.RandomSource random){
        if(Boolean.getBoolean("scpsurvival.randomTokens")&&stack.getItem() instanceof LockdownItem item&&Lockdown.DATA.tokens().containsKey(item.key)){
            var ids=new ArrayList<>(Lockdown.DATA.tokens().keySet());
            ids.sort(Comparator.comparingInt(k->Integer.parseInt(Lockdown.DATA.tokens().get(k).split("-")[0])));
            int i=ids.indexOf(item.key);
            if(mode==2)return new ItemStack(get(ids.get(random.nextInt(ids.size()))));
            if(mode==3&&i>0)return new ItemStack(get(ids.get(random.nextInt(i))));
            if(mode==4&&i>0&&i<ids.size()-1)return new ItemStack(get(ids.get(i+random.nextInt(ids.size()-i))));
            return ItemStack.EMPTY;
        }
        var result=output(stack,mode);
        if(!dictionary||!result.isEmpty())return result;
        for(var tag:stack.getTags().toList()){
            var id=tag.location();
            if(!id.getNamespace().equals("c")||!id.getPath().matches("(ores|ingots|gems|dusts|nuggets|dyes)/.+"))continue;
            for(var rule:OUTPUT.entrySet())if(rule.getKey().mode()==mode&&rule.getKey().item().builtInRegistryHolder().is(tag))
                return rule.getValue().copy();
        }
        return ItemStack.EMPTY;
    }
}
