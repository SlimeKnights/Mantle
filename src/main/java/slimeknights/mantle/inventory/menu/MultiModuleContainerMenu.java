package slimeknights.mantle.inventory.menu;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import slimeknights.mantle.inventory.WrapperSlot;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Menu that contains multiple nested menus.
 * TODO: transition away from nested menus in favor of widgets.
 * @param <BE>  Block entity type for this menu.
 */
public class MultiModuleContainerMenu<BE extends BlockEntity> extends BlockEntityContainerMenu<BE> {
  protected record SlotRange(int min, int max) {}
  /** List of nested menus */
  protected List<AbstractContainerMenu> submodules = Lists.newArrayList();
  /** Lookup to find a menu from a slot index. */
  protected Map<Integer, AbstractContainerMenu> slotToModule = Maps.newHashMap();
  /** Map of module to the slot range for that module */
  protected Map<AbstractContainerMenu, SlotRange> moduleSlotRanges = Maps.newHashMap();
  /** Start index of the submodule slots */
  protected int submoduleSlotStart = -1;
  /** Modules preferred over this for shift click */
  protected Set<AbstractContainerMenu> shiftClickModules = Sets.newHashSet();

  public MultiModuleContainerMenu(MenuType<?> containerType, int id, @Nullable BE blockEntity) {
    super(containerType, id, blockEntity);
  }

  /**
   * Adds a submodule to the module list.
   * @param module              The menu module to add
   * @param preferForShiftClick If true shift clicking on slots of the main-container will try to move to this module before the player inventory
   */
  public void addSubmodule(AbstractContainerMenu module, boolean preferForShiftClick) {
    if (this.submodules.isEmpty()) {
      this.submoduleSlotStart = this.slots.size();
    }
    this.submodules.add(module);

    if (preferForShiftClick) {
      this.shiftClickModules.add(module);
    }

    int begin = this.slots.size();
    for (Slot slot : module.slots) {
      WrapperSlot wrapper = new WrapperSlot(slot);
      this.addSlot(wrapper);
      this.slotToModule.put(wrapper.index, module);
    }
    int end = this.slots.size();
    this.moduleSlotRanges.put(module, new SlotRange(begin, end));
  }

  /** Gets the first submodule of the given class type. */
  @Nullable
  public <MENU extends AbstractContainerMenu> MENU getFirstModule(Class<MENU> clazz) {
    return this.getModule(clazz, 0);
  }

  /** Gets the submodule at the given index subject to the class type. */
  @Nullable
  public <MENU extends AbstractContainerMenu> MENU getModule(Class<MENU> clazz, int index) {
    for (AbstractContainerMenu sub : this.submodules) {
      if (clazz.isInstance(sub)) {
        index--;
      }
      if (index < 0) {
        return clazz.cast(sub);
      }
    }

    return null;
  }

  /** Gets the submodule with the given slot index. */
  public AbstractContainerMenu getModuleBySlot(int slotNumber) {
    if (this.slotToModule.containsKey(slotNumber)) {
      return this.slotToModule.get(slotNumber);
    }

    return this;
  }

  @Override
  public boolean stillValid(Player player) {
    // check if submodules are valid
    for (AbstractContainerMenu sub : this.submodules) {
      if (!sub.stillValid(player)) {
        return false;
      }
    }

    return super.stillValid(player);
  }

  @Override
  public void removed(Player playerIn) {
    for (AbstractContainerMenu sub : this.submodules) {
      sub.removed(playerIn);
    }

    super.removed(playerIn);
  }

  @Override
  public void clicked(int slotId, int dragType, ClickType type, Player player) {
    if (slotId == -999 && type == ClickType.QUICK_CRAFT) {
      for (AbstractContainerMenu module : this.submodules) {
        module.clicked(slotId, dragType, type, player);
      }
    }
    super.clicked(slotId, dragType, type, player);
  }

