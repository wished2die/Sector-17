package dev.sector17;

import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

// Only the unlocked file flags are kept in the client archive.
final class MenuArchive {
    record Source(String key,String label,CompoundTag flags) {}
    private static Path file;
    private static CompoundTag sources;
    private static boolean dirty;
    private static long retryAfter;

    private MenuArchive() {}

    private static void load(Minecraft mc) {
        var path = mc.gameDirectory.toPath().resolve("config")
            .resolve("sector17-archive-" + mc.getUser().getProfileId() + ".nbt");
        if (path.equals(file)) return;
        sources = new CompoundTag();
        file = path;
        dirty = false;
        retryAfter = 0;
        if (Files.isRegularFile(path)) {
            try {
                sources = NbtIo.readCompressed(path,NbtAccounter.create(2 * 1024 * 1024));
            } catch (IOException | RuntimeException e) {
                LogUtils.getLogger().warn("Could not read the Sector 17 menu archive",e);
            }
        }
    }

    static void sync(Minecraft mc,CompoundTag progress) {
        if (mc.player == null) return;
        var local = mc.getSingleplayerServer();
        var remote = mc.getCurrentServer();
        if (local == null && (remote == null || remote.ip.isBlank())) return;
        load(mc);
        String key = local != null
            ? "world:" + local.getWorldPath(LevelResource.ROOT).normalize().getFileName()
            : "server:" + remote.ip.trim().toLowerCase(java.util.Locale.ROOT);
        String name = local != null ? local.getWorldData().getLevelName() : remote.name;
        if (name.isBlank()) name = local != null ? "Мир" : remote.ip;
        var seen = unlocked(progress);
        var previous = sources.getCompoundOrEmpty(key);
        if (!seen.isEmpty() || !previous.isEmpty()) {
            var next = new CompoundTag();
            next.putString("name",name);
            next.put("seen",seen);
            if (!next.equals(previous)) {
                sources.put(key,next);
                dirty = true;
            }
        }
        if (dirty && System.currentTimeMillis() >= retryAfter) save();
    }

    static CompoundTag unlocked(CompoundTag progress){
        var seen=new CompoundTag();
        for(var entry:ArchiveCatalog.files()){
            if(ArchiveCatalog.known(progress,entry.id()))seen.putBoolean(entry.id(),true);
        }
        return seen;
    }

    private static void save() {
        try {
            Files.createDirectories(file.getParent());
            Path temp = Files.createTempFile(file.getParent(),"sector17-archive-",".tmp");
            try {
                NbtIo.writeCompressed(sources,temp);
                try {
                    Files.move(temp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
                } catch (java.nio.file.AtomicMoveNotSupportedException e) {
                    Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING);
                }
            } finally {
                Files.deleteIfExists(temp);
            }
            dirty = false;
        } catch (IOException e) {
            retryAfter = System.currentTimeMillis() + 10_000;
            LogUtils.getLogger().warn("Could not save the Sector 17 menu archive",e);
        }
    }

    static List<Source> read(Minecraft mc) {
        load(mc);
        var result = new ArrayList<Source>();
        for (String key : sources.keySet()) {
            var entry = sources.getCompoundOrEmpty(key);
            var flags = entry.getCompoundOrEmpty("seen");
            if (!flags.isEmpty()) result.add(new Source(key,entry.getStringOr("name",""),flags.copy()));
        }
        result.sort(Comparator.comparing(Source::label).thenComparing(Source::key));
        return result;
    }
}
