package ic2.core.item;

import ic2.api.recipe.Recipes;
import ic2.core.ref.Ic2Items;
import net.minecraft.core.BlockSource;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;

public class ItemScrapBox extends Item
{
	public ItemScrapBox(Properties properties)
	{
		super(properties);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
	{
		ItemStack boxes = player.getItemInHand(hand);
		if (!level.isClientSide)
		{
			ItemStack drop = Recipes.scrapboxDrops.getDrop(boxes, false);
			if (drop == null || drop.isEmpty() || player.drop(drop, false) == null)
			{
				return InteractionResultHolder.fail(boxes);
			}

			if (!player.getAbilities().instabuild)
			{
				boxes.shrink(1);
			}
		}

		return InteractionResultHolder.sidedSuccess(boxes, level.isClientSide);
	}

	public static void registerDispenserBehavior()
	{
		DispenserBlock.registerBehavior(Ic2Items.SCRAP_BOX, new DefaultDispenseItemBehavior()
		{
			@Override
			protected ItemStack execute(BlockSource source, ItemStack boxes)
			{
				ItemStack drop = Recipes.scrapboxDrops.getDrop(boxes, true);
				if (drop != null && !drop.isEmpty())
				{
					Direction facing = source.getBlockState().getValue(DispenserBlock.FACING);
					spawnItem(source.getLevel(), drop, 6, facing, DispenserBlock.getDispensePosition(source));
				}
				return boxes;
			}
		});
	}
}
