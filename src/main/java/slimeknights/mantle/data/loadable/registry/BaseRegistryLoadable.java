package slimeknights.mantle.data.loadable.registry;

import com.google.gson.JsonSyntaxException;
import io.netty.handler.codec.DecoderException;
import io.netty.handler.codec.EncoderException;
import net.minecraft.core.Registry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import slimeknights.mantle.data.loadable.array.ArrayLoadable;
import slimeknights.mantle.data.loadable.mapping.SetLoadable;
import slimeknights.mantle.data.loadable.primitive.ResourceLocationLoadable;
import slimeknights.mantle.util.typed.TypedMap;

import javax.annotation.Nullable;
import java.util.Set;

/** Common logic for {@link RegistryLoadable} and {@link LazyRegistryLoadable} */
public interface BaseRegistryLoadable<T> extends ResourceLocationLoadable<T> {
  /** Gets the registry associated with this loadable. Null if the registry cannot be located */
  @Nullable
  Registry<T> registry();

  /** Gets the ID of this registry for error messages */
  ResourceLocation registryId();

  @Override
  default T fromKey(ResourceLocation name, String key, TypedMap context) {
    Registry<T> registry = registry();
    if (registry != null && registry.containsKey(name)) {
      T value = registry.get(name);
      if (value != null) {
        return value;
      }
    }
    throw new JsonSyntaxException("Unable to parse " + key + " as registry " + registryId() + " does not contain ID " + name);
  }

  @Override
  default ResourceLocation getKey(T object, TypedMap context) {
    Registry<T> registry = registry();
    if (registry != null) {
      ResourceLocation location = registry.getKey(object);
      if (location != null) {
        return location;
      }
    }
    throw new RuntimeException("Registry " + registryId() + " does not contain object " + object);
  }

  @Override
  default T decode(RegistryFriendlyByteBuf buffer, TypedMap context) {
    int id = buffer.readVarInt();
    Registry<T> registry = registry();
    if (registry != null) {
      T value = registry.byId(id);
      if (value != null) {
        return value;
      }
    }
    throw new DecoderException("Registry " + registryId() + " does not contain ID " + id);
  }

  @Override
  default void encode(RegistryFriendlyByteBuf buffer, T object, TypedMap context) {
    Registry<T> registry = registry();
    if (registry == null) {
      throw new EncoderException("Registry " + registryId() + " cannot be located");
    }
    int id = registry.getId(object);
    if (id == -1) {
      throw new EncoderException("Can't find ID for " + object + " in registry " + registryId());
    }
    buffer.writeVarInt(id);
  }

  @Override
  default ArrayLoadable<Set<T>> set(int minSize) {
    return new SetLoadable.Ordered<>(this, minSize);
  }

  /** Syncs registry contents by name instead of integer ID. Used for some registries that do not sync their contents to client */
  interface SyncNames<T> extends BaseRegistryLoadable<T> {
    @Override
    default void encode(RegistryFriendlyByteBuf buffer, T object, TypedMap context) {
      Registry<T> registry = registry();
      if (registry == null) {
        throw new EncoderException("Registry " + registryId() + " cannot be located");
      }
      ResourceLocation name = registry.getKey(object);
      if (name == null) {
        throw new DecoderException("Registry " + registryId() + " does not contain object " + object);
      }
      buffer.writeResourceLocation(name);
    }

    @Override
    default T decode(RegistryFriendlyByteBuf buffer, TypedMap context) {
      ResourceLocation name = buffer.readResourceLocation();
      Registry<T> registry = registry();
      if (registry != null) {
        T value = registry.get(name);
        if (value != null) {
          return value;
        }
      }
      throw new DecoderException("Registry " + registryId() + " does not contain name " + name);
    }
  }
}

