
package slimeknights.mantle.inventory;

import lombok.Getter;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import slimeknights.mantle.inventory.menu.SyncedContainerMenu;

import javax.annotation.Nullable;
import java.util.Collection;

/** @deprecated use {@link slimeknights.mantle.inventory.menu.MultiModuleContainerMenu} */
@Deprecated(forRemoval = true)
public class MultiModuleContainerMenu<BE extends BlockEntity> extends slimeknights.mantle.inventory.menu.MultiModuleContainerMenu<BE> implements SyncedContainerMenu {
  /** @deprecated use {@link #addInventorySlots(Inventory)} */
  @Nullable @Deprecated(forRemoval = true)
  protected Inventory inv;
  /** @deprecated use {@link #blockEntity} or {@link #getBlockEntity()} */
  @Nullable @Getter @Deprecated(forRemoval = true)
  protected BE tile;

  public MultiModuleContainerMenu(MenuType<?> containerType, int id, @Nullable Inventory inv, @Nullable BE blockEntity) {
    super(containerType, id, blockEntity);
    this.inv = inv;
    this.tile = blockEntity;
  }

  @Override
  public boolean sameMenu(SyncedContainerMenu otherContainer) {
    return otherContainer instanceof BaseContainerMenu<?> baseMenu && this.sameGui(baseMenu);
  }

  /** @deprecated use {@link #sameMenu(SyncedContainerMenu)} */
  @Deprecated(forRemoval = true)
  public boolean sameGui(BaseContainerMenu<?> otherContainer) {
    return this.tile != null && this.tile == otherContainer.tile;
  }

  /** @deprecated use {@link #addInventorySlots(Inventory)} */
  @Deprecated(forRemoval = true)
  protected void addInventorySlots() {
    if (inv != null) {
      addInventorySlots(inv);
    }
  }

  /** @deprecated use {@link #moveToBlockEntity(ItemStack)} */
  @Deprecated(forRemoval = true)
  protected boolean moveToTileInventory(ItemStack itemstack) {
    return moveToBlockEntity(itemstack);
  }


  /* Submodule aliases */

  /** @deprecated use {@link #addSubmodule(AbstractContainerMenu, boolean)} */
  @Deprecated(forRemoval = true)
  public void addSubContainer(AbstractContainerMenu subcontainer, boolean preferForShiftClick) {
    addSubmodule(subcontainer, preferForShiftClick);
  }

  /** @deprecated use {@link #getFirstModule(Class)} */
  @Deprecated(forRemoval = true)
  @Nullable
  public <MENU extends AbstractContainerMenu> MENU getSubContainer(Class<MENU> clazz) {
    return getFirstModule(clazz);
  }

  /** @deprecated use {@link #getModule(Class, int)} */
  @Deprecated(forRemoval = true)
  @Nullable
  public <MENU extends AbstractContainerMenu> MENU getSubContainer(Class<MENU> clazz, int index) {
    return getModule(clazz, index);
  }

  /** @deprecated use {@link #getModuleBySlot(int)} */
  @Deprecated(forRemoval = true)
  public AbstractContainerMenu getSlotContainer(int slotNumber) {
    return getModuleBySlot(slotNumber);
  }

  /** @deprecated use {@link #moveToAnyEmptyModule(ItemStack, Collection)} */
  @Deprecated(forRemoval = true)
  protected boolean moveToAnyContainer(ItemStack itemstack, Collection<AbstractContainerMenu> containers) {
    return moveToAnyModule(itemstack, containers);
  }

  /** @deprecated use {@link #moveToEmptyModule(ItemStack, AbstractContainerMenu)} */
  @Deprecated(forRemoval = true)
  protected boolean moveToContainer(ItemStack itemstack, AbstractContainerMenu container) {
    return moveToEmptyModule(itemstack, container);
  }

  /** @deprecated use {@link #refillAnyModule(ItemStack, Collection)} */
  @Deprecated(forRemoval = true)
  protected boolean refillAnyContainer(ItemStack itemstack, Collection<AbstractContainerMenu> containers) {
    return refillAnyModule(itemstack, containers);
  }

  /** @deprecated use {@link #refillModule(ItemStack, AbstractContainerMenu)} */
  @Deprecated(forRemoval = true)
  protected boolean refillContainer(ItemStack itemstack, AbstractContainerMenu container) {
    return refillModule(itemstack, container);
  }

  /** @deprecated use {@link #getBlockEntity(FriendlyByteBuf, Class)} */
  @Deprecated(forRemoval = true)
  @Nullable
  public static <TILE extends BlockEntity> TILE getTileEntityFromBuf(@Nullable FriendlyByteBuf buf, Class<TILE> type) {
    return getBlockEntity(buf, type);
  }
}
