package ic2.core.test;

import ic2.api.recipe.Recipes;
import ic2.core.ref.Ic2Items;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ic2")
@PrefixGameTestTemplate(false)
public class ScrapBoxGameTests
{
	private static final BlockPos POS = new BlockPos(2, 1, 2);

	@GameTest(template = "scrap_box")
	public static void openScrapBoxInSurvival(GameTestHelper helper)
	{
		openByHand(helper, InteractionHand.MAIN_HAND, false);
	}

	@GameTest(template = "scrap_box")
	public static void openScrapBoxInCreative(GameTestHelper helper)
	{
		openByHand(helper, InteractionHand.OFF_HAND, true);
	}

	private static void openByHand(GameTestHelper helper, InteractionHand hand, boolean creative)
	{
		Player player = helper.makeMockSurvivalPlayer();
		player.getAbilities().instabuild = creative;
		player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(POS)));
		ItemStack boxes = new ItemStack(Ic2Items.SCRAP_BOX, 2);
		player.setItemInHand(hand, boxes);

		var result = boxes.use(helper.getLevel(), player, hand);
		helper.assertTrue(result.getResult().consumesAction(), "Using a scrap box must succeed");
		ItemStack remaining = result.getObject();
		helper.assertTrue(remaining.is(Ic2Items.SCRAP_BOX) && remaining.getCount() == (creative ? 2 : 1),
			"Only survival must consume one box");
		assertSingleDrop(helper);
		helper.succeed();
	}

	@GameTest(template = "scrap_box")
	public static void dispenseScrapBox(GameTestHelper helper)
	{
		dispense(helper, 2);
	}

	@GameTest(template = "scrap_box")
	public static void dispenseLastScrapBox(GameTestHelper helper)
	{
		dispense(helper, 1);
	}

	private static void dispense(GameTestHelper helper, int count)
	{
		helper.setBlock(POS, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.EAST));
		DispenserBlockEntity dispenser = (DispenserBlockEntity) helper.getBlockEntity(POS);
		dispenser.setItem(0, new ItemStack(Ic2Items.SCRAP_BOX, count));
		helper.pulseRedstone(POS.above(), 2);

		helper.runAfterDelay(6, () ->
		{
			ItemStack remaining = dispenser.getItem(0);
			helper.assertTrue(count == 1 ? remaining.isEmpty() : remaining.is(Ic2Items.SCRAP_BOX) && remaining.getCount() == 1,
				"The dispenser must consume exactly one box per pulse");
			assertSingleDrop(helper);
			helper.succeed();
		});
	}

	private static void assertSingleDrop(GameTestHelper helper)
	{
		var items = helper.getEntities(EntityType.ITEM, POS, 2);
		helper.assertTrue(items.size() == 1, "Expected exactly one dropped item");
		ItemStack drop = items.get(0).getItem();
		helper.assertTrue(!drop.is(Ic2Items.SCRAP_BOX), "The scrap box must open instead of dropping itself");
		helper.assertTrue(Recipes.scrapboxDrops.getDrops().keySet().stream().anyMatch(stack -> ItemStack.matches(stack, drop)),
			"The dropped item must come from the scrap box table");
	}
}
