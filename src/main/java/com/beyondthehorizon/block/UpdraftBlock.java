package com.beyondthehorizon.block;

import com.beyondthehorizon.config.HorizonConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Columna de viento invisible: empuja hacia arriba y anula el dano por caida. Agacharse = mantener altura. */
public class UpdraftBlock extends Block {
    public UpdraftBlock(Properties properties) {
        super(properties);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return Shapes.empty();
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        double strength = HorizonConfig.UPDRAFT_STRENGTH.get();
        if (strength <= 0.0 || entity.isSpectator()) return;
        Vec3 v = entity.getDeltaMovement();
        double vy = entity.isShiftKeyDown() ? v.y * 0.6 : Math.min(v.y + 0.08 * strength, 0.55 * strength);
        entity.setDeltaMovement(v.x, vy, v.z);
        entity.fallDistance = 0.0F;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        if (r.nextInt(12) == 0) {
            level.addParticle(ParticleTypes.CLOUD, pos.getX() + r.nextDouble(), pos.getY() + r.nextDouble(),
                    pos.getZ() + r.nextDouble(), 0.0, 0.12, 0.0);
        }
    }
}
