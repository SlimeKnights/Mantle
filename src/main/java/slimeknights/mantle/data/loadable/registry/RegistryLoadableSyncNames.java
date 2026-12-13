package slimeknights.mantle.data.loadable.registry;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;

/**
 * Same as {@link RegistryLoadable} but syncs on the packet buffer using resource locations instead of integer IDs.
 * @see RegistryHolderLoadable
 * @see LazyRegistryLoadable
 */
@SuppressWarnings("unused")  // API
public record RegistryLoadableSyncNames<T>(Registry<T> registry, ResourceLocation registryId) implements BaseRegistryLoadable.SyncNames<T> {
  public RegistryLoadableSyncNames(Registry<T> registry) {
    this(registry, registry.key().location());
  }
}
