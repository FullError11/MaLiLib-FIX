package malilib_fix.mixin;

import malilib_fix.mixin.accessor.ChunkMapAccessor;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerChunkCache.class)
public class ServerChunkCacheMixin {
	@Shadow
    @Final
	private Thread mainThread;

	@Shadow
	@Final
	public ChunkMap chunkMap;

	@Inject(
			method = "getChunk(IILnet/minecraft/world/level/chunk/status/ChunkStatus;Z)Lnet/minecraft/world/level/chunk/ChunkAccess;",
			at = @At("HEAD"),
			cancellable = true
	)
	private void getLoadedChunkWithoutMainThreadRoundTrip(
			int x, int z, ChunkStatus targetStatus, boolean loadOrGenerate, CallbackInfoReturnable<ChunkAccess> cir) {
		if (targetStatus != ChunkStatus.FULL || Thread.currentThread() == this.mainThread) {
			return;
		}

		ChunkHolder holder = ((ChunkMapAccessor)this.chunkMap).feca$getVisibleChunkIfPresent(ChunkPos.pack(x, z));

		if (holder == null) {
			return;
		}

		// Level.getChunk 会将结果转换为 LevelChunk，所以这里只能返回完全升级的区块；
		// 其他任何情况都必须通过原始加载路径处理。
		if (holder.getChunkIfPresent(targetStatus) instanceof LevelChunk chunk) {
			cir.setReturnValue(chunk);
		}
	}
}