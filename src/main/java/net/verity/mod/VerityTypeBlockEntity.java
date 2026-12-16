package net.verity.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Sin datos: existe solo para que el renderer dibuje la esfera. La textura sale del propio bloque. */
public class VerityTypeBlockEntity extends BlockEntity {
    public VerityTypeBlockEntity(BlockPos pos, BlockState state) {
        super(VerityMod.TYPE_BLOCK_ENTITY, pos, state);
    }
}
