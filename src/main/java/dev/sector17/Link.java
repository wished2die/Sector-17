package dev.sector17;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

final class Link {
    // All decisions and timers belong to the server. Client submits only discrete inputs.
    record Input(int key) implements CustomPacketPayload {
        static final Type<Input> TYPE = new Type<>(Sector.id("key"));
        public Type<Input> type() { return TYPE; }
    }
    record Computer(String url,String caption) implements CustomPacketPayload {
        static final Type<Computer> TYPE=new Type<>(Sector.id("ld_computer"));
        public Type<Computer> type(){return TYPE;}
    }
    record State(CompoundTag data) implements CustomPacketPayload {
        static final Type<State> TYPE = new Type<>(Sector.id("state"));
        public Type<State> type() { return TYPE; }
    }
    static void register(RegisterPayloadHandlersEvent e) {
        var r = e.registrar("1");
        r.playToServer(Input.TYPE, StreamCodec.composite(ByteBufCodecs.VAR_INT, Input::key, Input::new),
            (m, ctx) -> { if (ctx.player() instanceof ServerPlayer p && p.isAlive() && !p.isSpectator())
                FieldEvents.input(p, m.key()); });
        r.playToServer(Computer.TYPE, StreamCodec.composite(ByteBufCodecs.stringUtf8(128), Computer::url,
            ByteBufCodecs.stringUtf8(128), Computer::caption, Computer::new),
            (message, ctx) -> { if (ctx.player() instanceof ServerPlayer p && p.isAlive() && !p.isSpectator())
                LDStation.configure(p, message); });
        r.playToClient(State.TYPE, StreamCodec.composite(ByteBufCodecs.COMPOUND_TAG, State::data, State::new));
    }
    static void send(ServerPlayer p, int screen) {
        var source = Profile.of(p);
        var data = new CompoundTag();
        for (String key : source.keySet()) {
            if (!key.startsWith("vault_") && !key.equals("doses")) data.put(key,source.get(key).copy());
        }
        data.putInt("screen", screen);
        PacketDistributor.sendToPlayer(p, new State(data));
    }
}
