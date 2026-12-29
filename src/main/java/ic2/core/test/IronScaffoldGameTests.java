package ic2.core.test;

import ic2.core.block.misc.FoamBlock;
import ic2.core.fluid.Ic2FluidStack;
import ic2.core.fluid.StandardFluidItem;
import ic2.core.ref.Ic2Blocks;
import ic2.core.ref.Ic2Fluids;
import ic2.core.ref.Ic2Items;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ic2")
@PrefixGameTestTemplate(false)
public class IronScaffoldGameTests
{
	@GameTest(template = "iron_scaffold_test")
	public static void sprayAndHarden(GameTestHelper helper)
	{
		BlockPos first = new BlockPos(2, 1, 2);
		BlockPos second = first.above();
		helper.setBlock(first.below(), Blocks.STONE);
		helper.setBlock(first, Ic2Blocks.IRON_SCAFFOLD);
		helper.setBlock(second, Ic2Blocks.IRON_SCAFFOLD);
		FakePlayer player = FakePlayerFactory.getMinecraft(helper.getLevel());
		ItemStack sprayer = new ItemStack(Ic2Items.FOAM_SPRAYER);
		StandardFluidItem.setFs(sprayer, Ic2FluidStack.create(Ic2Fluids.CONSTRUCTION_FOAM.still(), 300));
		player.setItemInHand(InteractionHand.MAIN_HAND, sprayer);
		BlockPos absolute = helper.absolutePos(first);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false);
		Ic2Items.FOAM_SPRAYER.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
		for (BlockPos pos : new BlockPos[] { first, second })
		{
			var state = helper.getBlockState(pos);
			if (!state.is(Ic2Blocks.FOAM) || state.getValue(FoamBlock.typeProperty) != FoamBlock.FoamType.reinforced)
			{
				helper.fail("Iron scaffold did not become reinforced foam at " + pos);
			}
		}
		if (Ic2FluidStack.get(sprayer).getAmountMb() != 100)
		{
			helper.fail("Spraying two scaffolds must consume 200 mB");
		}
		if (!helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(absolute).inflate(3)).isEmpty())
		{
			helper.fail("Sprayed iron scaffolds must not drop items");
		}
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SAND, 2));
		helper.getBlockState(first).use(helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
		if (!helper.getBlockState(first).is(Ic2Blocks.REINFORCED_STONE))
		{
			helper.fail("Sand must harden reinforced foam into reinforced stone");
		}
		if (player.getItemInHand(InteractionHand.MAIN_HAND).getCount() != 1)
		{
			helper.fail("Hardening must consume one sand");
		}
		helper.succeed();
	}

	@GameTest(template = "iron_scaffold_support_test", batch = "scaffold_plain")
	public static void plainReachesFiveAndCollapses(GameTestHelper helper)
	{
		reachAndCollapse(helper, false, 5);
	}

	@GameTest(template = "iron_scaffold_support_test", batch = "scaffold_reinforced")
	public static void reinforcedReachesTwelveAndCollapses(GameTestHelper helper)
	{
		reachAndCollapse(helper, true, 12);
	}

	private static void reachAndCollapse(GameTestHelper helper, boolean reinforce, int reach)
	{
		BlockPos base = new BlockPos(2, 1, 2);
		helper.setBlock(base.below(), Blocks.STONE);
		helper.setBlock(base, Ic2Blocks.IRON_SCAFFOLD);
		Player player = helper.makeMockSurvivalPlayer();
		if (reinforce)
		{
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Ic2Items.IRON_FENCE, 2));
			helper.getBlockState(base).use(helper.getLevel(), player, InteractionHand.MAIN_HAND, hit(helper, base, Direction.UP));
			helper.assertBlockPresent(Ic2Blocks.REINFORCED_IRON_SCAFFOLD, base);
			helper.assertTrue(player.getMainHandItem().getCount() == 1, "Reinforcing must consume one fence");
		}
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Ic2Items.IRON_SCAFFOLD, 16));
		// Always click the first scaffold: the row must extend by itself in the direction the player looks.
		player.setYRot(-90.0F);
		for (int x = 0; x <= reach; x++)
		{
			player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit(helper, base, Direction.UP)));
		}
		for (int x = 1; x <= reach; x++)
		{
			helper.assertBlockPresent(Ic2Blocks.IRON_SCAFFOLD, base.east(x));
		}
		helper.assertBlockNotPresent(Ic2Blocks.IRON_SCAFFOLD, base.east(reach + 1));
		helper.assertTrue(player.getMainHandItem().getCount() == 16 - reach, "Only successful placements must consume scaffolds");

		helper.setBlock(base.below(), Blocks.AIR);
		for (int x = 0; x <= reach; x++)
		{
			helper.assertBlockPresent(Blocks.AIR, base.east(x));
		}
		helper.assertTrue(countDrops(helper, base, Ic2Items.IRON_SCAFFOLD) == reach + 1, "Every collapsed scaffold must drop");
		helper.assertTrue(countDrops(helper, base, Ic2Items.IRON_FENCE) == (reinforce ? 1 : 0), "Only a reinforced scaffold must return its fence");
		helper.succeed();
	}

	@GameTest(template = "iron_scaffold_support_test", batch = "scaffold_partial")
	public static void onlyUnsupportedPartCollapses(GameTestHelper helper)
	{
		BlockPos base = new BlockPos(2, 1, 2);
		helper.setBlock(base.below(), Blocks.STONE);
		helper.setBlock(base.east(6).below(), Blocks.STONE);
		helper.setBlock(base, Ic2Blocks.IRON_SCAFFOLD);
		helper.setBlock(base.east(6), Ic2Blocks.IRON_SCAFFOLD);
		for (int x = 1; x <= 5; x++)
		{
			helper.setBlock(base.east(x), Ic2Blocks.IRON_SCAFFOLD);
		}
		// Five steps from the second pillar is the limit, so this branch only holds while the first one stands.
		BlockPos branch = base.east(1).north();
		helper.setBlock(branch, Ic2Blocks.IRON_SCAFFOLD);
		helper.assertBlockPresent(Ic2Blocks.IRON_SCAFFOLD, branch);
		helper.setBlock(base, Blocks.AIR);
		helper.assertBlockNotPresent(Ic2Blocks.IRON_SCAFFOLD, branch);
		for (int x = 1; x <= 6; x++)
		{
			helper.assertBlockPresent(Ic2Blocks.IRON_SCAFFOLD, base.east(x));
		}
		helper.succeed();
	}

	@GameTest(template = "iron_scaffold_test", batch = "scaffold_attack")
	public static void hittingExtendsPillar(GameTestHelper helper)
	{
		BlockPos first = new BlockPos(2, 1, 2);
		helper.setBlock(first.below(), Blocks.STONE);
		helper.setBlock(first, Ic2Blocks.IRON_SCAFFOLD);
		Player player = helper.makeMockSurvivalPlayer();
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Ic2Items.IRON_SCAFFOLD, 2));
		helper.getBlockState(first).attack(helper.getLevel(), helper.absolutePos(first), player);
		helper.assertBlockPresent(Ic2Blocks.IRON_SCAFFOLD, first.above());
		helper.assertTrue(player.getMainHandItem().getCount() == 1, "Extending the pillar must consume one scaffold");
		helper.succeed();
	}

	@GameTest(template = "iron_scaffold_test", batch = "scaffold_side")
	public static void clickingSideExtendsUp(GameTestHelper helper)
	{
		BlockPos first = new BlockPos(2, 1, 2);
		helper.setBlock(first.below(), Blocks.STONE);
		helper.setBlock(first, Ic2Blocks.REINFORCED_IRON_SCAFFOLD);
		Player player = helper.makeMockSurvivalPlayer();
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Ic2Items.IRON_SCAFFOLD, 2));
		player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit(helper, first, Direction.EAST)));
		helper.assertBlockPresent(Ic2Blocks.REINFORCED_IRON_SCAFFOLD, first);
		helper.assertBlockPresent(Ic2Blocks.IRON_SCAFFOLD, first.above());
		helper.assertTrue(player.getMainHandItem().getCount() == 1, "Extending must consume one scaffold");
		helper.succeed();
	}

	@GameTest(template = "iron_scaffold_test", batch = "scaffold_foam")
	public static void foamHoldsScaffoldsAndReturnsFence(GameTestHelper helper)
	{
		BlockPos first = new BlockPos(2, 1, 2);
		helper.setBlock(first.below(), Blocks.STONE);
		helper.setBlock(first, Ic2Blocks.REINFORCED_IRON_SCAFFOLD);
		helper.setBlock(first.above(), Ic2Blocks.IRON_SCAFFOLD);
		Player player = helper.makeMockSurvivalPlayer();
		ItemStack sprayer = new ItemStack(Ic2Items.FOAM_SPRAYER);
		StandardFluidItem.setFs(sprayer, Ic2FluidStack.create(Ic2Fluids.CONSTRUCTION_FOAM.still(), 100));
		player.setItemInHand(InteractionHand.MAIN_HAND, sprayer);
		sprayer.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit(helper, first, Direction.UP)));
		helper.assertBlockPresent(Ic2Blocks.FOAM, first);
		helper.assertBlockPresent(Ic2Blocks.IRON_SCAFFOLD, first.above());
		helper.assertTrue(countDrops(helper, first, Ic2Items.IRON_FENCE) == 1, "Spraying a reinforced scaffold must return the fence");
		helper.succeed();
	}

	private static BlockHitResult hit(GameTestHelper helper, BlockPos pos, Direction side)
	{
		BlockPos absolute = helper.absolutePos(pos);
		return new BlockHitResult(Vec3.atCenterOf(absolute), side, absolute, false);
	}

	private static int countDrops(GameTestHelper helper, BlockPos pos, Item item)
	{
		return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(pos)).inflate(16, 4, 3)).stream()
			.filter(entity -> entity.getItem().is(item)).mapToInt(entity -> entity.getItem().getCount()).sum();
	}
}
