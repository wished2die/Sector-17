import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;

final class UltimateCapabilities implements Opcodes {
    private static final String MC = "net/minecraft/";
    private static final String NEO = "net/neoforged/neoforge/";
    private static final String CAP = NEO + "capabilities/";
    private static final String BRIDGE = "net/mcreator/scpultimate/compat/LegacyCapabilities";
    private static final String TRANSFER = "L" + NEO + "transfer/ResourceHandler;";
    private static final String ITEM_ARGUMENTS = "(L" + MC + "world/item/ItemStack;L" + NEO + "transfer/access/ItemAccess;)";
    private static final String BLOCK_ARGUMENTS = "(L" + MC + "world/WorldlyContainer;L" + MC + "core/Direction;)";
    private static final String LEGACY_ITEM = "L" + NEO + "items/IItemHandler;";
    private static final String LEGACY_FLUID_ITEM = "L" + NEO + "fluids/capability/IFluidHandlerItem;";

    static void adapt(ClassNode node) {
        for (var method : node.methods) {
            for (var instruction : method.instructions) {
                if (instruction instanceof MethodInsnNode call && call.name.equals("getCapability")) adaptQuery(call);
                if (instruction instanceof InvokeDynamicInsnNode dynamic && method.name.equals("registerCapabilities") &&
                    dynamic.name.equals("getCapability")) adaptProvider(dynamic);
            }
        }
    }

    private static void adaptQuery(MethodInsnNode call) {
        String oldOwner = call.owner;
        if (call.desc.equals("(L" + CAP + "ItemCapability;)Ljava/lang/Object;") && oldOwner.equals(MC + "world/item/ItemStack")) {
            call.name = "item";
        } else if (call.desc.equals("(L" + CAP + "EntityCapability;)Ljava/lang/Object;") && oldOwner.equals(MC + "world/entity/Entity")) {
            call.name = "entity";
        } else if (call.desc.equals("(L" + CAP + "BlockCapability;L" + MC + "core/BlockPos;Ljava/lang/Object;)Ljava/lang/Object;") &&
            (oldOwner.equals(NEO + "common/extensions/ILevelExtension") || oldOwner.startsWith(MC))) {
            call.name = "block";
            oldOwner = NEO + "common/extensions/ILevelExtension";
        } else {
            return;
        }
        call.setOpcode(INVOKESTATIC);
        call.itf = false;
        call.owner = BRIDGE;
        call.desc = "(L" + oldOwner + ";" + call.desc.substring(1);
    }

    private static void adaptProvider(InvokeDynamicInsnNode dynamic) {
        Handle old = (Handle) dynamic.bsmArgs[1];
        Type instance = (Type) dynamic.bsmArgs[2];
        if (old.getOwner().equals(NEO + "items/wrapper/SidedInvWrapper")) {
            dynamic.bsmArgs[1] = new Handle(H_INVOKESTATIC, BRIDGE, "blockInventory", BLOCK_ARGUMENTS + TRANSFER, false);
            dynamic.bsmArgs[2] = Type.getMethodType(instance.getDescriptor().replace(LEGACY_ITEM, TRANSFER));
        } else if (old.getName().startsWith("lambda$registerCapabilities$")) {
            String name = switch (instance.getReturnType().getDescriptor()) {
                case LEGACY_ITEM -> "pdaInventory";
                case LEGACY_FLUID_ITEM -> "bucket";
                default -> throw new IllegalStateException("Unknown item capability " + old);
            };
            dynamic.bsmArgs[1] = new Handle(H_INVOKESTATIC, BRIDGE, name, ITEM_ARGUMENTS + TRANSFER, false);
            dynamic.bsmArgs[2] = Type.getMethodType(ITEM_ARGUMENTS + TRANSFER);
        } else {
            throw new IllegalStateException("Unknown capability provider " + old);
        }
    }
}
