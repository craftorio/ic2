package ic2.core.item.armor;

import ic2.api.item.IHazmatLike;
import ic2.core.Ic2DamageSource;
import ic2.core.ref.Ic2ArmorMaterials;
import ic2.core.ref.Ic2Items;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public class ItemArmorHazmat extends ItemArmorUtility implements IHazmatLike
{
	public ItemArmorHazmat(EquipmentSlot type, Properties settings)
	{
		super(Ic2ArmorMaterials.HAZMAT, settings, type);
	}

	@Override
	public void onInventoryTick(ItemStack stack, Level world, Player player, int slotIndex, int selectedIndex)
	{
		super.onInventoryTick(stack, world, player, slotIndex, selectedIndex);
		if (world.isClientSide || this.getEquipmentSlot() != EquipmentSlot.HEAD
			|| player.getItemBySlot(EquipmentSlot.HEAD) != stack
			|| !player.isEyeInFluid(FluidTags.WATER) || player.getAirSupply() > player.getMaxAirSupply() * 4 / 10)
		{
			return;
		}

		for (int i = 0; i < player.getInventory().items.size(); i++)
		{
			ItemStack cell = player.getInventory().items.get(i);
			if (cell.is(Ic2Items.AIR_CELL))
			{
				ItemStack emptyCell = new ItemStack(Ic2Items.EMPTY_CELL);
				if (cell.getCount() == 1)
				{
					player.getInventory().setItem(i, emptyCell);
				} else
				{
					cell.shrink(1);
					if (!player.getInventory().add(emptyCell))
					{
						player.drop(emptyCell, false);
					}
				}
				player.setAirSupply(player.getMaxAirSupply());
				return;
			}
		}
	}

	public static boolean hasCompleteHazmat(LivingEntity living)
	{
		for (EquipmentSlot slot : EquipmentSlot.values())
		{
			if (slot.getType() == EquipmentSlot.Type.ARMOR)
			{
				ItemStack stack = living.getItemBySlot(slot);
				if (stack == null || !(stack.getItem() instanceof IHazmatLike hazmat))
				{
					return false;
				}

				if (!hazmat.addsProtection(living, slot, stack))
				{
					return false;
				}

				if (hazmat.fullyProtects(living, slot, stack))
				{
					return true;
				}
			}
		}

		return true;
	}

	public static boolean hazmatAbsorbs(DamageSource source)
	{
		return source.is(DamageTypeTags.IS_FIRE)
			|| source == Ic2DamageSource.electricity
			|| source == Ic2DamageSource.radiation;
	}

	@Override
	public boolean addsProtection(LivingEntity entity, EquipmentSlot slot, ItemStack stack)
	{
		return true;
	}

	public boolean absorbFall(ItemStack stack, LivingEntity entity, float distance)
	{
		int fallDamage = Math.max((int) distance - 3, 0);
		if (fallDamage >= 8)
		{
			return false;
		} else
		{
			int armorDamage = (fallDamage + 1) / 2;
			if (armorDamage > 0 && armorDamage <= stack.getMaxDamage() - stack.getDamageValue())
			{
				stack.hurtAndBreak(armorDamage, entity, player -> player.broadcastBreakEvent(this.getEquipmentSlot()));
				return true;
			} else
			{
				return false;
			}
		}
	}
}
