package ic2.core.block.misc;

import ic2.core.item.ItemIronScaffold;
import ic2.core.ref.Ic2Blocks;
import ic2.core.util.StackUtil;
import ic2.core.util.Util;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ScaffoldBlock extends Block
{
	private static final Direction[] SUPPORTED_FACINGS = { Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST };
	private static final double BORDER = 0.03125;
	// Slightly narrower than the block, so that an entity pressing against a side is inside the block and can climb it.
	private static final VoxelShape COLLISION_SHAPE = Shapes.box(BORDER, 0.0, BORDER, 1.0 - BORDER, 1.0, 1.0 - BORDER);

	private final int maxDistance;

	public ScaffoldBlock(Properties settings, int maxDistance)
	{
		super(settings);
		this.maxDistance = maxDistance;
	}

	@Override
	public void entityInside(BlockState state, Level world, BlockPos pos, Entity entity)
	{
		if (!(entity instanceof Player))
		{
			return;
		}

		entity.resetFallDistance();
		double limit = 0.15;
		Vec3 velocity = entity.getDeltaMovement();
		double y;
		if (entity.isShiftKeyDown())
		{
			y = entity.isInWater() ? 0.02 : 0.08;
		} else if (entity.horizontalCollision)
		{
			y = 0.2;
		} else
		{
			y = Math.max(velocity.y, -0.07);
		}
		entity.setDeltaMovement(Util.limit(velocity.x, -limit, limit), y, Util.limit(velocity.z, -limit, limit));
	}

	@Override
	public VoxelShape getCollisionShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context)
	{
		return COLLISION_SHAPE;
	}

	@Override
	public VoxelShape getBlockSupportShape(BlockState state, BlockGetter world, BlockPos pos)
	{
		return Shapes.block();
	}

	/** Reinforces an iron scaffold with an iron fence. */
	@Override
	public InteractionResult use(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit)
	{
		ItemStack stack = player.getItemInHand(hand);
		if (player.isShiftKeyDown() || !state.is(Ic2Blocks.IRON_SCAFFOLD) || !stack.is(Ic2Blocks.IRON_FENCE.asItem()) || !isPillar(world, pos))
		{
			return InteractionResult.PASS;
		}

		if (!world.isClientSide)
		{
			StackUtil.consumeOrError(player, hand, StackUtil.sameItem(Ic2Blocks.IRON_FENCE), 1);
			world.setBlockAndUpdate(pos, Ic2Blocks.REINFORCED_IRON_SCAFFOLD.defaultBlockState());
		}

		return InteractionResult.sidedSuccess(world.isClientSide);
	}

	/** Hitting a scaffold with the same scaffold in hand places one on top of the pillar. */
	@Override
	public void attack(BlockState state, Level world, BlockPos pos, Player player)
	{
		ItemStack stack = player.getMainHandItem();
		if (world.isClientSide || !stack.is(this.asItem()))
		{
			return;
		}

		while (world.getBlockState(pos).is(this))
		{
			pos = pos.above();
		}

		if (pos.getY() < world.getMaxBuildHeight())
		{
			BlockHitResult hit = new BlockHitResult(Vec3.atBottomCenterOf(pos), Direction.UP, pos, false);
			stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
		}
	}

	/** Lets {@link ItemIronScaffold} extend the structure when a scaffold is used on another one. */
	@Override
	public boolean canBeReplaced(BlockState state, BlockPlaceContext context)
	{
		return context.getItemInHand().getItem() instanceof ItemIronScaffold;
	}

	@Override
	public boolean canSurvive(BlockState state, LevelReader world, BlockPos pos)
	{
		return this.calculateSupport(world, pos).get(pos).strength >= 0;
	}

	@Override
	public void neighborChanged(BlockState state, Level world, BlockPos pos, Block block, BlockPos fromPos, boolean moved)
	{
		if (!world.isClientSide)
		{
			this.checkSupport(world, pos);
		}
	}

	@Override
	public void randomTick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random)
	{
		if (random.nextInt(8) == 0)
		{
			this.checkSupport(world, pos);
		}
	}

	private static boolean isPillar(Level world, BlockPos pos)
	{
		while (world.getBlockState(pos).getBlock() instanceof ScaffoldBlock)
		{
			pos = pos.below();
		}

		return isGround(world, pos, world.getBlockState(pos));
	}

	private static boolean isGround(BlockGetter world, BlockPos pos, BlockState state)
	{
		// Wet foam has no collision, but it holds scaffolds until it hardens.
		return state.is(Ic2Blocks.FOAM) || state.isCollisionShapeFullBlock(world, pos);
	}

	private void checkSupport(Level world, BlockPos start)
	{
		if (!world.getBlockState(start).is(this))
		{
			return;
		}

		Map<BlockPos, Support> results = this.calculateSupport(world, start);
		results.values().removeIf(support -> support.strength >= 0);

		for (Support support : results.values())
		{
			world.setBlock(support.pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
			Block.dropResources(support.block.defaultBlockState(), world, support.pos);
		}

		for (Support support : results.values())
		{
			world.updateNeighborsAt(support.pos, this);
		}
	}

	private Map<BlockPos, Support> calculateSupport(BlockGetter world, BlockPos start)
	{
		Map<BlockPos, Support> results = new HashMap<>();
		Queue<Support> queue = new ArrayDeque<>();
		Set<BlockPos> groundSupports = new HashSet<>();
		Support support = new Support(start, this);
		results.put(start, support);
		queue.add(support);

		while ((support = queue.poll()) != null)
		{
			for (Direction dir : Util.ALL_DIRS)
			{
				BlockPos pos = support.pos.relative(dir);
				if (results.containsKey(pos))
				{
					continue;
				}

				BlockState state = world.getBlockState(pos);
				if (state.getBlock() instanceof ScaffoldBlock block)
				{
					Support next = new Support(pos, block);
					results.put(pos, next);
					queue.add(next);
				} else if (dir == Direction.DOWN && isGround(world, pos, state))
				{
					groundSupports.add(pos);
				}
			}
		}

		// Pillars standing on the ground keep the full strength of their scaffolds.
		for (BlockPos groundPos : groundSupports)
		{
			BlockPos pos = groundPos.above();
			int propagatedStrength = 0;

			while ((support = results.get(pos)) != null)
			{
				int strength;
				if (support.block.maxDistance >= propagatedStrength)
				{
					strength = support.block.maxDistance;
					propagatedStrength = strength - 1;
				} else
				{
					strength = propagatedStrength--;
				}

				if (support.strength < strength)
				{
					support.strength = strength;
					queue.add(support);
				}

				pos = pos.above();
			}
		}

		// Every further step away from a pillar costs one point of strength.
		while ((support = queue.poll()) != null)
		{
			for (Direction dir : SUPPORTED_FACINGS)
			{
				Support next = results.get(support.pos.relative(dir));
				if (next != null && next.strength < support.strength - 1)
				{
					next.strength = support.strength - 1;
					queue.add(next);
				}
			}
		}

		return results;
	}

	private static class Support
	{
		final BlockPos pos;
		final ScaffoldBlock block;
		int strength = -1;

		Support(BlockPos pos, ScaffoldBlock block)
		{
			this.pos = pos;
			this.block = block;
		}
	}
}
