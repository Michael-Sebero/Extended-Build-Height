package com.michaelsebero.extendedbuildheight.network;

import com.michaelsebero.extendedbuildheight.ExtendedBuildHeight;
import com.michaelsebero.extendedbuildheight.core.Heights;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

/**
 * Tells the client the server's build height before the client builds its world.
 *
 * <p>The message is sent from {@link FMLNetworkEvent.ServerConnectionFromClientEvent}, which Forge fires right before
 * the server sends {@code SPacketJoinGame}, and before any chunk is sent. On the client it is handled on the network
 * thread as soon as it is decoded, which is ahead of the join-game packet being processed on the main thread. So the
 * client world, its renderer and every client chunk are created with the server's height.
 */
public final class HeightSync {
    private static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel(ExtendedBuildHeight.MODID);

    private HeightSync() {
    }

    public static void register() {
        CHANNEL.registerMessage(Handler.class, HeightMessage.class, 0, Side.CLIENT);
    }

    @SubscribeEvent
    public static void onClientConnecting(FMLNetworkEvent.ServerConnectionFromClientEvent event) {
        event.getManager().sendPacket(CHANNEL.getPacketFrom(new HeightMessage(Heights.server())));
    }

    @SubscribeEvent
    public static void onDisconnected(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        // The next server may not run this mod; until it says otherwise, assume vanilla.
        Heights.resetClientHeight();
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            Heights.resetPopulation();
        }
    }

    public static final class HeightMessage implements IMessage {
        private int height;

        public HeightMessage() {
        }

        HeightMessage(int height) {
            this.height = height;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.height = buf.readInt();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeInt(this.height);
        }
    }

    public static final class Handler implements IMessageHandler<HeightMessage, IMessage> {
        @Override
        public IMessage onMessage(HeightMessage message, MessageContext ctx) {
            // Deliberately not scheduled onto the main thread: it has to land before SPacketJoinGame is processed.
            Heights.setClientHeight(message.height);
            return null;
        }
    }
}
