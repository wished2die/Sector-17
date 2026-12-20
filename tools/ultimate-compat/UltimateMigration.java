import java.nio.file.*;
import java.security.*;
import java.util.*;
import java.util.zip.*;
import org.objectweb.asm.*;
import org.objectweb.asm.commons.*;
import org.objectweb.asm.tree.*;

final class UltimateMigration implements Opcodes {
    private static final String ORIGINAL_SHA = "18f3b565bceb8af8043e37b5e7d68fb06b92e94016f28cc91cb9495be1c3b335";
    private static final String MC = "net/minecraft/";
    private static final String LEVEL = MC + "server/level/ServerLevel";
    private static final String SAVED = MC + "world/level/saveddata/SavedDataType";
    private static final String FACTORY = SAVED + "$Factory";
    private static final String FUNCTION = "java/util/function/Function";
    private static final String ITEM = MC + "world/item/Item";
    private static final String ITEM_STACK = ITEM + "Stack";
    private static final String MTH = MC + "util/Mth";
    private static final String BLOCKS = MC + "world/level/block/Blocks";
    private static final String BLOCK_PROPERTIES = MC + "world/level/block/state/BlockBehaviour$Properties";
    private static final String PLAYER = MC + "server/level/ServerPlayer";
    private static final String ENTITY = MC + "world/entity/Entity";
    private static final String HAND = MC + "world/InteractionHand";
    private static final String SLOT = MC + "world/entity/EquipmentSlot";
    private static final String SOUND = MC + "sounds/SoundEvent";
    private static final String SOUND_SOURCE = MC + "sounds/SoundSource";
    private static final String COMMAND = MC + "commands/CommandSourceStack";
    private static final String PERMISSION = MC + "server/permissions/";
    private static final String RESPAWN_DATA = MC + "world/level/storage/LevelData$RespawnData";
    private static final String RESPAWN_CONFIG = PLAYER + "$RespawnConfig";
    private static final String OLD_RESPAWN = "(Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/core/BlockPos;FZ)V";
    private static final String OLD_DESTROY = "(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/player/Player;ZLnet/minecraft/world/level/material/FluidState;)Z";
    private static final String NEW_DESTROY = OLD_DESTROY.replace(";ZL", ";L" + ITEM_STACK + ";ZL");
    private static final String OLD_INSIDE = "(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/InsideBlockEffectApplier;)V";
    private static final String NEW_INSIDE = OLD_INSIDE.replace(")V", "Z)V");

