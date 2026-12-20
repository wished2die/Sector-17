import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import javax.tools.ForwardingJavaFileManager;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.ToolProvider;
import java.util.Map;
import java.util.Set;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;
import static org.objectweb.asm.Opcodes.*;

/** Migrates the original Ultimate client bytecode to NeoForge 21.11.48. */
final class UltimateClient {
    private static final String MC = "net/minecraft/";
    private static final String CLIENT = MC + "client/";
    private static final String RENDERER = CLIENT + "renderer/";
    private static final String ENT_RENDERER = RENDERER + "entity/";
    private static final String PARTICLE = CLIENT + "particle/";
    private static final String SCREEN = CLIENT + "gui/screens/inventory/AbstractContainerScreen";
    private static final String EDIT_BOX = CLIENT + "gui/components/EditBox";
    private static final String KEY = CLIENT + "input/KeyEvent";
    private static final String OLD_PARTICLE = PARTICLE + "TextureSheetParticle";
    private static final String QUAD_PARTICLE = PARTICLE + "SingleQuadParticle";
    private static final String SPRITE = RENDERER + "texture/TextureAtlasSprite";
    private static final String LAYER = QUAD_PARTICLE + "$Layer";
    private static final String CONTEXT = ENT_RENDERER + "EntityRendererProvider$Context";
    private static final String ARMOR_LAYER = ENT_RENDERER + "layers/HumanoidArmorLayer";
    private static final String MODEL = CLIENT + "model/Model";
    private static final String HUMANOID = CLIENT + "model/HumanoidModel";
    private static final String MODEL_PART = CLIENT + "model/geom/ModelPart";
    private static final String MODEL_LAYERS = CLIENT + "model/geom/ModelLayers";
    private static final String ARMOR_SET = ENT_RENDERER + "ArmorModelSet";
    private static final String RENDER_TYPE = RENDERER + "rendertype/RenderType";
    private static final String POSE = "com/mojang/blaze3d/vertex/PoseStack";
    private static final String COLLECTOR = RENDERER + "SubmitNodeCollector";
    private static final String ORDERED = RENDERER + "OrderedSubmitNodeCollector";
    private static final String MULTI_BUFFER = RENDERER + "MultiBufferSource";
    private static final String VERTEX = "com/mojang/blaze3d/vertex/VertexConsumer";
    private static final String ENT_STATE = ENT_RENDERER + "state/EntityRenderState";
    private static final String BLOCK_ENTITY = MC + "world/level/block/entity/BlockEntity";
    private static final String BLOCK_RENDERER = RENDERER + "blockentity/BlockEntityRenderer";
    private static final String BLOCK_STATE = RENDERER + "blockentity/state/BlockEntityRenderState";
    private static final String CRUMBLE = RENDERER + "feature/ModelFeatureRenderer$CrumblingOverlay";
    private static final String CAMERA_STATE = RENDERER + "state/CameraRenderState";
    private static final String VEC = MC + "world/phys/Vec3";
    private static final String HAND_EVENT = "net/neoforged/neoforge/client/event/RenderHandEvent";
    private static final String MOD_CLIENT = "net/mcreator/scpultimate/client/";
    private static final String SUPPORT = MOD_CLIENT + "Ultimate12111Rendering";
    private static final String ULTIMATE_STATE = SUPPORT + "$BlockState";
    private static final String CUSTOM_GEOMETRY = COLLECTOR + "$CustomGeometryRenderer";
    private static final String RENDER_LAYER = ENT_RENDERER + "layers/RenderLayer";
    private static final String ENTITY_RENDERER = ENT_RENDERER + "EntityRenderer";
    private static final String OBJECT = "Ljava/lang/Object;";
    private static final Set<String> TYPE_FACTORIES = Set.of("entityCutout", "entityCutoutNoCull", "entityTranslucent", "eyes");
    private static final Handle LAMBDA = new Handle(H_INVOKESTATIC, "java/lang/invoke/LambdaMetafactory", "metafactory",
        "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodHandle;Ljava/lang/invoke/MethodType;)Ljava/lang/invoke/CallSite;", false);

