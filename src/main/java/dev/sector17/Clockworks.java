package dev.sector17;

import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.*;
import static dev.sector17.Lockdown.get;

final class Clockworks {

    private record Rule(int mode,Item item){}
    record Conversion(ItemStack stack,int ticks){}
    private static final Map<Rule,Conversion> OUTPUT=new LinkedHashMap<>();
    private static void recipe(int mode,Item input,Item out,int count,int ticks){
        OUTPUT.put(new Rule(mode,input),new Conversion(new ItemStack(out,count),ticks));
    }
    static void init(){
        recipe(0,get("level5card"),Items.DIAMOND,3,200);
        recipe(1,Items.EMERALD_ORE,Items.EMERALD,40,60);
        recipe(1,Items.DIAMOND_ORE,Items.DIAMOND,2,60);
        recipe(1,Items.COAL_ORE,Items.COAL,2,40);
        recipe(1,Items.LAPIS_ORE,Items.LAPIS_LAZULI,7,40);
        recipe(1,Items.REDSTONE_ORE,Items.REDSTONE,5,40);
        recipe(1,Items.BLAZE_ROD,Items.BLAZE_POWDER,3,80);
        recipe(1,Items.NETHER_QUARTZ_ORE,Items.QUARTZ,2,40);
        recipe(1,Items.POPPY,Items.RED_DYE,2,40);
        recipe(1,Items.DANDELION,Items.YELLOW_DYE,2,40);
        recipe(1,Items.CACTUS,Items.GREEN_DYE,2,40);
        recipe(1,Items.BONE,Items.BONE_MEAL,4,40);
        recipe(1,Items.SANDSTONE,Items.SAND,1,20);
        recipe(1,Items.GLASS,Items.SAND,1,40);
        recipe(1,Items.GRAVEL,Items.SAND,1,80);
        recipe(1,Items.GRASS_BLOCK,Items.MYCELIUM,1,200);
        recipe(3,Items.COBBLESTONE,Items.STONE,1,4);
        recipe(3,Items.IRON_ORE,Items.IRON_INGOT,2,40);
        recipe(3,Items.GOLD_ORE,Items.GOLD_INGOT,2,40);
        recipe(3,Items.GRAVEL,Items.FLINT,1,100);
        recipe(3,Items.SAND,Items.GLASS,1,40);
        recipe(3,Items.POISONOUS_POTATO,Items.POTATO,1,1);
        recipe(3,Items.APPLE,Items.GOLDEN_APPLE,1,30);
        recipe(4,Items.GOLDEN_APPLE,Items.ENCHANTED_GOLDEN_APPLE,1,120);
        recipe(4,Items.IRON_HORSE_ARMOR,Items.GOLDEN_HORSE_ARMOR,1,280);
        recipe(4,Items.GOLDEN_HORSE_ARMOR,Items.DIAMOND_HORSE_ARMOR,1,440);
        var colors=DyeColor.values();
        for(int i=0;i<colors.length;i++){
            var from=colors[i];var to=colors[(i+1)%colors.length];
            recipe(2,vanilla(from.getName()+"_wool"),vanilla(to.getName()+"_wool"),1,20);
            // Dye damage in 1.12 runs in reverse order to the wool palette.
            recipe(2,dye(i),dye((i+15)%16),1,20);
        }
        recipe(1,Items.WHITE_WOOL,Items.STRING,4,80);
        recipe(0,Items.IRON_INGOT,Items.IRON_NUGGET,16,100);
        recipe(0,Items.GOLDEN_SWORD,Items.GOLD_NUGGET,16,12);
        recipe(0,Items.GOLDEN_SHOVEL,Items.GOLD_INGOT,1,9);
        recipe(0,Items.IRON_SHOVEL,Items.IRON_NUGGET,9,75);
        var materials=Map.of("leather",Items.LEATHER,"chainmail",Items.IRON_INGOT,"iron",Items.IRON_INGOT,
            "golden",Items.GOLD_INGOT,"diamond",Items.DIAMOND,"wooden",Items.OAK_PLANKS,"stone",Items.COBBLESTONE);
        for(var part:List.of("helmet","chestplate","leggings","boots","pickaxe","axe","shovel","sword")){
            int count=switch(part){
                case "helmet" -> 5;case "chestplate" -> 8;case "leggings" -> 7;case "boots" -> 4;
                case "shovel" -> 1;case "sword" -> 2;default -> 3;
            };
            boolean armor=count>=4;
            if(armor)recipe(4,vanilla("chainmail_"+part),vanilla("iron_"+part),1,160);
            for(var tier:materials.keySet()){
                if(armor?(tier.equals("wooden")||tier.equals("stone")):(tier.equals("leather")||tier.equals("chainmail")))continue;
                Item item=vanilla(tier+"_"+part);
                int durability=new ItemStack(item).getMaxDamage();
                recipe(count==1?2:1,item,materials.get(tier),count,durability/2);
                if(count>=3&&(tier.equals("golden")||tier.equals("iron"))){
                    boolean gold=tier.equals("golden");
                    recipe(0,item,gold?Items.GOLD_NUGGET:Items.IRON_NUGGET,count*9,
                        gold&&part.equals("helmet")?durability:durability/2);
                }
            }
        }
        loadCustom();
    }
    private static Item dye(int index){
        return switch(DyeColor.values()[index]){
            case BLACK -> Items.INK_SAC;case BLUE -> Items.LAPIS_LAZULI;
            case BROWN -> Items.COCOA_BEANS;case WHITE -> Items.BONE_MEAL;
            default -> DyeItem.byColor(DyeColor.values()[index]);
        };
    }
    private static void loadCustom(){
        var path=net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get().resolve("SCP-914 recipes.cfg");
        if(!java.nio.file.Files.isRegularFile(path))return;
        try{
            for(var line:java.nio.file.Files.readAllLines(path)){
                if(line.isBlank()||line.stripLeading().startsWith("#"))continue;
                try{
                    var args=line.strip().split("/");
                    if(args.length!=7||!args[1].equals("0")||!args[6].equals("0"))throw new IllegalArgumentException();
                    var in=BuiltInRegistries.ITEM.getValue(Identifier.parse(args[0]));
                    var out=BuiltInRegistries.ITEM.getValue(Identifier.parse(args[4]));
                    int mode=List.of("ROUGH","COARSE","ONETOONE","FINE","VERYFINE").indexOf(args[2]);
                    int time=Integer.parseInt(args[3]),count=Integer.parseInt(args[5]);
                    if(in==Items.AIR||out==Items.AIR||mode<0||time<1||time>1000000||count<1||count>999)throw new IllegalArgumentException();
                    recipe(mode,in,out,count,time);
                }catch(IllegalArgumentException ex){com.mojang.logging.LogUtils.getLogger().warn("Invalid SCP-914 recipe {}",line);}
            }
        }catch(java.io.IOException ex){com.mojang.logging.LogUtils.getLogger().warn("Cannot read SCP-914 recipes",ex);}
    }
    static Item vanilla(String key){
        return BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(key));
    }
    static ItemStack output(ItemStack input,int mode){
        var match=process(input,mode,false,net.minecraft.util.RandomSource.create());
        if(match!=null)return match.stack().copy();
        return repair(input,mode);
    }
    static ItemStack repair(ItemStack input,int mode){
        if(!input.isDamageableItem()||mode!=3)return ItemStack.EMPTY;
        var copy=input.copyWithCount(1);copy.setDamageValue(0);return copy;
    }
    static Conversion process(ItemStack stack,int mode,boolean dictionary,net.minecraft.util.RandomSource random){
        if(OUTPUT.isEmpty())init();
        if(Boolean.getBoolean("scpsurvival.randomTokens")&&stack.getItem() instanceof LockdownItem item&&Lockdown.DATA.tokens().containsKey(item.key)){
            var ids=new ArrayList<>(Lockdown.DATA.tokens().keySet());
            ids.sort(Comparator.comparingInt(k->Integer.parseInt(Lockdown.DATA.tokens().get(k).split("-")[0])));
            int i=ids.indexOf(item.key);
            if(mode==2)return new Conversion(new ItemStack(get(ids.get(random.nextInt(ids.size())))),60);
            if(mode==3&&i>0)return new Conversion(new ItemStack(get(ids.get(random.nextInt(i)))),60);
            if(mode==4&&i>0&&i<ids.size()-1)return new Conversion(new ItemStack(get(ids.get(i+random.nextInt(ids.size()-i)))),60);
            return null;
        }
        var result=OUTPUT.get(new Rule(mode,stack.getItem()));
        if(result!=null&&ItemStack.isSameItemSameComponents(stack,new ItemStack(stack.getItem())))return result;
        if(!dictionary)return null;
        for(var tag:stack.getTags().toList()){
            var id=tag.location();
            if(!id.getNamespace().equals("c")||!id.getPath().matches("(ores|ingots|gems|dusts|nuggets|dyes)/.+"))continue;
            for(var rule:OUTPUT.entrySet())if(rule.getKey().mode()==mode&&rule.getKey().item().builtInRegistryHolder().is(tag))
                return rule.getValue();
        }
        return null;
    }
}
