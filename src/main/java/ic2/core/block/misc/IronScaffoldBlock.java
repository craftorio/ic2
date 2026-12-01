package ic2.core.block.misc;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.Queue;

public class IronScaffoldBlock extends Block
{
	private static final VoxelShape FRAME = Shapes.or(
		box(0, 14, 0, 16, 16, 16), box(0, 0, 0, 2, 16, 2),
		box(14, 0, 0, 16, 16, 2), box(0, 0, 14, 2, 16, 16),
		box(14, 0, 14, 16, 16, 16));

	public IronScaffoldBlock(Properties properties)
	{
		super(properties);
	}


	@Override
	public boolean canSurvive(BlockState state, LevelReader world, BlockPos pos)
	{
		Map<BlockPos, Integer> distances = new HashMap<>();
		Queue<BlockPos> pending = new ArrayDeque<>();
		distances.put(pos, 0);
		pending.add(pos);
		while (!pending.isEmpty())
		{
			BlockPos current = pending.remove();
			int distance = distances.get(current);
			BlockPos below = current.below();
			BlockState support = world.getBlockState(below);
			if (support.is(this))
			{
				addSupport(below, distance, distances, pending);
			} else if (support.isFaceSturdy(world, below, Direction.UP))
			{
				return true;
			}
			if (distance < 12)
			{
				for (Direction direction : Direction.Plane.HORIZONTAL)
				{
					BlockPos neighbor = current.relative(direction);
					if (world.getBlockState(neighbor).is(this))
					{
						addSupport(neighbor, distance + 1, distances, pending);
					}
				}
			}
		}
		return false;
	}

	private static void addSupport(BlockPos pos, int distance, Map<BlockPos, Integer> distances, Queue<BlockPos> pending)
	{
		if (distance < distances.getOrDefault(pos, 13))
		{
			distances.put(pos, distance);
			pending.add(pos);
		}
	}

	@Override
	public boolean canBeReplaced(BlockState state, BlockPlaceContext context)
	{
		return context.getItemInHand().is(asItem());
	}

	@Override
	public boolean isScaffolding(BlockState state, LevelReader world, BlockPos pos, LivingEntity entity)
	{
		return true;
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context)
	{
		return context.isHoldingItem(asItem()) ? Shapes.block() : FRAME;
	}

	@Override
	public VoxelShape getInteractionShape(BlockState state, BlockGetter world, BlockPos pos)
	{
		return Shapes.block();
	}

	@Override
	public VoxelShape getCollisionShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context)
	{
		return context.isAbove(Shapes.block(), pos, true) && !context.isDescending() ? FRAME : Shapes.empty();
	}
}