    public static void main(String[] args) throws Exception {
        if (args.length != 4) throw new IllegalArgumentException("Expected official input, target NeoForge jar, helper classes, class-migrated output");
        Path input = Path.of(args[0]).toRealPath();
        Path output = Path.of(args[3]).toAbsolutePath().normalize();
        var targetPath = Path.of(args[1]).toRealPath();
        for (var inputPath : List.of(input, targetPath)) {
            if (inputPath.equals(output) || Files.exists(output) && Files.isSameFile(inputPath, output)) {
                throw new IllegalArgumentException("Output would overwrite input: " + inputPath);
            }
        }
        byte[] source = Files.readAllBytes(input);
        if (!ORIGINAL_SHA.equals(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(source)))) {
            throw new IllegalArgumentException("Input is not the official SCP Ultimate 1.2.6 NeoForge 1.21.8 release");
        }
        var target = indexTarget(targetPath);
        var remap = new SimpleRemapper(Map.ofEntries(

            Map.entry("net/minecraft/resources/ResourceLocation", "net/minecraft/resources/Identifier"),
            Map.entry("net/minecraft/Util", "net/minecraft/util/Util"),
            Map.entry("net/minecraft/client/renderer/RenderType", "net/minecraft/client/renderer/rendertype/RenderType"),
            Map.entry(MC + "client/particle/ParticleEngine$SpriteParticleRegistration", MC + "client/particle/ParticleResources$SpriteParticleRegistration"),
            Map.entry("net/minecraft/world/entity/animal/Chicken", "net/minecraft/world/entity/animal/chicken/Chicken"),
            Map.entry("net/minecraft/world/entity/animal/Cow", "net/minecraft/world/entity/animal/cow/Cow"),
            Map.entry("net/minecraft/world/entity/animal/Pig", "net/minecraft/world/entity/animal/pig/Pig"),
            Map.entry("net/minecraft/world/entity/animal/horse/Horse", "net/minecraft/world/entity/animal/equine/Horse"),
            Map.entry("net/minecraft/world/entity/animal/horse/Llama", "net/minecraft/world/entity/animal/equine/Llama"),
            Map.entry("net/minecraft/world/entity/monster/CaveSpider", "net/minecraft/world/entity/monster/spider/CaveSpider"),
            Map.entry("net/minecraft/world/entity/monster/Drowned", "net/minecraft/world/entity/monster/zombie/Drowned"),
            Map.entry("net/minecraft/world/entity/monster/Skeleton", "net/minecraft/world/entity/monster/skeleton/Skeleton"),
            Map.entry("net/minecraft/world/entity/monster/Spider", "net/minecraft/world/entity/monster/spider/Spider"),
            Map.entry("net/minecraft/world/entity/monster/WitherSkeleton", "net/minecraft/world/entity/monster/skeleton/WitherSkeleton"),
            Map.entry("net/minecraft/world/entity/monster/Zombie", "net/minecraft/world/entity/monster/zombie/Zombie"),
            Map.entry("net/minecraft/world/entity/monster/ZombieVillager", "net/minecraft/world/entity/monster/zombie/ZombieVillager"),
            Map.entry("net/minecraft/world/entity/monster/ZombifiedPiglin", "net/minecraft/world/entity/monster/zombie/ZombifiedPiglin"),
            Map.entry("net/minecraft/world/entity/npc/Villager", "net/minecraft/world/entity/npc/villager/Villager"),
            Map.entry("net/minecraft/world/entity/projectile/AbstractArrow", "net/minecraft/world/entity/projectile/arrow/AbstractArrow"),
            Map.entry("net/minecraft/world/entity/projectile/AbstractArrow$Pickup", "net/minecraft/world/entity/projectile/arrow/AbstractArrow$Pickup"),
            Map.entry("net/minecraft/world/entity/projectile/AbstractThrownPotion", "net/minecraft/world/entity/projectile/throwableitemprojectile/AbstractThrownPotion"),
            Map.entry(MC + "world/level/saveddata/SavedData$Context", LEVEL),
            Map.entry("net/neoforged/neoforge/capabilities/Capabilities$ItemHandler", "net/neoforged/neoforge/capabilities/Capabilities$Item"),
            Map.entry("net/neoforged/neoforge/capabilities/Capabilities$FluidHandler", "net/neoforged/neoforge/capabilities/Capabilities$Fluid"),
            Map.entry("net/neoforged/neoforge/capabilities/Capabilities$EnergyStorage", "net/neoforged/neoforge/capabilities/Capabilities$Energy")));
        var client = ClientAdapter.load();
        var mod = indexMod(source, remap, client);
        var hierarchy = new HashMap<>(target);
        hierarchy.putAll(mod);
        var support = new TreeMap<>(client.supportClasses(targetPath));
        Path helpers = Path.of(args[2]);
        try (var files = Files.walk(helpers)) {
            for (var file : files.filter(Files::isRegularFile).filter(path -> path.toString().endsWith(".class")).toList()) {
                var name = helpers.relativize(file).toString().replace(java.io.File.separatorChar, '/');
                if (support.putIfAbsent(name.substring(0, name.length() - 6), Files.readAllBytes(file)) != null) {
                    throw new IllegalArgumentException("Duplicate support class " + name);
                }
            }
        }
        for (var entry : support.entrySet()) {
            var node = new ClassNode();
            new ClassReader(entry.getValue()).accept(node, ClassReader.SKIP_CODE);
            if (!node.name.equals(entry.getKey()) || hierarchy.putIfAbsent(node.name, node) != null) {
                throw new IllegalStateException("Conflicting compatibility class " + entry.getKey());
            }
        }
        Path staging = Files.createTempFile(output.getParent(), ".ultimate-", ".jar");
        try {
            try (var jar = new ZipInputStream(new java.io.ByteArrayInputStream(source));
                 var result = new ZipOutputStream(Files.newOutputStream(staging))) {
                ZipEntry entry;
                while ((entry = jar.getNextEntry()) != null) {
                    var bytes = jar.readAllBytes();
                    if (entry.getName().endsWith(".class")) {
                        var node = mod.get(entry.getName().substring(0, entry.getName().length() - 6));
                        if (node == null) continue;
                        adapt(node);
                        UltimateCapabilities.adapt(node);
                        boolean clientChanged = client.adapt(node, target);
                        var writer = clientChanged ? new UltimateFrames(hierarchy) : new ClassWriter(ClassWriter.COMPUTE_MAXS);
                        node.accept(writer);
                        bytes = writer.toByteArray();
                    }
                    writeEntry(result, entry.getName(), bytes);
                }
                for (var helper : support.entrySet()) {
                    writeEntry(result, helper.getKey() + ".class", helper.getValue());
                }
            }
            Files.move(staging, output, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(staging);
        }
    }

