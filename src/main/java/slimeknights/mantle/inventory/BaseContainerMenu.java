package slimeknights.mantle.inventory;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntity;
import slimeknights.mantle.inventory.menu.BlockEntityContainerMenu;
import slimeknights.mantle.inventory.menu.SyncedContainerMenu;

import javax.annotation.Nullable;

/** @deprecated use {@link BlockEntityContainerMenu} or {@link SyncedContainerMenu} */
@Deprecated(forRemoval = true)
public class BaseContainerMenu<TILE extends BlockEntity> extends BlockEntityContainerMenu<TILE> implements SyncedContainerMenu {
  /** @deprecated use {@link #blockEntity} */
  @Deprecated(forRemoval = true)
  @Nullable
  protected final TILE tile;
  @Nullable
  protected final Inventory inv;

  protected BaseContainerMenu(MenuType<?> type, int id, @Nullable Inventory inv, @Nullable TILE tile) {
    super(type, id, tile);
    this.inv = inv;
    this.tile = tile;
  }

  /** @deprecated use {@link #getBlockEntity()} */
  @Deprecated(forRemoval = true)
  @Nullable
  public TILE getTile() {
    return this.tile;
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

  /*
   * Call this to add the player's inventory to the GUI.
   */
  protected void addInventorySlots() {
    if (this.inv != null) {
      this.addInventorySlots(this.inv);
    }
  }

  /** @deprecated use {@link #getBlockEntity(FriendlyByteBuf, Class)} */
  @Deprecated(forRemoval = true)
  @Nullable
  public static <TILE extends BlockEntity> TILE getTileEntityFromBuf(@Nullable FriendlyByteBuf buf, Class<TILE> type) {
    return getBlockEntity(buf, type);
  }
}
