package slimeknights.mantle.inventory.menu;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.ApiStatus;

/** Used by {@link slimeknights.mantle.block.InventoryBlock} to handle syncing the menu on open. */
public interface SyncedContainerMenu {
  /** Syncs this container with the other open container */
  default void syncOnOpen(ServerPlayer playerOpened) {
    // find another player that already has the gui for this tile open
    ServerLevel server = playerOpened.serverLevel();

    for (Player player : server.players()) {
      if (player == playerOpened) {
        continue;
      }

      if (player.containerMenu instanceof SyncedContainerMenu baseMenu) {
        if (this.sameMenu(baseMenu)) {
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
  @ApiStatus.OverrideOnly
  default void syncWithOtherContainer(SyncedContainerMenu otherContainer, ServerPlayer player) {}

  /**
   * Called when the container is opened and no other player has it open.
   * Set the default state here.
   */
  @ApiStatus.OverrideOnly
  default void syncNewContainer(ServerPlayer player) {}

  /** Checks if this menu references the same data as the other menu by comparing menu data. */
  boolean sameMenu(SyncedContainerMenu otherContainer);
}