    private static Map<String, ClassNode> indexTarget(Path path) throws Exception {
        var classes = new HashMap<String, ClassNode>();
        try (var jar = new ZipFile(path.toFile())) {
            for (var entry : Collections.list(jar.entries())) {
                if (!entry.getName().endsWith(".class")) continue;
                try (var bytes = jar.getInputStream(entry)) {
                    var node = new ClassNode();
                    new ClassReader(bytes).accept(node, ClassReader.SKIP_CODE | ClassReader.SKIP_FRAMES | ClassReader.SKIP_DEBUG);
                    classes.put(node.name, node);
                }
            }
        }
        if (!classes.containsKey(MC + "resources/Identifier") || !classes.containsKey(FACTORY)) {
            throw new IllegalArgumentException("Expected the target NeoForge 21.11.48 game classes");
        }
        return classes;
    }

    private static void writeEntry(ZipOutputStream result, String name, byte[] bytes) throws Exception {
        var entry = new ZipEntry(name);
        entry.setTime(0);
        result.putNextEntry(entry);
        result.write(bytes);
        result.closeEntry();
    }

    private static Map<String, ClassNode> indexMod(byte[] source, Remapper remap, ClientAdapter client) throws Exception {
        var result = new HashMap<String, ClassNode>();
        var omitted = new HashSet<String>();
        try (var jar = new ZipInputStream(new java.io.ByteArrayInputStream(source))) {
            ZipEntry entry;
            while ((entry = jar.getNextEntry()) != null) {
                if (!entry.getName().endsWith(".class")) continue;
                var node = new ClassNode();
                new ClassReader(jar.readAllBytes()).accept(new ClassRemapper(node, remap), ClassReader.EXPAND_FRAMES);
                if (client.omit(node.name)) {
                    omitted.add(node.name);
                } else {
                    result.put(node.name, node);
                }
            }
        }
        for (var node : result.values()) {
            node.innerClasses.removeIf(inner -> omitted.contains(inner.name));
            if (node.nestMembers != null) node.nestMembers.removeIf(omitted::contains);
        }
        return result;
    }

    private record ClientAdapter(Class<?> implementation) {
        static ClientAdapter load() throws ClassNotFoundException {
            if (Boolean.getBoolean("ultimate.serverProbe")) return new ClientAdapter(null);
            return new ClientAdapter(Class.forName("UltimateClient"));
        }

        boolean omit(String name) throws Exception {
            return implementation != null &&
                (boolean) implementation.getDeclaredMethod("omit", String.class).invoke(null, name);
        }

        boolean adapt(ClassNode node, Map<String, ClassNode> target) throws Exception {
            return implementation != null &&
                (boolean) implementation.getDeclaredMethod("adapt", ClassNode.class, Map.class).invoke(null, node, target);
        }

