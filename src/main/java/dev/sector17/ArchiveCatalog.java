package dev.sector17;

import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;

final class ArchiveCatalog {
    private static final Pattern SCP_ID=Pattern.compile("^(?:ld_)?scp_?(\\d{2,5})((?:-|_)(?:fr|ru|arc)(?=_|$))?.*");
    private static final Map<String,String> SECTOR_MOBS=Map.ofEntries(
        Map.entry("orderly","049"),Map.entry("sentinel","173"),Map.entry("shade","280"),
        Map.entry("echo","096"),Map.entry("employee","3008-2"),Map.entry("ld_plague_zombie","049-2"),
        Map.entry("ld_old_man","106"),Map.entry("ld_old_man_d","106"),Map.entry("ld_eye_pod","131"),
        Map.entry("ld_builder_bear","1048"),Map.entry("ld_builder_bear_a","1048"),Map.entry("ld_builder_bear_c","1048"),
        Map.entry("ld_omnivorous_rabbit","524"),Map.entry("ld_allosaurus","250"),Map.entry("ld_pterodactyl","346"),
        Map.entry("ld_plant_cow","843"),Map.entry("ld_homunculus","019"),Map.entry("ld_scp020zombie","020"),
        Map.entry("ld_vermin_god","027"),Map.entry("ld_bananazilla","2761")
    );
    record File(String id,String title,String body) {}
    private static List<File> files;

    private ArchiveCatalog() {}

    static String id(Identifier key){
        if(!key.getNamespace().equals(Sector.ID)&&!key.getNamespace().equals(UltimateContent.MOD_ID))return null;
        String path=key.getPath();
        if(key.getNamespace().equals(Sector.ID)&&SECTOR_MOBS.containsKey(path))return SECTOR_MOBS.get(path);
        var match=SCP_ID.matcher(path);
        if(!match.matches())return null;
        String number=match.group(1).replaceFirst("^0+(?=\\d)","");
        number="0".repeat(Math.max(0,3-number.length()))+number;
        String suffix=match.group(2);
        return suffix==null?number:number+"-"+suffix.substring(1).toLowerCase(Locale.ROOT);
    }

    static List<File> files(){
        if(files!=null)return files;
        var index=new TreeMap<String,File>();
        for(var entry:Lockdown.read("documents",JsonObject.class).entrySet()){
            String body=entry.getValue().getAsString();
            int split=body.indexOf('\n');
            String title=split>=0?body.substring(0,split).trim():"";
            index.put(entry.getKey(),new File(entry.getKey(),title,split>=0?body.substring(split).strip():body));
        }
        for(String row:Manual.FILES){
            var parts=row.split("\\|",3);
            index.put(parts[0],new File(parts[0],parts[1],parts[2]));
        }
        index.put("049-2",new File("049-2","Пациент","Реанимированный субъект SCP-049."));
        var keys=new ArrayList<Identifier>();
        keys.addAll(BuiltInRegistries.ENTITY_TYPE.keySet());
        keys.addAll(BuiltInRegistries.BLOCK.keySet());
        keys.addAll(BuiltInRegistries.ITEM.keySet());
        for(var key:keys){
            String id=id(key);
            if(id!=null)index.putIfAbsent(id,new File(id,"","Объект отмечен в полевом журнале после изучения."));
        }
        files=List.copyOf(index.values());
        return files;
    }

    static boolean known(CompoundTag progress,String id){
        return progress.getBooleanOr("seen"+id,false)||progress.getBooleanOr("ld_"+id,false)
            ||progress.getBooleanOr("studied_"+id,false);
    }

    static void study(ServerPlayer player,Identifier key){
        if(player.isSpectator())return;
        String id=id(key);
        if(id==null)return;
        if(!known(Profile.of(player),id)){
            Profile.of(player).putBoolean("studied_"+id,true);
            Profile.tip(player,"Досье открыто · SCP-"+id);
            Link.send(player,0);
        }
    }
}
