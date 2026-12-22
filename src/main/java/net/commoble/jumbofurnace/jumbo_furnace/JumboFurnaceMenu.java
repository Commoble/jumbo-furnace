package net.commoble.jumbofurnace.jumbo_furnace;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.commoble.jumbofurnace.JumboFurnace;
import net.commoble.jumbofurnace.JumboFurnaceUtils;
import net.commoble.jumbofurnace.recipes.InFlightRecipe;
import net.commoble.jumbofurnace.recipes.InFlightRecipeSyncPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.item.ResourceHandlerSlot;

public class JumboFurnaceMenu extends AbstractContainerMenu
{
	public static final String TITLE = "container.jumbofurnace.jumbo_furnace";
	
	// slot positions
	public static final int SLOT_SPACING = 18;
	public static final int INPUT_START_X = 8;
	public static final int INPUT_START_Y = 18;
	public static final int FUEL_START_X = INPUT_START_X;
	public static final int FUEL_START_Y = 90;
	public static final int OUTPUT_START_X = 116;
	public static final int OUTPUT_START_Y = 53;
	public static final int BACKPACK_START_X = INPUT_START_X;
	public static final int BACKPACK_START_Y = 158;
	public static final int HOTBAR_START_X = INPUT_START_X;
	public static final int HOTBAR_START_Y = 216;
	public static final int ORTHOFURNACE_SLOT_X = 134;
	public static final int ORTHOFURNACE_SLOT_Y = 117;
	
	// slot counts
	public static final int SLOT_ROWS = 3;
	public static final int SLOT_COLUMNS = 3;
	public static final int BACKPACK_ROWS = 3;
	public static final int PLAYER_COLUMNS = 9;
	public static final int INPUT_SLOTS = SLOT_ROWS * SLOT_COLUMNS;
	public static final int BACKPACK_SLOTS = BACKPACK_ROWS * PLAYER_COLUMNS;
	public static final int HOTBAR_SLOTS = PLAYER_COLUMNS;
	
	// slot indices
	public static final int FIRST_INPUT_SLOT = 0;
	public static final int FIRST_FUEL_SLOT = FIRST_INPUT_SLOT + INPUT_SLOTS;
	public static final int FIRST_OUTPUT_SLOT = FIRST_FUEL_SLOT + INPUT_SLOTS;
	public static final int ORTHOFURNACE_SLOT = FIRST_OUTPUT_SLOT + INPUT_SLOTS;
	public static final int FIRST_HOTBAR_SLOT = ORTHOFURNACE_SLOT + 1;
	public static final int FIRST_BACKPACK_SLOT = FIRST_HOTBAR_SLOT + HOTBAR_SLOTS;
	public static final int FIRST_PLAYER_SLOT = FIRST_HOTBAR_SLOT;

	public static final int END_INPUT_SLOTS = FIRST_INPUT_SLOT + INPUT_SLOTS;
	public static final int END_FUEL_SLOTS = FIRST_FUEL_SLOT + INPUT_SLOTS;
	public static final int END_PLAYER_SLOTS = FIRST_BACKPACK_SLOT + BACKPACK_SLOTS;
	
	/** Used by the Server to determine whether the player is close enough to use the Container **/
	private final ContainerLevelAccess usabilityTest;
	private final ContainerData furnaceData;
	private final Optional<JumboFurnaceCoreBlockEntity> serverFurnace;
	private final Player player;
	
	public List<InFlightRecipe> recipes = new ArrayList<>(); // used clientside for rendering

	/** Container factory for opening the container clientside **/
	public static JumboFurnaceMenu getClientMenu(int id, Inventory playerInventory)
	{
		// init client inventory with dummy slots
		return new JumboFurnaceMenu(id, playerInventory, BlockPos.ZERO, new ItemStacksResourceHandler(9), new ItemStacksResourceHandler(9), new UninsertableItemStackHandler(9), new ItemStacksResourceHandler(1), new SimpleContainerData(4), Optional.empty());
	}
	
	/**
	 * Get the server container provider for NetworkHooks.openGui
	 * @param te The TileEntity of the furnace core
	 * @param activationPos The position of the block that the player actually activated to open the container (may be different than te.getPos)
	 * @return
	 */
	public static MenuProvider getServerMenuProvider(JumboFurnaceCoreBlockEntity te, BlockPos activationPos)
	{
		return new SimpleMenuProvider((id, playerInventory, serverPlayer) -> new JumboFurnaceMenu(id, playerInventory, activationPos, te.input, te.fuel, te.output, te.multiprocessUpgradeHandler, new JumboFurnaceSyncData(te), Optional.of(te)),
			Component.translatable(TITLE));
	}
	