        @SuppressWarnings("unchecked")
        Map<String, byte[]> supportClasses(Path target) throws Exception {
            if (implementation == null) return Map.of();
            return (Map<String, byte[]>) implementation.getDeclaredMethod("supportClasses", Path.class).invoke(null, target);
        }
    }

    private static void adapt(ClassNode node) {
        boolean soundBridge = false;
        boolean handBridge = false;
        for (var method : node.methods) {
            boolean destroys = method.name.equals("onDestroyedByPlayer") && method.desc.equals(OLD_DESTROY);
            boolean inside = method.name.equals("entityInside") && method.desc.equals(OLD_INSIDE);
            if (destroys) insertParameter(method, NEW_DESTROY, 5, ITEM_STACK);
            if (inside) insertParameter(method, NEW_INSIDE, 6, INTEGER);
            for (var insn : method.instructions.toArray()) {
                if (insn instanceof FieldInsnNode field) {
                    if (field.getOpcode() == GETFIELD && field.owner.startsWith(MC) &&
                        field.name.equals("isClientSide") && field.desc.equals("Z")) {
                        method.instructions.set(field, new MethodInsnNode(INVOKEVIRTUAL, field.owner, "isClientSide", "()Z", false));
                    }
                    if (field.owner.equals(BLOCKS) && field.name.equals("CHAIN")) field.name = "IRON_CHAIN";
                    if (field.owner.equals(ENTITY) && field.name.equals("hasImpulse")) field.name = "needsSync";
                } else if (insn instanceof MethodInsnNode call) {
                    if (call.owner.equals(BLOCK_PROPERTIES) && call.name.equals("noCollission")) call.name = "noCollision";
                    if (call.owner.equals(MTH) && Set.of("sin", "cos").contains(call.name) && call.desc.equals("(F)F")) {
                        method.instructions.insertBefore(call, new InsnNode(F2D));
                        call.desc = "(D)F";
                    }
                    if (call.name.equals("onDestroyedByPlayer") && call.desc.equals(OLD_DESTROY)) {
                        if (!destroys) throw new IllegalStateException("Unexpected break call in " + node.name + "." + method.name);
                        insertBeforeTrailingArguments(method, call, new VarInsnNode(ALOAD, 5), 2);
                        call.desc = NEW_DESTROY;
                    }
                    if (call.name.equals("entityInside") && call.desc.equals(OLD_INSIDE)) {
                        if (!inside) throw new IllegalStateException("Unexpected collision call in " + node.name + "." + method.name);
                        method.instructions.insertBefore(call, new VarInsnNode(ILOAD, 6));
                        call.desc = NEW_INSIDE;
                    }
                    if (call.owner.equals(LEVEL) && call.name.equals("levelOrThrow") && call.desc.equals("()L" + LEVEL + ";")) {
                        method.instructions.remove(call);
                    }
                    if (call.owner.equals(SAVED) && call.name.equals("<init>") &&
                        call.desc.equals("(Ljava/lang/String;L" + FUNCTION + ";L" + FUNCTION + ";)V")) {
                        call.desc = "(Ljava/lang/String;L" + FACTORY + ";L" + FACTORY + ";)V";
                    }
                    if (call.owner.equals(MC + "world/item/SpawnEggItem") && call.name.equals("<init>") &&
                        call.desc.equals("(L" + MC + "world/entity/EntityType;L" + ITEM + "$Properties;)V")) {
                        method.instructions.insertBefore(call, new InsnNode(SWAP));
                        method.instructions.insertBefore(call, new MethodInsnNode(INVOKEVIRTUAL, ITEM + "$Properties", "spawnEgg",
                            "(L" + MC + "world/entity/EntityType;)L" + ITEM + "$Properties;", false));
                        call.desc = "(L" + ITEM + "$Properties;)V";
                    }
                    if (call.owner.equals(RESPAWN_CONFIG) && call.name.equals("<init>") && call.desc.equals(OLD_RESPAWN)) {
                        var patch = new InsnList();
                        patch.add(new VarInsnNode(ISTORE, method.maxLocals));
                        patch.add(new InsnNode(FCONST_0));
                        patch.add(new MethodInsnNode(INVOKESTATIC, RESPAWN_DATA, "of",
                            OLD_RESPAWN.replace("FZ)V", "FF)L" + RESPAWN_DATA + ";"), false));
                        patch.add(new VarInsnNode(ILOAD, method.maxLocals++));
                        method.instructions.insertBefore(call, patch);
                        call.desc = "(L" + RESPAWN_DATA + ";Z)V";
                    }
                    if (call.owner.equals(COMMAND) && call.name.equals("<init>") &&
                        call.desc.contains("L" + LEVEL + ";ILjava/lang/String;")) {
                        var convert = new InsnList();
                        convert.add(new MethodInsnNode(INVOKESTATIC, PERMISSION + "PermissionLevel", "byId",
                            "(I)L" + PERMISSION + "PermissionLevel;", false));
                        convert.add(new MethodInsnNode(INVOKESTATIC, PERMISSION + "LevelBasedPermissionSet", "forLevel",
                            "(L" + PERMISSION + "PermissionLevel;)L" + PERMISSION + "LevelBasedPermissionSet;", true));
                        insertBeforeTrailingArguments(method, call, convert, 4);
                        call.desc = call.desc.replace("L" + LEVEL + ";I", "L" + LEVEL + ";L" + PERMISSION + "PermissionSet;");
                    }
                    if (call.owner.equals(PLAYER) && call.name.equals("playNotifySound") &&
                        call.desc.equals("(L" + SOUND + ";L" + SOUND_SOURCE + ";FF)V")) {
                        call.setOpcode(INVOKESTATIC);
                        call.owner = node.name;
                        call.name = "ultimateCompatPlayNotifySound";
                        call.desc = "(L" + PLAYER + ";" + call.desc.substring(1);
                        soundBridge = true;
                    }
                    if (call.owner.equals(MC + "world/entity/LivingEntity") && call.name.equals("getSlotForHand") &&
                        call.desc.equals("(L" + HAND + ";)L" + SLOT + ";")) {
                        call.owner = node.name;
                        call.name = "ultimateCompatGetSlotForHand";
                        handBridge = true;
                    }
                } else if (insn instanceof InvokeDynamicInsnNode dynamic && method.name.equals("<clinit>") &&
                           node.superName != null && node.superName.equals(MC + "world/level/saveddata/SavedData")) {
                    if (dynamic.desc.equals("()L" + FUNCTION + ";") && dynamic.bsmArgs[1] instanceof Handle implementation &&
                        implementation.getDesc().startsWith("(L" + LEVEL + ";)")) {
                        dynamic.desc = "()L" + FACTORY + ";";
                        dynamic.name = "create";
                        dynamic.bsmArgs[0] = Type.getMethodType("(L" + LEVEL + ";)Ljava/lang/Object;");
                    }
                }
            }
        }
        if (soundBridge) addSoundBridge(node);
        if (handBridge) addHandBridge(node);
    }

