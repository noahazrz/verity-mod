package net.verity.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.verity.mod.client.ClientHooks;

/**
 * Bloque que muestra en sus seis caras una imagen (URL) o un emoji.
 * Con clic derecho se abre el menu para elegirla.
 */
public class PhotoBlock extends Block implements EntityBlock {
    private final boolean emoji;

    public PhotoBlock(BlockBehaviour.Properties properties, boolean emoji) {
        super(properties);
        this.emoji = emoji;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PhotoBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) {
            ClientHooks.openPicker(pos, emoji);
        }
        return InteractionResult.SUCCESS;
    }

    /** Coloca el bloque de fotos en pos y le asigna la imagen. */
    public static void place(Level level, BlockPos pos, String url) {
        level.setBlockAndUpdate(pos, VerityMod.PHOTO_BLOCK.defaultBlockState());
        if (level.getBlockEntity(pos) instanceof PhotoBlockEntity photo) {
            photo.setUrl(url);
        }
    }
}
