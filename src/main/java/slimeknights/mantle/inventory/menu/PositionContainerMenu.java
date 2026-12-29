package slimeknights.mantle.inventory.menu;

import lombok.Getter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;

import javax.annotation.Nullable;

/** Container menu that contains a world position. */
public class PositionContainerMenu extends InventoryContainerMenu {
  @Nullable @Getter
  protected final BlockPos pos;

  protected PositionContainerMenu(MenuType<?> type, int id, @Nullable BlockPos pos) {
    super(type, id);
    this.pos = pos;
  }

  @Override
  public boolean stillValid(Player player) {
    // position may be null client side in which case we call it valid
    return this.pos == null || positionValid(player, pos);
  }
}
