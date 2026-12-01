package ic2.core.item;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import javax.annotation.Nullable;

public class ItemIronScaffold extends ItemBlockIc2
{
	public ItemIronScaffold(Block block, Properties properties)
	{
		super(block, properties);
	}

	@Override
	@Nullable
	public BlockPlaceContext updatePlacementContext(BlockPlaceContext context)
	{
		Level world = context.getLevel();
		BlockPos pos = context.getClickedPos();
		if (!world.getBlockState(pos).is(getBlock()))
		{
			return context;
		}

		Direction direction = context.isSecondaryUseActive()
			? (context.isInside() ? context.getClickedFace().getOpposite() : context.getClickedFace())
			: (context.getClickedFace() == Direction.UP ? context.getHorizontalDirection() : Direction.UP);
		do
		{
			pos = pos.relative(direction);
		} while (world.isInWorldBounds(pos) && world.getBlockState(pos).is(getBlock()));

		if (!world.isInWorldBounds(pos) || !world.getBlockState(pos).canBeReplaced(context))
		{
			return null;
		}
		return BlockPlaceContext.at(context, pos, direction);
	}
}