	protected JumboFurnaceMenu(int id, Inventory playerInventory, BlockPos pos, ItemStacksResourceHandler inputs, ItemStacksResourceHandler fuel, ItemStacksResourceHandler outputs, ItemStacksResourceHandler multiprocessUpgrades, ContainerData furnaceData, Optional<JumboFurnaceCoreBlockEntity> serverFurnace)
	{
		super(JumboFurnace.JUMBO_FURNACE_MENU_TYPE.get(), id);
		
		this.player = playerInventory.player;
		this.usabilityTest = ContainerLevelAccess.create(player.level(), pos);
		this.furnaceData = furnaceData;
		this.serverFurnace = serverFurnace;
		
		// add input slots
		for (int row=0; row < SLOT_ROWS; row++)
		{
			int y = INPUT_START_Y + SLOT_SPACING*row;
			for (int column=0; column < SLOT_COLUMNS; column++)
			{
				int x = INPUT_START_X + SLOT_SPACING*column;
				int index = row * SLOT_COLUMNS + column;
				this.addSlot(new ResourceHandlerSlot(inputs, inputs::set, index, x, y, Slot.Section.INPUT));
			}
		}
		
		// add fuel slots
		for (int row=0; row < SLOT_ROWS; row++)
		{
			int y = FUEL_START_Y + SLOT_SPACING*row;
			for (int column=0; column < SLOT_COLUMNS; column++)
			{
				int x = FUEL_START_X + SLOT_SPACING*column;
				int index = row * SLOT_COLUMNS + column;
				this.addSlot(new JumboFurnaceFuelSlot(fuel, index, x, y));
			}
		}
		
		// add output slots
		for (int row=0; row < SLOT_ROWS; row++)
		{
			int y = OUTPUT_START_Y + SLOT_SPACING*row;
			for (int column=0; column < SLOT_COLUMNS; column++)
			{
				int x = OUTPUT_START_X + SLOT_SPACING*column;
				int index = row * SLOT_COLUMNS + column;
				this.addSlot(new JumboFurnaceOutputSlot(player, outputs, index, x, y));
			}
		}
		
		// add multiprocess upgrade slot
		this.addSlot(new MultiprocessUpgradeHandler.MultiprocessUpgradeSlotHandler(multiprocessUpgrades, 0, ORTHOFURNACE_SLOT_X, ORTHOFURNACE_SLOT_Y));
		
		// add hotbar slots
		for (int hotbarSlot = 0; hotbarSlot < PLAYER_COLUMNS; hotbarSlot++)
		{
			int x = HOTBAR_START_X + SLOT_SPACING * hotbarSlot;
			this.addSlot(new Slot(playerInventory, hotbarSlot, x, HOTBAR_START_Y, Slot.Section.HOTBAR));
		}
		
		// add backpack slots
		for (int row=0; row < BACKPACK_ROWS; row++)
		{
			int y = BACKPACK_START_Y + SLOT_SPACING * row;
			for (int column=0; column < PLAYER_COLUMNS; column++)
			{
				int x = BACKPACK_START_X + SLOT_SPACING*column;
				int index = row * PLAYER_COLUMNS + column + HOTBAR_SLOTS;
				this.addSlot(new Slot(playerInventory, index, x, y, Slot.Section.INVENTORY));
			}
		}

		this.addDataSlots(furnaceData);
	}

	@Override
	public void removed(Player player)
	{
		if (player instanceof ServerPlayer serverPlayer)
		{
			ItemStack finalUpgradeStack = this.getSlot(ORTHOFURNACE_SLOT).getItem();
			JumboFurnace.UPGRADE_JUMBO_FURNACE_TRIGGER.get().test(serverPlayer, finalUpgradeStack);
		}
		
		
		super.removed(player);
	}