    private static void insertParameter(MethodNode method, String descriptor, int index, Object frameType) {
        method.desc = descriptor;
        method.signature = null;
        if (method.parameters != null) method.parameters.add(index - 1, new ParameterNode("ultimateCompatContext", 0));
        for (var insn : method.instructions) {
            if (insn instanceof VarInsnNode var && var.var >= index) var.var++;
            if (insn instanceof IincInsnNode increment && increment.var >= index) increment.var++;
            if (insn instanceof FrameNode frame) {
                while (frame.local.size() < index) frame.local.add(TOP);
                frame.local.add(index, frameType);
            }
        }
        if (method.localVariables != null) {
            for (var variable : method.localVariables) if (variable.index >= index) variable.index++;
        }
        method.maxLocals++;
    }

    private static void insertBeforeTrailingArguments(MethodNode method, MethodInsnNode call, AbstractInsnNode instruction, int count) {
        var adjustment = new InsnList();
        adjustment.add(instruction);
        insertBeforeTrailingArguments(method, call, adjustment, count);
    }

    private static void insertBeforeTrailingArguments(MethodNode method, MethodInsnNode call, InsnList adjustment, int count) {
        var types = Type.getArgumentTypes(call.desc);
        int start = types.length - count;
        var patch = new InsnList();
        var locals = new int[count];
        for (int i = types.length - 1; i >= start; i--) {
            locals[i - start] = method.maxLocals;
            patch.add(new VarInsnNode(types[i].getOpcode(ISTORE), method.maxLocals));
            method.maxLocals += types[i].getSize();
        }
        patch.add(adjustment);
        for (int i = start; i < types.length; i++) {
            patch.add(new VarInsnNode(types[i].getOpcode(ILOAD), locals[i - start]));
        }
        method.instructions.insertBefore(call, patch);
    }

