package slimeknights.mantle.data.loadable.registry;

import io.netty.handler.codec.DecoderException;
import net.minecraft.core.Registry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import slimeknights.mantle.util.typed.TypedMap;

/**
 * Same as {@link RegistryLoadable} but syncs on the packet buffer using resource locations instead of integer IDs.
 * @see RegistryHolderLoadable
 * @see LazyRegistryLoadable
 */
@SuppressWarnings("unused")  // API
public record RegistryLoadableSyncNames<T>(Registry<T> registry, ResourceLocation registryId) implements BaseRegistryLoadable<T> {
  public RegistryLoadableSyncNames(Registry<T> registry) {
    this(registry, registry.key().location());
  }

  @Override
  public T decode(RegistryFriendlyByteBuf buffer, TypedMap context) {
    ResourceLocation name = buffer.readResourceLocation();
    T value = registry.get(name);
    if (value != null) {
      return value;
    }
    throw new DecoderException("Registry " + registryId() + " does not contain name " + name);
  }

  @Override
  public void encode(RegistryFriendlyByteBuf buffer, T object, TypedMap context) {
    ResourceLocation name = registry.getKey(object);
    if (name == null) {
      throw new DecoderException("Registry " + registryId() + " does not contain object " + object);
    }
    buffer.writeResourceLocation(name);
  }
}
