package io.github.alittlemorecraft.held_models;

import io.github.alittlemorecraft.held_models.HeldModelsConfig.Category;
import io.github.alittlemorecraft.held_models.compat.HeldEquipmentGrip;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/** Only contribute known models for items in the current client registry. */
public final class ProviderItems {
  private static final List<String> ROOTS = List.of("models/item", "modefite_items_override");
  private static final Map<ResourceLocation, Category> ITEMS = load();
  private static final Set<String> NAMESPACES =
      ITEMS.keySet().stream()
          .map(ResourceLocation::getNamespace)
          .collect(java.util.stream.Collectors.toUnmodifiableSet());

  private ProviderItems() {}

  private static Map<ResourceLocation, Category> load() {
    Map<ResourceLocation, Category> items = new HashMap<>();
    try (var input = ProviderItems.class.getResourceAsStream("/held_models/providers.tsv");
        var reader =
            new BufferedReader(
                new InputStreamReader(Objects.requireNonNull(input), StandardCharsets.UTF_8))) {
      for (String line; (line = reader.readLine()) != null; ) {
        String[] values = line.split("\t");
        var item = ResourceLocation.parse(values[0]);
        if (items.put(item, Category.valueOf(values[1])) != null)
          throw new IllegalStateException("Duplicate held model: " + item);
      }
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    return Map.copyOf(items);
  }

  static boolean hasNamespace(String namespace) {
    return NAMESPACES.contains(namespace);
  }

  static boolean supports(ResourceLocation item) {
    return ITEMS.containsKey(item);
  }

  static void addInstalled(
      Map<ResourceLocation, Category> target, Predicate<ResourceLocation> registered) {
    ITEMS.forEach(
        (item, category) -> {
          if (registered.test(item)) target.putIfAbsent(item, category);
        });
  }

  public static @Nullable ResourceLocation modelOwner(
      ResourceLocation resource, Predicate<ResourceLocation> registered) {
    var model = modelName(resource);
    if (model == null || model.getPath().startsWith("equipment/")) return null;
    if (registered.test(model)) return model;
    var hexItem = HeldEquipmentGrip.hexStackId(model);
    if (!model.equals(hexItem) && registered.test(hexItem)) return hexItem;

    String path = model.getPath();
    String alias = nativeStateOwner(model.getNamespace(), path);
    if (alias != null) {
      var owner = model.withPath(alias);
      if (registered.test(owner)) return owner;
    }
    int boundary = Math.max(path.lastIndexOf('_'), path.lastIndexOf('/'));
    while (boundary > 0) {
      path = path.substring(0, boundary);
      var owner = model.withPath(path);
      if (registered.test(owner)) return owner;
      boundary = Math.max(path.lastIndexOf('_'), path.lastIndexOf('/'));
    }
    return null;
  }

  // Native item predicates can point to state model names unrelated to the item ID.
  private static @Nullable String nativeStateOwner(String namespace, String path) {
    return switch (namespace) {
      case "hexcasting" ->
          switch (path) {
            case "scroll_pristine_large", "scroll_ancient_large" -> "scroll";
            case "scroll_pristine_medium", "scroll_ancient_medium" -> "scroll_medium";
            case "scroll_pristine_small", "scroll_ancient_small" -> "scroll_small";
            default -> null;
          };
      case "horseman" -> path.equals("tooting_copper_horn") ? "copper_horn" : null;
      case "irons_spellbooks" ->
          path.startsWith("compass/wayward_compass_") ? "wayward_compass" : null;
      case "xercapaint" -> path.matches("item_palette[0-9]+") ? "item_palette" : null;
      default -> null;
    };
  }

  private static @Nullable ResourceLocation modelName(ResourceLocation id) {
    String path = id.getPath();
    if (!path.endsWith(".json")) return null;
    for (String root : ROOTS) {
      if (path.startsWith(root + "/")) {
        return id.withPath(path.substring(root.length() + 1, path.length() - 5));
      }
    }
    return null;
  }
}