	@Override
	public boolean stillValid(Player player)
	{
		return stillValid(this.usabilityTest, player, JumboFurnace.JUMBO_FURNACE_BLOCK.get());
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index)
	{
		ItemStack slotStackCopy = ItemStack.EMPTY;
		Slot slot = this.slots.get(index);
		
		if (slot.hasItem())
		{
			ItemStack stackInSlot = slot.getItem();
			slotStackCopy = stackInSlot.copy();
			
			// if this is an input/fuel/output/upgrade slot, try to put the item in the player slots
			if (index < FIRST_PLAYER_SLOT)
			{
				if (!this.moveItemStackTo(stackInSlot, FIRST_PLAYER_SLOT, END_PLAYER_SLOTS, true))
				{
					return ItemStack.EMPTY;
				}
				if (index >= FIRST_OUTPUT_SLOT && index < ORTHOFURNACE_SLOT)
				{
					slot.onQuickCraft(stackInSlot, slotStackCopy);
				}
			}
			// otherwise, this is a player slot
			else
			{
				// note: mergeItemStack returns true if any slot contents were changed
				// if this is an upgrade item, try to put it in the upgrade slot first
				if (stackInSlot.is(JumboFurnace.MULTIPROCESSING_UPGRADE_TAG))
				{
					// if we altered any input slots
					if (this.moveItemStackTo(stackInSlot, ORTHOFURNACE_SLOT, ORTHOFURNACE_SLOT+1, false))
					{
						this.serverFurnace.ifPresent(JumboFurnaceCoreBlockEntity::markInputInventoryChanged);
					}
					else
					{
						return ItemStack.EMPTY;
					}
				}
				// handle moving items into input/fuel slots
				// we should have parity with vanilla here
				// firstly, if the target item is an ingredient in any relevant recipe, try to move to input slots
				if (JumboFurnaceUtils.canBeJumboFurnaceInput(stackInSlot.getItem(), player.level()))
				{
					if (this.moveItemStackTo(stackInSlot, FIRST_INPUT_SLOT, END_INPUT_SLOTS, false))
					{
						this.serverFurnace.ifPresent(JumboFurnaceCoreBlockEntity::markInputInventoryChanged);
					}
					else
					{
						return ItemStack.EMPTY;
					}
				}
				// if we can burn the item, try to put it in the fuel slots
				else if (stackInSlot.has(DataComponents.COOKING_FUEL))
				{
					// if we changed any fuel item slots
					if (this.moveItemStackTo(stackInSlot, FIRST_FUEL_SLOT, END_FUEL_SLOTS, false))
					{
						this.serverFurnace.ifPresent(JumboFurnaceCoreBlockEntity::markFuelInventoryChanged);
					}
					else {
						return ItemStack.EMPTY;
					}
				}
				// if it's neither an input nor a fuel, just try to swap between hotbar/backpack
				else if (isHotbar(index))
				{
					if (!this.moveItemStackTo(stackInSlot, FIRST_BACKPACK_SLOT, END_PLAYER_SLOTS, false))
					{
						return ItemStack.EMPTY;
					}
				}
				else if (isBackpack(index))
				{
					if (!this.moveItemStackTo(stackInSlot, FIRST_HOTBAR_SLOT, FIRST_BACKPACK_SLOT, false))
					{
						return ItemStack.EMPTY;
					}
				}
			}
			
			if (stackInSlot.isEmpty())
			{
				slot.set(ItemStack.EMPTY);
			}
			else
			{
				slot.setChanged();
			}
			
			if (stackInSlot.getCount() == slotStackCopy.getCount())
			{
				return ItemStack.EMPTY;
			}
			
			slot.onTake(player, stackInSlot);
			
		}
		
		return slotStackCopy;
	}

	public int getBurnTimeRemaining()
	{
		return this.furnaceData.get(0);
	}
	
	public int getItemBurnedValue()
	{
		return this.furnaceData.get(1);
	}
	
	public int getCurrentRecipeCount()
	{
		
		return this.furnaceData.get(2);
	}

	public int getBurnLeftScaled()
	{
		int totalBurnTime = this.getItemBurnedValue();
		if (totalBurnTime == 0)
		{
			totalBurnTime = 200;
		}

		return this.getBurnTimeRemaining() * 13 / totalBurnTime;
	}

	public boolean isBurning()
	{
		return this.getBurnTimeRemaining() > 0;
	}

	@Override
	public void broadcastChanges()
	{
		super.broadcastChanges();
		// sync recipe wrappers to client menu
		if (this.player instanceof ServerPlayer serverPlayer)
		{
			this.serverFurnace.ifPresent(be -> {
				PacketDistributor.sendToPlayer(serverPlayer, new InFlightRecipeSyncPacket(be.inFlightRecipes));
			});
		}
	}

	public void updateRecipes(List<InFlightRecipe> recipes)
	{
		this.recipes = recipes;
	}
	public static boolean isHotbar(int index)
	{
		return index >= FIRST_HOTBAR_SLOT && index < FIRST_BACKPACK_SLOT;
	}
	
	public static boolean isBackpack(int index)
	{
		return index >= FIRST_BACKPACK_SLOT && index < END_PLAYER_SLOTS;
	}
}