  /**
   * More sophisticated version of the one in {@link InventoryContainerMenu}
   * Takes submodules into account when shiftclicking!
   */
  @Override
  public ItemStack quickMoveStack(Player playerIn, int index) {
    Slot slot = this.slots.get(index);

    if (!slot.hasItem()) {
      return ItemStack.EMPTY;
    }

    ItemStack ret = slot.getItem().copy();
    ItemStack itemstack = slot.getItem().copy();

    AbstractContainerMenu module = this.getModuleBySlot(index);
    boolean nothingDone = true;

    // Is the slot from a module?
    if (module != this) {
      // Try moving module -> tile inventory
      nothingDone &= this.moveToBlockEntity(itemstack);

      // Try moving module -> player inventory
      nothingDone &= this.moveToPlayerInventory(itemstack);
    }
    // Is the slot from the tile?
    else if (index < this.submoduleSlotStart || (index < this.playerInventoryStart && this.submoduleSlotStart < 0)) {
      // Try moving tile -> preferred modules
      nothingDone &= this.refillAnyModule(itemstack, this.submodules);

      // Try moving module -> player inventory
      nothingDone &= this.moveToPlayerInventory(itemstack);

      // Try moving module -> all submodules
      nothingDone &= this.moveToAnyEmptyModule(itemstack, this.submodules);
    }
    // Slot is from the player inventory (if present)
    else if (index >= this.playerInventoryStart && this.playerInventoryStart >= 0) {
      // Try moving player -> tile inventory
      nothingDone &= this.moveToBlockEntity(itemstack);

      // try moving player -> modules
      nothingDone &= this.moveToAnyModule(itemstack, this.submodules);
    }
    // you violated some assumption or something. Shame on you.
    else {
      return ItemStack.EMPTY;
    }

    if (nothingDone) {
      return ItemStack.EMPTY;
    }

    return this.notifySlotAfterTransfer(playerIn, itemstack, ret, slot);
  }

  /** Notifies any relevant slots that transfer happened. */
  protected ItemStack notifySlotAfterTransfer(Player player, ItemStack stack, ItemStack original, Slot slot) {
    // notify slot
    slot.onQuickCraft(stack, original);

    if (stack.getCount() == original.getCount()) {
      return ItemStack.EMPTY;
    }

    // update slot we pulled from
    slot.set(stack);
    slot.onTake(player, stack);

    if (slot.hasItem() && slot.getItem().isEmpty()) {
      slot.set(ItemStack.EMPTY);
    }

    return original;
  }

  /** Moves the stack to block entity inventory */
  protected boolean moveToBlockEntity(ItemStack stack) {
    if (stack.isEmpty()) {
      return false;
    }

    int end = this.submoduleSlotStart;
    if (end < 0) {
      end = this.playerInventoryStart;
    }
    return !this.moveItemStackTo(stack, 0, end, false);
  }

  /** Moves the stack to the player inventory */
  protected boolean moveToPlayerInventory(ItemStack stack) {
    if (stack.isEmpty()) {
      return false;
    }

    return this.playerInventoryStart > 0 && !this.moveItemStackTo(stack, this.playerInventoryStart, this.slots.size(), true);
  }

  /** Refills stacks in any submodule from the list using {@link #mergeItemStackRefill(ItemStack, int, int, boolean)}. Will not fill an empty slot. */
  protected boolean refillAnyModule(ItemStack stack, Collection<AbstractContainerMenu> modules) {
    if (stack.isEmpty()) {
      return false;
    }

    boolean nothingDone = true;
    for (AbstractContainerMenu submodule : modules) {
      nothingDone &= this.refillModule(stack, submodule);
      if (stack.isEmpty()) {
        break;
      }
    }

    return nothingDone;
  }

  /** Refills stacks in the given submodule using {@link #mergeItemStackRefill(ItemStack, int, int, boolean)}. Will not fill an empty slot. */
  protected boolean refillModule(ItemStack stack, AbstractContainerMenu module) {
    SlotRange range = this.moduleSlotRanges.get(module);
    return !this.mergeItemStackRefill(stack, range.min, range.max, false);
  }

  /** Moves the stack to any submodule using {@link #mergeItemStackEmpty(ItemStack, int, int, boolean)}. Will not insert into an already filled slot. */
  protected boolean moveToAnyEmptyModule(ItemStack stack, Collection<AbstractContainerMenu> modules) {
    if (stack.isEmpty()) {
      return false;
    }

    boolean nothingDone = true;
    for (AbstractContainerMenu submodule : modules) {
      nothingDone &= this.moveToEmptyModule(stack, submodule);
      if (stack.isEmpty()) {
        break;
      }
    }

    return nothingDone;
  }

  /** Moves the stack to the given submodule {@link #mergeItemStackEmpty(ItemStack, int, int, boolean)}. Will not insert into an already filled slot. */
  protected boolean moveToEmptyModule(ItemStack stack, AbstractContainerMenu modules) {
    SlotRange range = this.moduleSlotRanges.get(modules);
    return !this.mergeItemStackEmpty(stack, range.min, range.max, false);
  }

  /** Moves the stack to any submodule mirroring {@link #moveItemStackTo(ItemStack, int, int, boolean)}. Will attempt refill then move to empty. */
  protected boolean moveToAnyModule(ItemStack stack, Collection<AbstractContainerMenu> modules) {
    boolean nothingDone = refillAnyModule(stack, modules);
    if (!stack.isEmpty()) {
      nothingDone &= moveToAnyEmptyModule(stack, modules);
    }
    return nothingDone;
  }
}
