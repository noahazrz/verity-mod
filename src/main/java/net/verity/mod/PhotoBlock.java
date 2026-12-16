package net.verity.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** Bloque que muestra en sus seis caras la imagen de una URL. */
public class PhotoBlock extends Block implements EntityBlock {
    public PhotoBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PhotoBlockEntity(pos, state);
    }

    /** Coloca el bloque en pos y le asigna la imagen. */
    public static void place(Level level, BlockPos pos, String url) {
        level.setBlockAndUpdate(pos, VerityMod.PHOTO_BLOCK.defaultBlockState());
        if (level.getBlockEntity(pos) instanceof PhotoBlockEntity photo) {
            photo.setUrl(url);
        }
    }
}
