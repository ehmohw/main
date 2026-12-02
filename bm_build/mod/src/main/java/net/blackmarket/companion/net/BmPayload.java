package net.blackmarket.companion.net;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** The mod's one message each way: a compound tag. {op:"...", ...} from the player's screen; {screen:"...", ...} back. */
public final class BmPayload {
	private BmPayload() {}

	public record ToServer(CompoundTag tag) implements CustomPacketPayload {
		public static final Type<ToServer> TYPE = new Type<>(Identifier.fromNamespaceAndPath("bmcompanion", "ask"));
		public static final StreamCodec<RegistryFriendlyByteBuf, ToServer> CODEC = ByteBufCodecs.COMPOUND_TAG.map(ToServer::new, ToServer::tag).cast();
		@Override public Type<ToServer> type() { return TYPE; }
	}

	public record ToClient(CompoundTag tag) implements CustomPacketPayload {
		public static final Type<ToClient> TYPE = new Type<>(Identifier.fromNamespaceAndPath("bmcompanion", "show"));
		public static final StreamCodec<RegistryFriendlyByteBuf, ToClient> CODEC = ByteBufCodecs.TRUSTED_COMPOUND_TAG.map(ToClient::new, ToClient::tag).cast();
		@Override public Type<ToClient> type() { return TYPE; }
	}
}