    static boolean omit(String name) {
        return name.matches("net/mcreator/scpultimate/world/dimension/[^/]+[$][^/$]+SpecialEffectsHandler(?:[$]1)?");
    }

    static boolean adapt(ClassNode node, Map<String, ClassNode> target) {
        if (!node.name.startsWith(MOD_CLIENT)) {
            return false;
        }
        boolean changed = false;
        boolean keyBridge = false;
        boolean resizeBridge = false;
        boolean animationBridge = false;
        boolean blockRenderer = node.interfaces.contains(BLOCK_RENDERER);
        if (blockRenderer && node.signature != null) {
            node.signature = node.signature.replace(";>;",";" + ref(ULTIMATE_STATE) + ">;");
        }
        boolean quad = OLD_PARTICLE.equals(node.superName);
        if (quad) {
            node.superName = QUAD_PARTICLE;
            if (node.signature != null) {
                node.signature = node.signature.replace(OLD_PARTICLE, QUAD_PARTICLE);
            }
            changed = true;
        }

        for (MethodNode method : new ArrayList<>(node.methods)) {
            if (method.name.equals("keyPressed") && method.desc.equals("(III)Z") && node.superName.equals(SCREEN)) {
                keyBridge = true;
            }
            if (method.name.equals("resize") && method.desc.equals("(" + ref(CLIENT + "Minecraft") + "II)V")) {
                resizeBridge = true;
            }
            if (quad && method.name.equals("getRenderType")) {
                method.name = "getLayer";
                method.desc = "()" + ref(LAYER);
                method.instructions.clear();
                method.instructions.add(new FieldInsnNode(GETSTATIC, LAYER, "TRANSLUCENT", ref(LAYER)));
                method.instructions.add(new InsnNode(ARETURN));
            }
            if (method.name.equals("createParticle") && node.interfaces.contains(PARTICLE + "ParticleProvider")) {
                // Both the typed override and its compiler bridge use the new RandomSource parameter.
                method.desc = appendParameter(method.desc, ref(MC + "util/RandomSource"));
                int randomSlot = localEnd(method.desc) - 1;
                for (AbstractInsnNode insn : method.instructions.toArray()) {
                    if (insn instanceof MethodInsnNode call && call.owner.equals(node.name) && call.name.equals("createParticle")) {
                        method.instructions.insertBefore(call, new VarInsnNode(ALOAD, randomSlot));
                        call.desc = appendParameter(call.desc, ref(MC + "util/RandomSource"));
                    }
                }
                changed = true;
            }

            if (method.name.equals("setupAnim") && method.desc.equals("(" + ref(ENT_STATE) + ")V")) {
                animationBridge = true;
            }
            changed |= adaptRenderMethod(node, method);
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (insn instanceof MethodInsnNode call) {
                    changed |= adaptCall(node, method, call);
                } else if (insn instanceof InvokeDynamicInsnNode dynamic) {
                    for (int i = 0; i < dynamic.bsmArgs.length; i++) {
                        if (dynamic.bsmArgs[i] instanceof Handle handle && handle.getOwner().equals(RENDER_TYPE)
                                && TYPE_FACTORIES.contains(handle.getName())) {
                            dynamic.bsmArgs[i] = new Handle(handle.getTag(), RENDER_TYPE + "s", handle.getName(),
                                handle.getDesc(), handle.isInterface());
                            changed = true;
                        }
                    }
                }
            }
        }

