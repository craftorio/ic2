package ic2.core.item;

import ic2.core.block.misc.ScaffoldBlock;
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
		if (!(world.getBlockState(pos).getBlock() instanceof ScaffoldBlock))
		{
			return context;
		}

		Direction direction = context.isSecondaryUseActive()
			? (context.isInside() ? context.getClickedFace().getOpposite() : context.getClickedFace())
			: (context.getClickedFace() == Direction.UP ? context.getHorizontalDirection() : Direction.UP);
		do
		{
			pos = pos.relative(direction);
		} while (world.isInWorldBounds(pos) && world.getBlockState(pos).getBlock() instanceof ScaffoldBlock);

		if (!world.isInWorldBounds(pos) || !world.getBlockState(pos).canBeReplaced(context))
		{
			return null;
		}
		return BlockPlaceContext.at(context, pos, direction);
	}
}
