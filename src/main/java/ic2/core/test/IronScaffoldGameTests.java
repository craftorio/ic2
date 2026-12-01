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

	@GameTest(template = "iron_scaffold_support_test", timeoutTicks = 80)
	public static void placementLimitAndRemoval(GameTestHelper helper)
	{
		BlockPos base = new BlockPos(2, 1, 2);
		helper.setBlock(base.below(), Blocks.STONE);
		helper.setBlock(base, Ic2Blocks.IRON_SCAFFOLD);
		FakePlayer player = FakePlayerFactory.getMinecraft(helper.getLevel());
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Ic2Items.IRON_SCAFFOLD, 16));
		for (int x = 1; x <= 12; x++)
		{
			placeScaffold(helper, player, base.east(x));
			helper.assertBlockPresent(Ic2Blocks.IRON_SCAFFOLD, base.east(x));
		}
		placeScaffold(helper, player, base.east(13));
		helper.assertBlockNotPresent(Ic2Blocks.IRON_SCAFFOLD, base.east(13));
		if (player.getItemInHand(InteractionHand.MAIN_HAND).getCount() != 4)
		{
			helper.fail("Only the twelve successful placements should consume scaffolds");
		}
		helper.destroyBlock(base);
		helper.runAfterDelay(20, () -> {
			for (int x = 1; x <= 12; x++)
			{
				helper.assertBlockPresent(Ic2Blocks.IRON_SCAFFOLD, base.east(x));
			}
			placeScaffold(helper, player, base.east(3).north());
			placeScaffold(helper, player, base.east(3).above());
			helper.assertBlockNotPresent(Ic2Blocks.IRON_SCAFFOLD, base.east(3).north());
			helper.assertBlockNotPresent(Ic2Blocks.IRON_SCAFFOLD, base.east(3).above());
			if (player.getItemInHand(InteractionHand.MAIN_HAND).getCount() != 4)
			{
				helper.fail("Placements against unsupported scaffolds must not consume items");
			}
			helper.succeed();
		});
	}

	private static void placeScaffold(GameTestHelper helper, FakePlayer player, BlockPos pos)
	{
		BlockPos absolute = helper.absolutePos(pos);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false);
		Ic2Items.IRON_SCAFFOLD.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
	}
}