        if (animationBridge) {
            MethodNode method = add(node, ACC_PUBLIC | ACC_BRIDGE | ACC_SYNTHETIC, "setupAnim", "(" + OBJECT + ")V");
            aload(method.instructions, 0);
            aload(method.instructions, 1);
            method.instructions.add(new TypeInsnNode(CHECKCAST, ENT_STATE));
            method.instructions.add(invoke(INVOKEVIRTUAL, node.name, "setupAnim", "(" + ref(ENT_STATE) + ")V"));
            method.instructions.add(new InsnNode(RETURN));
            changed = true;
        }
        if (blockRenderer) {
            addBlockRenderState(node);
            changed = true;
        }
        if (keyBridge) {
            MethodNode method = add(node, ACC_PUBLIC, "keyPressed", "(" + ref(KEY) + ")Z");
            aload(method.instructions, 0);
            for (String field : new String[] {"key", "scancode", "modifiers"}) {
                aload(method.instructions, 1);
                method.instructions.add(invoke(INVOKEVIRTUAL, KEY, field, "()I"));
            }
            method.instructions.add(invoke(INVOKEVIRTUAL, node.name, "keyPressed", "(III)Z"));
            method.instructions.add(new InsnNode(IRETURN));
            changed = true;
        }
        if (resizeBridge) {
            MethodNode method = add(node, ACC_PUBLIC, "resize", "(II)V");
            aload(method.instructions, 0);
            method.instructions.add(invoke(INVOKESTATIC, CLIENT + "Minecraft", "getInstance", "()" + ref(CLIENT + "Minecraft")));
            method.instructions.add(new VarInsnNode(ILOAD, 1));
            method.instructions.add(new VarInsnNode(ILOAD, 2));
            method.instructions.add(invoke(INVOKEVIRTUAL, node.name, "resize", "(" + ref(CLIENT + "Minecraft") + "II)V"));
            method.instructions.add(new InsnNode(RETURN));
            changed = true;
        }
        return changed;
    }

    private static boolean adaptCall(ClassNode node, MethodNode method, MethodInsnNode call) {
        if (call.owner.equals(RENDER_TYPE) && TYPE_FACTORIES.contains(call.name)) {
            call.owner = RENDER_TYPE + "s";
        } else if (call.owner.equals(CLIENT + "Camera") && call.name.equals("getEntity")) {
            call.name = "entity";
        } else if (call.owner.equals(CLIENT + "animation/Keyframe") && call.name.equals("<init>")) {
            call.desc = call.desc.replace("Lorg/joml/Vector3f;", "Lorg/joml/Vector3fc;");
        } else if (call.owner.equals(CLIENT + "model/EntityModel") && call.name.equals("setupAnim")) {
            call.owner = MODEL;
            call.desc = "(" + OBJECT + ")V";
        } else if (call.owner.equals(OLD_PARTICLE)) {
            call.owner = QUAD_PARTICLE;
            if (call.name.equals("<init>")) {
                InsnList sprite = new InsnList();
                aload(sprite, 14);
                sprite.add(new InsnNode(ICONST_0));
                sprite.add(new InsnNode(ICONST_1));
                sprite.add(invoke(INVOKEINTERFACE, PARTICLE + "SpriteSet", "get", "(II)" + ref(SPRITE)));
                method.instructions.insertBefore(call, sprite);
                call.desc = appendParameter(call.desc, ref(SPRITE));
            }
        } else if ((call.owner.equals(SCREEN) || call.owner.equals(EDIT_BOX))
                && call.name.equals("keyPressed") && call.desc.equals("(III)Z")) {
            InsnList event = new InsnList();
            int first = Math.max(method.maxLocals, localEnd(method.desc));
            for (int index = first + 2; index >= first; index--) {
                event.add(new VarInsnNode(ISTORE, index));
            }
            event.add(new TypeInsnNode(NEW, KEY));
            event.add(new InsnNode(DUP));
            for (int index = first; index <= first + 2; index++) {
                event.add(new VarInsnNode(ILOAD, index));
            }
            event.add(invoke(INVOKESPECIAL, KEY, "<init>", "(III)V"));
            method.instructions.insertBefore(call, event);
            call.desc = "(" + ref(KEY) + ")Z";
        } else if (call.owner.equals(SCREEN) && call.name.equals("resize")
                && call.desc.equals("(" + ref(CLIENT + "Minecraft") + "II)V")) {
            InsnList dimensions = new InsnList();
            int first = Math.max(method.maxLocals, localEnd(method.desc));
            dimensions.add(new VarInsnNode(ISTORE, first + 1));
            dimensions.add(new VarInsnNode(ISTORE, first));
            dimensions.add(new InsnNode(POP));
            dimensions.add(new VarInsnNode(ILOAD, first));
            dimensions.add(new VarInsnNode(ILOAD, first + 1));
            method.instructions.insertBefore(call, dimensions);
            call.desc = "(II)V";
        } else if (call.owner.equals(ARMOR_LAYER) && call.name.equals("<init>") && call.desc.contains(ref(HUMANOID))) {
            adaptArmor(method, call);
        } else {
            return false;
        }
        return true;
    }

    private static void adaptArmor(MethodNode method, MethodInsnNode ctor) {
        for (AbstractInsnNode insn = ctor.getPrevious(); insn != null; insn = insn.getPrevious()) {
            if (!(insn instanceof FieldInsnNode field) || !field.owner.equals(MODEL_LAYERS)
                    || !field.name.equals("PLAYER_INNER_ARMOR")) {
                continue;
            }
            AbstractInsnNode start = field.getPrevious().getPrevious().getPrevious();
            AbstractInsnNode equipmentLoad = ctor.getPrevious().getPrevious();
            InsnList models = new InsnList();
            models.add(new FieldInsnNode(GETSTATIC, MODEL_LAYERS, "PLAYER_ARMOR", ref(ARMOR_SET)));
            aload(models, 1);
            models.add(invoke(INVOKEVIRTUAL, CONTEXT, "getModelSet", "()" + ref(CLIENT + "model/geom/EntityModelSet")));
            Type erased = Type.getMethodType("(" + OBJECT + ")" + OBJECT);
            Type constructor = Type.getMethodType("(" + ref(MODEL_PART) + ")" + ref(HUMANOID));
            models.add(new InvokeDynamicInsnNode("apply", "()Ljava/util/function/Function;", LAMBDA, erased,
                new Handle(H_NEWINVOKESPECIAL, HUMANOID, "<init>", "(" + ref(MODEL_PART) + ")V", false), constructor));
            models.add(invoke(INVOKESTATIC, ARMOR_SET, "bake",
                "(" + ref(ARMOR_SET) + ref(CLIENT + "model/geom/EntityModelSet") + "Ljava/util/function/Function;)" + ref(ARMOR_SET)));
            method.instructions.insertBefore(start, models);
            while (start != equipmentLoad) {
                AbstractInsnNode next = start.getNext();
                method.instructions.remove(start);
                start = next;
            }
            ctor.desc = ctor.desc.replace(ref(HUMANOID) + ref(HUMANOID), ref(ARMOR_SET));
            return;
        }
        throw new IllegalStateException("Unexpected Ultimate armor constructor");
    }

    private static boolean adaptRenderMethod(ClassNode node, MethodNode method) {
        boolean block = node.interfaces.contains(BLOCK_RENDERER);
        boolean layer = RENDER_LAYER.equals(node.superName);
        boolean entity = ENTITY_RENDERER.equals(node.superName) && method.name.equals("render");
        boolean preview = entity && node.name.endsWith("/StructurePreviewRenderer");
        boolean hand = method.desc.equals("(" + ref(HAND_EVENT) + ")V");
        if (!method.desc.contains(ref(MULTI_BUFFER)) && !hand) {
            return false;
        }
        if (!block && !layer && !entity && !hand) {
            return false;
        }

        if (block || entity) {
            if ((method.access & ACC_BRIDGE) != 0) {
                node.methods.remove(method);
                return true;
            }
            if (block) {
                addBlockSubmit(node, method);
            } else {
                addEntitySubmit(node, method, preview);
            }
            method.name = "renderUltimate";
            method.access = ACC_PRIVATE;
        } else if (layer) {
            method.name = "submit";
        }
        if (!hand) {
            method.desc = method.desc.replace(ref(MULTI_BUFFER), ref(preview ? VERTEX : COLLECTOR));
        }

        int collector = hand ? -1 : block ? 4 : layer ? 2 : 3;
        for (AbstractInsnNode insn : method.instructions.toArray()) {
            if (!(insn instanceof MethodInsnNode call)) {
                continue;
            }
            if (hand && call.owner.equals(HAND_EVENT) && call.name.equals("getMultiBufferSource")) {
                call.name = "getSubmitNodeCollector";
                call.desc = "()" + ref(COLLECTOR);
                if (!(call.getNext() instanceof VarInsnNode store) || store.getOpcode() != ASTORE) {
                    throw new IllegalStateException("Unexpected hand event consumer local in " + node.name);
                }
                collector = store.var;
            } else if (call.owner.equals(MULTI_BUFFER) && call.name.equals("getBuffer")) {
                if (preview) {
                    // The submit bridge collects the texture and supplies the selected consumer.
                    method.instructions.remove(call.getPrevious());
                    method.instructions.remove(call.getPrevious());
                } else {
                    InsnList useType = new InsnList();
                    useType.add(new InsnNode(SWAP));
                    useType.add(new InsnNode(POP));
                    method.instructions.insertBefore(call, useType);
                }
                method.instructions.remove(call);
            } else if (layer && call.name.equals("render") && call.owner.equals(node.name)) {
                call.name = "submit";
                call.desc = call.desc.replace(ref(MULTI_BUFFER), ref(COLLECTOR));
            } else if (layer && call.name.equals("getParentModel")) {
                InsnList poseParent = new InsnList();
                poseParent.add(new InsnNode(DUP));
                aload(poseParent, 4);
                poseParent.add(invoke(INVOKEVIRTUAL, MODEL, "setupAnim", "(" + OBJECT + ")V"));
                method.instructions.insert(call, poseParent);
            } else if (call.name.equals("renderToBuffer") || (call.owner.equals(MODEL_PART) && call.name.equals("render"))) {
                if (collector < 0 || !call.desc.equals("(" + ref(POSE) + ref(VERTEX) + "II)V")) {
                    throw new IllegalStateException("Unexpected Ultimate model draw in " + node.name);
                }
                method.instructions.insertBefore(call, new VarInsnNode(ALOAD, collector));
                String receiver = call.owner.equals(MODEL_PART) ? MODEL_PART : MODEL;
                method.instructions.set(call, invoke(INVOKESTATIC, SUPPORT, "submit",
                    "(" + ref(receiver) + ref(POSE) + ref(RENDER_TYPE) + "II" + ref(COLLECTOR) + ")V"));
            } else if (block && call.owner.equals(ENT_RENDERER + "ItemRenderer") && call.name.equals("renderStatic")) {
                String desc = "(" + ref(call.owner) + call.desc.substring(1).replace(ref(MULTI_BUFFER), ref(COLLECTOR));
                method.instructions.set(call, invoke(INVOKESTATIC, SUPPORT, "submitItem", desc));
            } else if (entity && call.owner.equals(ENTITY_RENDERER) && call.name.equals("render")) {
                for (int i = 0; i < 5; i++) {
                    method.instructions.remove(call.getPrevious());
                }
                method.instructions.remove(call);
            }
        }
        return true;
    }

    private static void addEntitySubmit(ClassNode node, MethodNode original, boolean preview) {
        String desc = "(" + ref(ENT_STATE) + ref(POSE) + ref(COLLECTOR) + ref(CAMERA_STATE) + ")V";
        MethodNode submit = add(node, ACC_PUBLIC, "submit", desc);
        InsnList code = submit.instructions;
        String oldState = Type.getArgumentTypes(original.desc)[0].getInternalName();
        String renderDesc = original.desc.replace(ref(MULTI_BUFFER), ref(preview ? VERTEX : COLLECTOR));

        if (preview) {
            aload(code, 3);
            aload(code, 2);
            code.add(new FieldInsnNode(GETSTATIC, node.name, "BOX_TEXTURE", ref(MC + "resources/Identifier")));
            code.add(invoke(INVOKESTATIC, RENDER_TYPE + "s", "entityTranslucent", "(" + ref(MC + "resources/Identifier") + ")" + ref(RENDER_TYPE)));
            aload(code, 0);
            aload(code, 1);
            code.add(new TypeInsnNode(CHECKCAST, oldState));
            String geometry = "(" + ref(POSE + "$Pose") + ref(VERTEX) + ")V";
            String callback = "(" + ref(oldState) + geometry.substring(1);
            code.add(new InvokeDynamicInsnNode("render", "(" + ref(node.name) + ref(oldState) + ")" + ref(CUSTOM_GEOMETRY),
                LAMBDA, Type.getMethodType(geometry), new Handle(H_INVOKEVIRTUAL, node.name,
                "renderUltimateGeometry", callback, false), Type.getMethodType(geometry)));
            code.add(invoke(INVOKEINTERFACE, ORDERED, "submitCustomGeometry", "(" + ref(POSE) + ref(RENDER_TYPE) + ref(CUSTOM_GEOMETRY) + ")V"));
            MethodNode draw = add(node, ACC_PRIVATE, "renderUltimateGeometry", callback);
            aload(draw.instructions, 0);
            aload(draw.instructions, 1);
            aload(draw.instructions, 2);
            draw.instructions.add(invoke(INVOKESTATIC, SUPPORT, "poseStack", "(" + ref(POSE + "$Pose") + ")" + ref(POSE)));
            aload(draw.instructions, 3);
            draw.instructions.add(new InsnNode(ICONST_0));
            draw.instructions.add(invoke(INVOKEVIRTUAL, node.name, "renderUltimate", renderDesc));
            draw.instructions.add(new InsnNode(RETURN));
        } else {
            aload(code, 0);
            aload(code, 1);
            code.add(new TypeInsnNode(CHECKCAST, oldState));
            aload(code, 2);
            aload(code, 3);
            aload(code, 1);
            code.add(new FieldInsnNode(GETFIELD, ENT_STATE, "lightCoords", "I"));
            code.add(invoke(INVOKEVIRTUAL, node.name, "renderUltimate", renderDesc));
            for (int index = 0; index < 5; index++) {
                aload(code, index);
            }
            code.add(invoke(INVOKESPECIAL, ENTITY_RENDERER, "submit", desc));
        }
        code.add(new InsnNode(RETURN));
    }

    private static void addBlockSubmit(ClassNode node, MethodNode original) {
        String desc = "(" + ref(BLOCK_STATE) + ref(POSE) + ref(COLLECTOR) + ref(CAMERA_STATE) + ")V";
        MethodNode submit = add(node, ACC_PUBLIC, "submit", desc);
        InsnList code = submit.instructions;
        String oldBlock = Type.getArgumentTypes(original.desc)[0].getInternalName();
        aload(code, 0);
        aload(code, 1);
        code.add(new TypeInsnNode(CHECKCAST, ULTIMATE_STATE));
        code.add(new FieldInsnNode(GETFIELD, ULTIMATE_STATE, "entity", ref(BLOCK_ENTITY)));
        code.add(new TypeInsnNode(CHECKCAST, oldBlock));
        aload(code, 1);
        code.add(new TypeInsnNode(CHECKCAST, ULTIMATE_STATE));
        code.add(new FieldInsnNode(GETFIELD, ULTIMATE_STATE, "partialTick", "F"));
        aload(code, 2);
        aload(code, 3);
        aload(code, 1);
        code.add(new FieldInsnNode(GETFIELD, BLOCK_STATE, "lightCoords", "I"));
        code.add(new FieldInsnNode(GETSTATIC, RENDERER + "texture/OverlayTexture", "NO_OVERLAY", "I"));
        aload(code, 4);
        code.add(new FieldInsnNode(GETFIELD, CAMERA_STATE, "pos", ref(VEC)));
        code.add(invoke(INVOKEVIRTUAL, node.name, "renderUltimate", original.desc.replace(ref(MULTI_BUFFER), ref(COLLECTOR))));
        code.add(new InsnNode(RETURN));
    }

    private static void addBlockRenderState(ClassNode node) {
        MethodNode create = add(node, ACC_PUBLIC, "createRenderState", "()" + ref(BLOCK_STATE));
        create.instructions.add(new TypeInsnNode(NEW, ULTIMATE_STATE));
        create.instructions.add(new InsnNode(DUP));
        create.instructions.add(invoke(INVOKESPECIAL, ULTIMATE_STATE, "<init>", "()V"));
        create.instructions.add(new InsnNode(ARETURN));

        String desc = "(" + ref(BLOCK_ENTITY) + ref(BLOCK_STATE) + "F" + ref(VEC) + ref(CRUMBLE) + ")V";
        MethodNode extract = add(node, ACC_PUBLIC, "extractRenderState", desc);
        InsnList code = extract.instructions;
        aload(code, 0);
        aload(code, 1);
        aload(code, 2);
        code.add(new VarInsnNode(FLOAD, 3));
        aload(code, 4);
        aload(code, 5);
        code.add(new MethodInsnNode(INVOKESPECIAL, BLOCK_RENDERER, "extractRenderState", desc, true));
        aload(code, 2);
        code.add(new TypeInsnNode(CHECKCAST, ULTIMATE_STATE));
        code.add(new InsnNode(DUP));
        aload(code, 1);
        code.add(new FieldInsnNode(PUTFIELD, ULTIMATE_STATE, "entity", ref(BLOCK_ENTITY)));
        code.add(new VarInsnNode(FLOAD, 3));
        code.add(new FieldInsnNode(PUTFIELD, ULTIMATE_STATE, "partialTick", "F"));
        code.add(new InsnNode(RETURN));
    }

    static Map<String, byte[]> supportClasses(Path targetJar) throws IOException {
        var compiler = ToolProvider.getSystemJavaCompiler();
        var output = new LinkedHashMap<String, ByteArrayOutputStream>();
        try (var files = compiler.getStandardFileManager(null, null, null);
                var memory = new ForwardingJavaFileManager<>(files) {
                    @Override
                    public JavaFileObject getJavaFileForOutput(Location location, String name,
                            JavaFileObject.Kind kind, javax.tools.FileObject source) {
                        var bytes = new ByteArrayOutputStream();
                        output.put(name.replace('.', '/'), bytes);
                        return new SimpleJavaFileObject(URI.create("mem:///" + name.replace('.', '/') + kind.extension), kind) {
                            @Override
                            public ByteArrayOutputStream openOutputStream() {
                                return bytes;
                            }
                        };
                    }
                }) {
            var source = new SimpleJavaFileObject(URI.create("mem:///" + SUPPORT + ".java"), JavaFileObject.Kind.SOURCE) {
                @Override
                public CharSequence getCharContent(boolean ignoreEncodingErrors) {
                    return SUPPORT_SOURCE;
                }
            };
            var errors = new java.io.StringWriter();
            if (!compiler.getTask(errors, memory, null, List.of("--release", "21", "-proc:none",
                    "-classpath", targetJar.toString()), null, List.of(source)).call()) {
                throw new IOException("Unable to compile Ultimate client renderer support:\n" + errors);
            }
        }
        var result = new LinkedHashMap<String, byte[]>();
        output.forEach((name, bytes) -> result.put(name, bytes.toByteArray()));
        return result;
    }

    private static final String SUPPORT_SOURCE = """
        package net.mcreator.scpultimate.client;

        import com.mojang.blaze3d.vertex.PoseStack;
        import java.util.List;
        import net.minecraft.client.Minecraft;
        import net.minecraft.client.model.Model;
        import net.minecraft.client.model.geom.ModelPart;
        import net.minecraft.client.model.geom.PartPose;
        import net.minecraft.client.renderer.SubmitNodeCollector;
        import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
        import net.minecraft.client.renderer.entity.ItemRenderer;
        import net.minecraft.client.renderer.item.ItemStackRenderState;
        import net.minecraft.client.renderer.rendertype.RenderType;
        import net.minecraft.world.item.ItemDisplayContext;
        import net.minecraft.world.item.ItemStack;
        import net.minecraft.world.level.Level;
        import net.minecraft.world.level.block.entity.BlockEntity;

        public final class Ultimate12111Rendering {
            public static final class BlockState extends BlockEntityRenderState {
                public BlockEntity entity;
                public float partialTick;
            }

            public static PoseStack poseStack(PoseStack.Pose pose) {
                PoseStack stack = new PoseStack();
                stack.last().set(pose);
                return stack;
            }

            public static void submit(Model<?> model, PoseStack stack, RenderType type, int light, int overlay,
                    SubmitNodeCollector output) {
                submit(model.root(), stack, type, light, overlay, output);
            }

            private record Shape(PartPose pose, boolean visible, boolean skipDraw) {
                Shape(ModelPart part) {
                    this(part.storePose(), part.visible, part.skipDraw);
                }

                void apply(ModelPart part) {
                    part.loadPose(pose);
                    part.visible = visible;
                    part.skipDraw = skipDraw;
                }
            }

            private static Shape[] snapshot(List<ModelPart> parts) {
                return parts.stream().map(Shape::new).toArray(Shape[]::new);
            }

            private static void restore(List<ModelPart> parts, Shape[] poses) {
                for (int index = 0; index < poses.length; index++) {
                    poses[index].apply(parts.get(index));
                }
            }

            public static void submit(ModelPart root, PoseStack stack, RenderType type, int light, int overlay,
                    SubmitNodeCollector output) {
                // Engines can reuse one animated model for several submissions in the same frame.
                List<ModelPart> parts = root.getAllParts();
                Shape[] submitted = snapshot(parts);
                output.submitCustomGeometry(stack, type, (pose, consumer) -> {
                    Shape[] previous = snapshot(parts);
                    try {
                        restore(parts, submitted);
                        root.render(poseStack(pose), consumer, light, overlay);
                    } finally {
                        restore(parts, previous);
                    }
                });
            }

            public static void submitItem(ItemRenderer renderer, ItemStack stack, ItemDisplayContext display,
                    int light, int overlay, PoseStack poses, SubmitNodeCollector output, Level level, int seed) {
                ItemStackRenderState state = new ItemStackRenderState();
                Minecraft.getInstance().getItemModelResolver().updateForTopItem(state, stack, display, level, null, seed);
                state.submit(poses, output, light, overlay, 0);
            }
        }
        """;

    private static String appendParameter(String desc, String param) {
        return desc.replace(")", param + ")");
    }

    private static int localEnd(String desc) {
        int next = 1;
        for (Type arg : Type.getArgumentTypes(desc)) {
            next += arg.getSize();
        }
        return next;
    }

    private static String ref(String name) {
        return "L" + name + ";";
    }

    private static MethodNode add(ClassNode owner, int access, String name, String desc) {
        MethodNode method = new MethodNode(access, name, desc, null, null);
        owner.methods.add(method);
        return method;
    }

    private static MethodInsnNode invoke(int opcode, String owner, String name, String desc) {
        return new MethodInsnNode(opcode, owner, name, desc, opcode == INVOKEINTERFACE);
    }

    private static void aload(InsnList list, int index) {
        list.add(new VarInsnNode(ALOAD, index));
    }
}