    private static void addSoundBridge(ClassNode node) {
        String packet = MC + "network/protocol/game/ClientboundSoundPacket";
        String listener = MC + "server/network/ServerGamePacketListenerImpl";
        String holder = MC + "core/Holder";
        String random = MC + "util/RandomSource";
        var method = new MethodNode(ACC_PRIVATE | ACC_STATIC | ACC_SYNTHETIC, "ultimateCompatPlayNotifySound",
            "(L" + PLAYER + ";L" + SOUND + ";L" + SOUND_SOURCE + ";FF)V", null, null);
        method.visitVarInsn(ALOAD, 0);
        method.visitFieldInsn(GETFIELD, PLAYER, "connection", "L" + listener + ";");
        method.visitTypeInsn(NEW, packet);
        method.visitInsn(DUP);
        method.visitVarInsn(ALOAD, 1);
        method.visitMethodInsn(INVOKESTATIC, holder, "direct", "(Ljava/lang/Object;)L" + holder + ";", true);
        method.visitVarInsn(ALOAD, 2);
        for (String coord : List.of("getX", "getY", "getZ")) {
            method.visitVarInsn(ALOAD, 0);
            method.visitMethodInsn(INVOKEVIRTUAL, PLAYER, coord, "()D", false);
        }
        method.visitVarInsn(FLOAD, 3);
        method.visitVarInsn(FLOAD, 4);
        method.visitVarInsn(ALOAD, 0);
        method.visitMethodInsn(INVOKEVIRTUAL, PLAYER, "getRandom", "()L" + random + ";", false);
        method.visitMethodInsn(INVOKEINTERFACE, random, "nextLong", "()J", true);
        method.visitMethodInsn(INVOKESPECIAL, packet, "<init>", "(L" + holder + ";L" + SOUND_SOURCE + ";DDDFFJ)V", false);
        method.visitMethodInsn(INVOKEVIRTUAL, listener, "send", "(L" + MC + "network/protocol/Packet;)V", false);
        method.visitInsn(RETURN);
        method.visitMaxs(0, 0);
        node.methods.add(method);
    }

    private static void addHandBridge(ClassNode node) {
        var method = new MethodNode(ACC_PRIVATE | ACC_STATIC | ACC_SYNTHETIC, "ultimateCompatGetSlotForHand",
            "(L" + HAND + ";)L" + SLOT + ";", null, null);
        var off = new Label();
        method.visitVarInsn(ALOAD, 0);
        method.visitFieldInsn(GETSTATIC, HAND, "MAIN_HAND", "L" + HAND + ";");
        method.visitJumpInsn(IF_ACMPNE, off);
        method.visitFieldInsn(GETSTATIC, SLOT, "MAINHAND", "L" + SLOT + ";");
        method.visitInsn(ARETURN);
        method.visitLabel(off);
        method.visitFrame(F_SAME, 0, null, 0, null);
        method.visitFieldInsn(GETSTATIC, SLOT, "OFFHAND", "L" + SLOT + ";");
        method.visitInsn(ARETURN);
        method.visitMaxs(0, 0);
        node.methods.add(method);
    }
}
