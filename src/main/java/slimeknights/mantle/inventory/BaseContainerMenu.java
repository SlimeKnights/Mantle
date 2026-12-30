package slimeknights.mantle.inventory;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import slimeknights.mantle.Mantle;
import slimeknights.mantle.client.SafeClientAccess;
import slimeknights.mantle.util.BlockEntityHelper;

import javax.annotation.Nullable;

public class BaseContainerMenu<TILE extends BlockEntity> extends AbstractContainerMenu {

  public static double MAX_DISTANCE = 64;
  public static int BASE_Y_OFFSET = 84;

  @Nullable
  protected final TILE tile;

  @Nullable
  protected final Inventory inv;

  protected BaseContainerMenu(MenuType<?> type, int id, @Nullable Inventory inv, @Nullable TILE tile) {
    super(type, id);
    this.inv = inv;
    this.tile = tile;
  }

  @Nullable
  public TILE getTile() {
    return this.tile;
  }

  public void syncOnOpen(ServerPlayer playerOpened) {
    // find another player that already has the gui for this tile open
    ServerLevel server = playerOpened.serverLevel();

    for (Player player : server.players()) {
      if (player == playerOpened) {
        continue;
      }

      if (player.containerMenu instanceof BaseContainerMenu<?> baseMenu) {
        if (this.sameGui(baseMenu)) {
          this.syncWithOtherContainer(baseMenu, playerOpened);
          return;
        }
      }
    }

    // no player has a container open for the tile
    this.syncNewContainer(playerOpened);
  }

  /**
   * Called when the container is opened and another player already has a container for this tile open
   * Sync to the same state here.
   */
  protected void syncWithOtherContainer(BaseContainerMenu<?> otherContainer, ServerPlayer player) {
  }

  /**
   * Called when the container is opened and no other player has it open.
   * Set the default state here.
   */
  protected void syncNewContainer(ServerPlayer player) {
  }

  public boolean sameGui(BaseContainerMenu<?> otherContainer) {
    if (this.tile == null) {
      return false;
    }

    return this.tile == otherContainer.tile;
  }

  @Override
  public boolean stillValid(Player playerIn) {
    if (this.tile == null) {
      return true;
    }

    if (!tile.isRemoved()) {
      //prevent Containers from remaining valid after the chunk has unloaded;
      Level world = tile.getLevel();

      if (world == null) {
        return false;
      }

      return world.isLoaded(tile.getBlockPos());
    }

    return false;
  }

  /*
   * Call this to add the player's inventory to the GUI.
   */
  protected void addInventorySlots() {
    if (this.inv != null) {
      this.addInventorySlots(this.inv);
    }
  }

  protected int playerInventoryStart = -1;

  /*
   * Override this to set the X offset for the inventory slots.
   */
  protected int getInventoryXOffset() {
    return 8;
  }

  /*
  * Override this to set the Y offset for the inventory slots.
   */
  protected int getInventoryYOffset() {
    return BASE_Y_OFFSET;
  }

  protected void addInventorySlots(Inventory inv) {
    int yOffset = this.getInventoryYOffset();
    int xOffset = this.getInventoryXOffset();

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
      throw new IllegalStateException("BaseContainer: Player inventory has to be last slots. Add all slots before adding the player inventory.");
    }
    return super.addSlot(slotIn);
  }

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
    if (slot != null && slot.hasItem()) {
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

  // Fix for a vanilla bug: doesn't take Slot.getMaxStackSize into account
  @Override
  protected boolean moveItemStackTo(ItemStack stack, int startIndex, int endIndex, boolean useEndIndex) {
    // safer as it ensures the stack does not get placed in a result slot
    boolean changed = this.mergeItemStackRefill(stack, startIndex, endIndex, useEndIndex);
    if (!stack.isEmpty()) {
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
    if (stack.isStackable()) {
      int i = reverseDirection ? endIndex - 1 : startIndex;
      while (!stack.isEmpty() && (!reverseDirection && i < endIndex || reverseDirection && i >= startIndex)) {
        Slot slot = this.slots.get(i);
        ItemStack slotStack = slot.getItem();

        // change: skip slots that do not support modifying
        // TODO: could instead call mayPlace?
        if (!slotStack.isEmpty() && this.canTakeItemForPickAll(stack, slot) && ItemStack.isSameItemSameTags(stack, slotStack)) {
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
    int i = reverseDirection ? endIndex - 1 : startIndex;
    while (reverseDirection ? i >= startIndex : i < endIndex) {
      Slot slot = this.slots.get(i);
      if (slot.getItem().isEmpty() && slot.mayPlace(stack)) {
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

  /**
   * Gets a tile entity from a packet buffer for the client menu.
   * @param buf     Packet buffer instance
   * @param type    Tile entity class
   * @param <TILE>  Tile entity type
   * @return Tile entity, or null if unable to find
   */
  @Nullable
  public static <TILE extends BlockEntity> TILE getTileEntityFromBuf(@Nullable FriendlyByteBuf buf, Class<TILE> type) {
    if (buf == null) {
      return null;
    }
    // must have a level, this will fail on the server
    Level level = SafeClientAccess.getLevel();
    if (level == null) {
      return null;
    }
    // world must be loaded there
    BlockPos pos = buf.readBlockPos();
    if (!BlockEntityHelper.isBlockLoaded(level, pos)) {
      Mantle.logger.error("Menu attempted to load BlockEntity of type {} from unloaded position {}.", type, pos);
      return null;
    }
    // block entity must exist
    BlockEntity be = level.getBlockEntity(pos);
    if (be == null) {
      Mantle.logger.error("Menu failed to find BlockEntity of type {} at {}.", type, pos);
      return null;
    }
    // block entity must be the right type
    if (type.isInstance(be)) {
      return type.cast(be);
    }
    Mantle.logger.error("Menu found unexpected BlockEntity class at {}: expected {}, but found: {}", pos, type, be.getClass());
    return null;
  }
}
