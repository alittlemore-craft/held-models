package io.github.alittlemorecraft.held_models;

import com.google.gson.JsonParser;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;
import net.minecraft.server.packs.resources.IoSupplier;

/** Applies one stable model selection for each full client resource reload. */
public final class ItemModelResources {
  private static final String BUILT_IN = "mod/" + HeldModelsMod.MODEL_PACK;
  private static UnaryOperator<List<PackResources>> clientFilter = UnaryOperator.identity();
  private static volatile Selection selection = new Selection(false, Set.of());

  private ItemModelResources() {}

  public static void useClientFilter(UnaryOperator<List<PackResources>> filter) {
    clientFilter = Objects.requireNonNull(filter);
  }

  public static boolean enabled() {
    return selection.master();
  }

  public static boolean requested() {
    return HeldModelsMod.masterEnabled();
  }

  public static boolean active(ResourceLocation item) {
    return selection.items().contains(item);
  }

  public static List<PackResources> prepare(PackType type, List<PackResources> packs) {
    if (type != PackType.CLIENT_RESOURCES) return packs;
    if (packs.stream().noneMatch(pack -> BUILT_IN.equals(pack.packId()))) return packs;
    HeldModelsMod.refreshCatalogue(packs);
    boolean master = requested();
    var items =
        master
            ? HeldModelsConfig.supportedItems().keySet().stream()
                .filter(HeldModelsConfig::isItemEnabled)
                .collect(Collectors.toUnmodifiableSet())
            : Set.<ResourceLocation>of();
    selection = new Selection(master, items);
    var filtered = packs.stream().map(pack -> select(pack, items)).toList();
    return clientFilter.apply(filtered);
  }

  static PackResources select(PackResources pack, Set<ResourceLocation> items) {
    if (!BUILT_IN.equals(pack.packId())) return pack;
    var namespaces = items.stream().map(ResourceLocation::getNamespace).collect(Collectors.toSet());
    return new FilteredPack(
        pack,
        resource -> {
          // Shared textures can be used by another provider even when this mod is absent.
          if (ProviderItems.hasNamespace(resource.getNamespace())
              && !namespaces.contains(resource.getNamespace())
              && !resource.getPath().startsWith("textures/")) return true;
          var item = HeldModelsMod.builtInOwner(resource);
          return item != null && !items.contains(item);
        },
        items);
  }

  /** Filters client resources while retaining their pack identity and close ownership. */
  public static PackResources hideResources(
      PackResources pack, Predicate<ResourceLocation> filter) {
    return new FilteredPack(pack, Objects.requireNonNull(filter), null);
  }

  /** Apply the same reload selection to a pack supplying models and their Punchy grips. */
  public static PackResources selectModels(PackResources pack, Predicate<ResourceLocation> hidden) {
    return new FilteredPack(pack, Objects.requireNonNull(hidden), selection.items());
  }

  private record Selection(boolean master, Set<ResourceLocation> items) {}

  private record FilteredPack(
      PackResources original, Predicate<ResourceLocation> filter, Set<ResourceLocation> grips)
      implements PackResources {
    private boolean hidden(PackType type, ResourceLocation location) {
      return type == PackType.CLIENT_RESOURCES && filter.test(location);
    }

    private IoSupplier<InputStream> selected(
        PackType type, ResourceLocation location, IoSupplier<InputStream> source) {
      if (grips != null
          && source != null
          && type == PackType.CLIENT_RESOURCES
          && BUILT_IN.equals(original.packId())
          && location.equals(ResourceLocation.withDefaultNamespace("atlases/blocks.json"))) {
        return () -> {
          try (var reader = new InputStreamReader(source.get(), StandardCharsets.UTF_8)) {
            var atlas = JsonParser.parseReader(reader).getAsJsonObject();
            var active =
                grips.stream().map(ResourceLocation::getNamespace).collect(Collectors.toSet());
            atlas
                .getAsJsonArray("sources")
                .asList()
                .removeIf(
                    entry -> {
                      var texture = entry.getAsJsonObject().get("resource");
                      if (texture == null) return false;
                      var namespace = ResourceLocation.parse(texture.getAsString()).getNamespace();
                      return ProviderItems.hasNamespace(namespace) && !active.contains(namespace);
                    });
            return new ByteArrayInputStream(atlas.toString().getBytes(StandardCharsets.UTF_8));
          }
        };
      }
      if (grips != null
          && source != null
          && type == PackType.CLIENT_RESOURCES
          && location.getNamespace().equals("minecraft")
          && location.getPath().startsWith("punchy/compat/")
          && location.getPath().endsWith(".json")) {
        return () -> PunchyGrips.select(source.get(), grips);
      }
      return source;
    }

    @Override
    public IoSupplier<InputStream> getRootResource(String... path) {
      return original.getRootResource(path);
    }

    @Override
    public IoSupplier<InputStream> getResource(PackType type, ResourceLocation location) {
      return hidden(type, location)
          ? null
          : selected(type, location, original.getResource(type, location));
    }

    @Override
    public void listResources(PackType type, String namespace, String path, ResourceOutput output) {
      original.listResources(
          type,
          namespace,
          path,
          (location, supplier) -> {
            if (!hidden(type, location))
              output.accept(location, selected(type, location, supplier));
          });
    }

    @Override
    public Set<String> getNamespaces(PackType type) {
      return original.getNamespaces(type);
    }

    @Override
    public <T> T getMetadataSection(MetadataSectionSerializer<T> serializer) throws IOException {
      return original.getMetadataSection(serializer);
    }

    @Override
    public PackLocationInfo location() {
      return original.location();
    }

    @Override
    public boolean isHidden() {
      return original.isHidden();
    }

    @Override
    public void close() {
      original.close();
    }
  }
}
