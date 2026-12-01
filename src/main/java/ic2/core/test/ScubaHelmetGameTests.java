package ic2.core.test;

import ic2.core.item.armor.ItemArmorHazmat;
import ic2.core.ref.Ic2Items;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ic2")
@PrefixGameTestTemplate(false)
public class ScubaHelmetGameTests
{
	@GameTest(template = "scuba_helmet")
	public static void breathing(GameTestHelper helper)
	{
		FakePlayer player = FakePlayerFactory.getMinecraft(helper.getLevel());
		player.getInventory().clearContent();
		BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
		helper.getLevel().setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
		helper.getLevel().setBlockAndUpdate(pos.above(), Blocks.WATER.defaultBlockState());
		player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
		player.baseTick();
		helper.assertTrue(player.isEyeInFluid(FluidTags.WATER), "player must be underwater");

		ItemStack helmet = new ItemStack(Ic2Items.HAZMAT_HELMET);
		player.setItemSlot(EquipmentSlot.HEAD, helmet);
		ItemArmorHazmat item = (ItemArmorHazmat) helmet.getItem();
		int threshold = player.getMaxAirSupply() * 4 / 10;
		player.getInventory().setItem(0, new ItemStack(Ic2Items.AIR_CELL, 2));
		player.setAirSupply(threshold + 1);
		item.onInventoryTick(helmet, helper.getLevel(), player, 39, 0);
		helper.assertTrue(player.getAirSupply() == threshold + 1 && player.getInventory().getItem(0).getCount() == 2, "air must not refill above four bubbles");

		player.setAirSupply(threshold);
		item.onInventoryTick(helmet, helper.getLevel(), player, 39, 0);
		helper.assertTrue(player.getAirSupply() == player.getMaxAirSupply(), "air must refill at four bubbles");
		helper.assertTrue(player.getInventory().getItem(0).is(Ic2Items.AIR_CELL) && player.getInventory().getItem(0).getCount() == 1, "one air cell must be consumed");
		helper.assertTrue(player.getInventory().contains(new ItemStack(Ic2Items.EMPTY_CELL)), "empty cell must be returned");

		player.getInventory().setItem(0, ItemStack.EMPTY);
		player.setAirSupply(threshold);
		item.onInventoryTick(helmet, helper.getLevel(), player, 39, 0);
		helper.assertTrue(player.getAirSupply() == threshold, "air must not refill without a cell");

		player.getInventory().setItem(0, new ItemStack(Ic2Items.AIR_CELL));
		item.onInventoryTick(helmet, helper.getLevel(), player, 39, 0);
		helper.assertTrue(player.getInventory().getItem(0).is(Ic2Items.EMPTY_CELL), "single air cell must be replaced with an empty cell");
		helper.assertTrue(player.getAirSupply() == player.getMaxAirSupply(), "single air cell must refill air");

		player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
		player.getInventory().setItem(0, new ItemStack(Ic2Items.AIR_CELL));
		player.setAirSupply(threshold);
		item.onInventoryTick(helmet, helper.getLevel(), player, 39, 0);
		helper.assertTrue(player.getAirSupply() == threshold && player.getInventory().getItem(0).is(Ic2Items.AIR_CELL), "helmet must be worn");

		player.setItemSlot(EquipmentSlot.HEAD, helmet);
		for (int i = 0; i < player.getInventory().items.size(); i++)
		{
			player.getInventory().setItem(i, new ItemStack(Items.STONE, 64));
		}
		player.getInventory().setItem(0, new ItemStack(Ic2Items.AIR_CELL, 2));
		player.setAirSupply(threshold);
		item.onInventoryTick(helmet, helper.getLevel(), player, 39, 0);
		helper.assertTrue(player.getAirSupply() == player.getMaxAirSupply(), "air must refill when inventory is full");
		helper.assertTrue(player.getInventory().getItem(0).getCount() == 1, "one air cell must be consumed when inventory is full");
		helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(3),
			entity -> entity.getItem().is(Ic2Items.EMPTY_CELL) && entity.getItem().getCount() == 1).size() == 1,
			"one empty cell must drop near the player when inventory is full");
		player.getInventory().clearContent();
		helper.succeed();
	}
}
