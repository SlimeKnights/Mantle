package slimeknights.mantle.data.loadable.registry;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

/**
 * Registry loadable for a registry that may not exist immediately upon game launch, such as a Forge registry.
 * Should not be used for world registries; those will need to be handled using the {@link slimeknights.mantle.util.typed.TypedMap} context.
 * @see RegistryLoadable
 */
public class LazyRegistryLoadableSyncNames<T> extends LazyRegistryLoadable<T> implements BaseRegistryLoadable.SyncNames<T> {
  public LazyRegistryLoadableSyncNames(ResourceKey<? extends Registry<T>> registryKey) {
    super(registryKey);
  }
}
