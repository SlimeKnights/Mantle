package slimeknights.mantle.data.listener;

import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/** Utility that handles checking if a resource exists in any resource pack. */
@SuppressWarnings("unused")  // API
public abstract class ResourceValidator implements ISafeManagerReloadListener, Predicate<ResourceLocation> {
  private final String folder;
  private final int trim;
  private final String extension;
  protected Set<ResourceLocation> resources;
  private boolean loaded = false;

  /**
   * Gets a resource validator instance
   * @param folder     Folder to search
   * @param trim       Text to trim off resource locations
   * @param extension  File extension
   */
  public ResourceValidator(String folder, String trim, String extension) {
    this.folder = folder;
    this.trim = trim.length() + 1;
    this.extension = extension;
    this.resources = Set.of();
  }

  /**
   * Gets a resource validator instance
   * @param folder     Folder to search and text to trim off resource locations
   * @param extension  File extension
   */
  public ResourceValidator(String folder, String extension) {
    this(folder, folder, extension);
  }

  /**
   * Gets a resource validator instance
   * @param converter  converter to copy
   */
  public ResourceValidator(FileToIdConverter converter) {
    this(converter.prefix, converter.extension);
  }

  /** Loads all the resources */
  protected void loadResourceList(ResourceManager manager) {
    int extensionLength = extension.length();
    this.resources = manager.listResources(folder, (loc) -> {
      // must have proper extension and contain valid characters
      return loc.getPath().endsWith(extension);
    }).keySet().stream().map((location) -> {
      String path = location.getPath();
      return location.withPath(path.substring(trim, path.length() - extensionLength));
    }).collect(Collectors.toUnmodifiableSet());
  }

  /** Clears the resource cache manually, saves RAM as there could be a lot of locations */
  public void clear() {
    resources = Set.of();
    loaded = false;
  }

  @Override
  public void onResourceManagerReload(ResourceManager resourceManager) {
    resources.clear();
  }

  /** Gets the resources, loading if not already loaded */
  public Set<ResourceLocation> getResources(ResourceManager manager) {
    if (!loaded) {
      loadResourceList(manager);
    }
    return resources;
  }

  @Override
  public boolean test(ResourceLocation location) {
    return resources.contains(location);
  }
}
