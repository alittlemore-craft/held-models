package io.github.alittlemorecraft.held_models;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.SharedConstants;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.IoSupplier;
import net.neoforged.fml.loading.LoadingModList;

final class GripSelectionTest {
  private GripSelectionTest() {}

  static void verify(PackResources pack) throws IOException {
    LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
    SharedConstants.tryDetectVersion();
    Bootstrap.bootStrap();
    var catalogue = VanillaHeldModels.supportedItems().keySet();
    var all = grips(pack, catalogue);
    for (String key :
        Set.of(
            "diamond_pickaxe",
            "iron_pickaxe",
            "water_bucket",
            "brush",
            "flint_and_steel",
            "name_tag",
            "fishing_rod")) {
      if (!all.containsKey(ResourceLocation.withDefaultNamespace(key)))
        throw new AssertionError("Missing grip: " + key);
    }
    if (!grips(pack, Set.of()).isEmpty()) throw new AssertionError("Disabled grips remain");
    for (var id : catalogue) {
      var expected = all.containsKey(id) ? Map.of(id, all.get(id)) : Map.of();
      if (!grips(pack, Set.of(id)).equals(expected))
        throw new AssertionError("Selection leaks: " + id);
    }
  }

  private static Map<ResourceLocation, JsonObject> grips(
      PackResources pack, Set<ResourceLocation> enabled) throws IOException {
    var selected = ItemModelResources.select(pack, enabled);
    Map<ResourceLocation, IoSupplier<InputStream>> listed = new HashMap<>();
    selected.listResources(PackType.CLIENT_RESOURCES, "minecraft", "punchy/compat", listed::put);
    Map<ResourceLocation, JsonObject> profiles = new HashMap<>();
    for (var entry : listed.entrySet()) {
      var data = read(entry.getValue());
      if (!data.equals(read(selected.getResource(PackType.CLIENT_RESOURCES, entry.getKey()))))
        throw new AssertionError("Grip discovery disagrees with lookup: " + entry.getKey());
      if (data.has("item"))
        throw new AssertionError("Global tuning affects unrelated items: " + entry.getKey());
      data.getAsJsonObject("itemSpecific")
          .entrySet()
          .forEach(
              e -> {
                var id = ResourceLocation.parse(e.getKey());
                if (!enabled.contains(id)) throw new AssertionError("Disabled grip: " + id);
                profiles.put(id, e.getValue().getAsJsonObject());
              });
    }
    return profiles;
  }

  private static JsonObject read(IoSupplier<InputStream> stream) throws IOException {
    try (var reader = new InputStreamReader(stream.get(), StandardCharsets.UTF_8)) {
      return JsonParser.parseReader(reader).getAsJsonObject();
    }
  }
}
