package slimeknights.mantle.inventory.menu;

import lombok.Getter;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import slimeknights.mantle.Mantle;
import slimeknights.mantle.client.SafeClientAccess;
import slimeknights.mantle.util.BlockEntityHelper;

import javax.annotation.Nullable;

/** Container menu that contains a block entity. */
public class BlockEntityContainerMenu<BE extends BlockEntity> extends InventoryContainerMenu {
  @Nullable @Getter
  protected final BE blockEntity;

  protected BlockEntityContainerMenu(MenuType<?> type, int id, @Nullable BE blockEntity) {
    super(type, id);
    this.blockEntity = blockEntity;
  }

  @Override
  public boolean stillValid(Player player) {
    // tile may be null client side
    if (this.blockEntity == null) return true;
    // if removed, no longer valid
    if (blockEntity.isRemoved()) return false;
    // all that remains is validating the block position is reachable
    return positionValid(player, blockEntity.getBlockPos());
  }

  /**
   * Gets a block entity from a packet buffer for the client menu. Can be called in the this or super constructor call.
   * @param buffer  Packet buffer instance
   * @param type    Block entity class
   * @param <BE>    Block entity type
   * @return Block entity, or null if unable to find
   */
  @Nullable
  public static <BE extends BlockEntity> BE getBlockEntity(@Nullable FriendlyByteBuf buffer, Class<BE> type) {
    if (buffer == null) {
      return null;
    }
    // must have a level, this will fail on the server
    Level level = SafeClientAccess.getLevel();
    if (level == null) {
      return null;
    }
    // world must be loaded there
    BlockPos pos = buffer.readBlockPos();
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
