package slimeknights.mantle.inventory.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Handles adding the player inventory to a menu along with some basic slot transfer. */
public abstract class InventoryContainerMenu extends AbstractContainerMenu {
  public static double MAX_DISTANCE = 4.0f;
  public static int BASE_Y_OFFSET = 84;

  /** slot index of the start of the player inventory */
  protected int playerInventoryStart = -1;
  protected InventoryContainerMenu(MenuType<?> type, int id) {
    super(type, id);
  }

  /** Gets the maximum valid distance for interacting with this block entity */
  protected double validDistance(Player player) {
    return MAX_DISTANCE;
  }

  /** Helper to call in {@link #stillValid(Player)} for a given block position. */
  protected boolean positionValid(Player player, BlockPos pos) {
    Level level = player.level();
    // ensure chunk is still loaded and player is within range to interact
    return level.isLoaded(pos) && player.canInteractWithBlock(pos, validDistance(player));
  }

  /* Player inventory */

  /** @deprecated use {@link #addInventorySlots(Inventory, int, int)}. */
  @Deprecated(forRemoval = true)
  protected int getInventoryXOffset() {
    return 8;
  }

  /** @deprecated use {@link #addInventorySlots(Inventory, int, int)} or {@link #addInventorySlots(Inventory, int)}. */
  @Deprecated(forRemoval = true)
  protected int getInventoryYOffset() {
    return BASE_Y_OFFSET;
  }

  /** Adds the player inventory into the GUI at the default X and Y locations. */
  protected void addInventorySlots(Inventory inventory) {
    addInventorySlots(inventory, getInventoryYOffset());
  }

  /** Adds the player inventory into the GUI at the given Y location and default X of 8. */
  protected void addInventorySlots(Inventory inv, int yOffset) {
    addInventorySlots(inv, getInventoryXOffset(), yOffset);
  }

  /** Adds the player inventory into the GUI at the given X and Y locations. */
  protected void addInventorySlots(Inventory inv, int xOffset, int yOffset) {
    int start = this.slots.size();

    for (int slotY = 0; slotY < 3; slotY++) {
      for (int slotX = 0; slotX < 9; slotX++) {
        addSlot(new Slot(inv, slotX + slotY * 9 + 9, xOffset + slotX * 18, yOffset + slotY * 18));
      }
    }

    yOffset += 58;
    for (int slotY = 0; slotY < 9; slotY++) {
      addSlot(new Slot(inv, slotY, xOffset + slotY * 18, yOffset));
    }

    this.playerInventoryStart = start;
  }

  @Override
  protected Slot addSlot(Slot slotIn) {
    if (this.playerInventoryStart >= 0) {
      throw new IllegalStateException("Inventory Container Menu: Player inventory has to be last slots. Add all slots before adding the player inventory.");
    }
    return super.addSlot(slotIn);
  }


  /* Quick move stacks */

  @Override
  public ItemStack quickMoveStack(Player playerIn, int index) {
    // we can only support inventory <-> playerInventory
    if (this.playerInventoryStart < 0) {
      // so we don't do anything if no player inventory is present because we don't know what to do
      return ItemStack.EMPTY;
    }

    ItemStack itemstack = ItemStack.EMPTY;
    Slot slot = this.slots.get(index);

    // slot that was clicked on not empty?
    if (slot.hasItem()) {
      ItemStack itemstack1 = slot.getItem();
      itemstack = itemstack1.copy();
      int end = this.slots.size();

      // Is it a slot in the main inventory? (aka not player inventory)
      if (index < this.playerInventoryStart) {
        // try to put it into the player inventory (if we have a player inventory)
        if (!this.moveItemStackTo(itemstack1, this.playerInventoryStart, end, true)) {
          return ItemStack.EMPTY;
        }
      }
      // Slot is in the player inventory (if it exists), transfer to main inventory
      else if (!this.moveItemStackTo(itemstack1, 0, this.playerInventoryStart, false)) {
        return ItemStack.EMPTY;
      }

      if (itemstack1.isEmpty()) {
        slot.set(ItemStack.EMPTY);
      } else {
        slot.setChanged();
      }
    }

    return itemstack;
  }

  @Override
  protected boolean moveItemStackTo(ItemStack stack, int startIndex, int endIndex, boolean useEndIndex) {
    // safer as it ensures the stack does not get placed in a result slot
    boolean changed = this.mergeItemStackRefill(stack, startIndex, endIndex, useEndIndex);
    if (!stack.isEmpty() && stack.getCount() > 0) {
      // ensures that if we have slots with a max size less than the item max size, it's properly spread across empty slots
      changed |= this.mergeItemStackMove(stack, startIndex, endIndex, useEndIndex);
    }
    return changed;
  }

  /**
   * Like {@link #moveItemStackTo(ItemStack, int, int, boolean)} but only fills slots that already have the item.
   * Used to transfer matching items into side modules and is safer as it will not transfer into result slots.
   */
  protected boolean mergeItemStackRefill(ItemStack stack, int startIndex, int endIndex, boolean reverseDirection) {
    if (stack.isEmpty()) {
      return false;
    }

    boolean changed = false;
    int i = startIndex;
    if (reverseDirection) {
      i = endIndex - 1;
    }

    if (stack.isStackable()) {
      while (!stack.isEmpty() && (reverseDirection ? i >= startIndex : i < endIndex)) {
        Slot slot = this.slots.get(i);
        ItemStack slotStack = slot.getItem();

        // TODO: we had one notable change: this method was protected against transferring into result slots making it easier to do transfer ranges
        // TODO: could instead call mayPlace?
        // worth keeping the override for that? necessary for our simple quick move
        if (!slotStack.isEmpty() && this.canTakeItemForPickAll(stack, slot) && ItemStack.isSameItemSameComponents(stack, slotStack)) {
          int newCount = slotStack.getCount() + stack.getCount();
          int limit = slot.getMaxStackSize(stack);
          if (newCount <= limit) {
            stack.setCount(0);
            slotStack.setCount(newCount);
            slot.setChanged();
            changed = true;
          } else if (slotStack.getCount() < limit) {
            stack.shrink(limit - slotStack.getCount());
            slotStack.setCount(limit);
            slot.setChanged();
            changed = true;
          }
        }
        if (reverseDirection) {
          --i;
        } else {
          ++i;
        }
      }
    }

    return changed;
  }

  /** Like {@link #moveItemStackTo(ItemStack, int, int, boolean)} but only fills empty slots. */
  protected boolean mergeItemStackMove(ItemStack stack, int startIndex, int endIndex, boolean reverseDirection) {
    if (stack.isEmpty()) {
      return false;
    }
    boolean changed = false;
    int i;
    if (reverseDirection) {
      i = endIndex - 1;
    } else {
      i = startIndex;
    }
    while (reverseDirection ? i >= startIndex : i < endIndex) {
      Slot slot = this.slots.get(i);
      ItemStack slotStack = slot.getItem();

      if (slotStack.isEmpty() && slot.mayPlace(stack)) {
        int limit = slot.getMaxStackSize(stack);
        slot.setByPlayer(stack.split(Math.min(stack.getCount(), limit)));
        slot.setChanged();
        changed = true;
        // optimization: only break if empty, otherwise continue filling slots
        // vanilla accomplishes the same thing by looping quick move until it can't quick move anymore
        if (stack.isEmpty()) {
          break;
        }
      }
      if (reverseDirection) {
        --i;
      } else {
        ++i;
      }
    }

    return changed;
  }
}
