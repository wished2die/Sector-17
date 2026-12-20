package dev.sector17;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ItemLike;
import static dev.sector17.Profile.*;
import static dev.sector17.Sector.*;

final class Research {
    static final String[] FILM = {
        "Блок 049. Санитар вышел из карантина. Образец + бинт дают сыворотку.",
        "Блок 173. Пока хотя бы один наблюдатель смотрит на датчик, он неподвижен.",
        "Блок 301. У выхода временной петли засечён скачок. Доступен фазовый импульс.",
        "Блок 3008. Дежурные активны с 13 000 до 23 000. Выходы отмечены зелёным."
    };
    static final String[] CRAFT = {"bandage","medkit","serum","adrenaline","lab_map","station_bio","lit_energy"};
    static final String[] RECIPES = {"Бинт ×2 · 2 бумаги + нить","Аптечка · 2 бинта + железо","Сыворотка · бинт + образец",
        "Адреналин · образец + редстоун","План · бумага + схема","Станция · 3 железа + схема","Lit Energy · образец + волокно"};
    static final int[] NEED = {-1,0,0,1,3,2,2};
    static boolean has(ServerPlayer p, ItemLike a, int qty) {
        return p.isCreative() || p.getInventory().countItem(a.asItem())>=qty;
    }
    static boolean pay(ServerPlayer p, ItemLike a, int qty) {
        if (!has(p,a,qty)) return false;
        if (!p.isCreative()) p.getInventory().clearOrCountMatchingItems(s -> s.is(a.asItem()),qty,p.inventoryMenu.getCraftSlots());
        return true;
    }
    static void craft(ServerPlayer p, int index) {
        var n = of(p);
        var pos = FieldEvents.target(p);
        if (pos==null || !(p.level().getBlockState(pos).getBlock() instanceof LabBlock b)
                || !b.key.startsWith("station_")) { tip(p,"Смотрите на станцию"); return; }
        if (NEED[index]>=0 && !n.getBooleanOr("tech"+NEED[index],false)) { tip(p,"Нужна запись · "+NAMES[NEED[index]]); return; }
        if(!p.level().getBlockState(pos).getValue(LabBlock.ACTIVE) && Facility.nearby(p.level(),pos)!=null){tip(p,"Нет питания");return;}
        Item[] a = {Items.PAPER,item("bandage"),item("bandage"),item("sample"),Items.PAPER,Items.IRON_INGOT,item("sample")};
        Item[] c = {Items.STRING,Items.IRON_INGOT,item("sample"),Items.REDSTONE,item("circuit"),item("circuit"),item("fibre")};
        int qty = switch(index) {case 0,1 -> 2; case 5 -> 3; default -> 1;};
        if (!has(p,a[index],qty) || !has(p,c[index],1)) { tip(p,"Недостаточно материалов"); return; }
        pay(p,a[index],qty);
        pay(p,c[index],1);
        FieldEvents.give(p,new ItemStack(item(CRAFT[index]),index==0?2:1));
        tip(p,"§bИзготовлено · "+RECIPES[index].split(" · ")[0]);
    }

    static void finish(ServerPlayer p, BlockPos pos, LabBlock b) {
        if (b.camera) {
            if (p.level().getBlockState(pos).getBlock()!=b) return;
            p.level().setBlockAndUpdate(pos,block("camera_empty").defaultBlockState());
            FieldEvents.give(p,new ItemStack(item("drive_"+TOPICS[b.topic])));
            say(p,"Запись извлечена · возьмите карту в руку и удерживайте G у терминала.");
            return;
        }
        int topic = b.topic;
        ItemStack drive = p.getMainHandItem();
        for (int i=0;i<TOPICS.length;i++) {
            if (drive.is(item("drive_"+TOPICS[i]))) {
                topic=i;
                if (learn(p,"film"+i,75)) {
                    if (!p.isCreative()) drive.shrink(1);
                    say(p,FILM[i]);
                    add(of(p),"points",1);
                }
                break;
            }
        }
        if (learn(p,"tech"+topic,100)) say(p,"§bПолучен допуск · "+NAMES[topic]);
        of(p).putInt("last",topic);
    }
}
