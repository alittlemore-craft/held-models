package io.github.alittlemorecraft.held_models;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.alittlemorecraft.held_models.HeldModelsConfig.Category;
import io.github.alittlemorecraft.held_models.HeldModelsConfig.Choice;
import io.github.alittlemorecraft.held_models.HeldModelsConfig.Preferences;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.PackSource;

public final class ClimbingModelsTest {
  private static final Set<String> HANDS =
      Set.of(
          "firstperson_lefthand",
          "firstperson_righthand",
          "thirdperson_lefthand",
          "thirdperson_righthand");
  private static final Set<String> GEAR =
      Set.of(
          "climbing_pick",
          "reinforced_climbing_pick",
          "safety_tether",
          "reinforced_safety_tether",
          "zipline_trolley",
          "reinforced_zipline_trolley",
          "stopper_ring",
          "copper_stopper_ring");

  private ClimbingModelsTest() {}

  public static void main(String[] args) throws Exception {
    var location =
        new PackLocationInfo(
            "mod/held_models:models", Component.empty(), PackSource.BUILT_IN, Optional.empty());
    var root =
        Path.of(ClimbingModelsTest.class.getResource("/models/pack.mcmeta").toURI()).getParent();
    try (var pack = new PathPackResources(location, root)) {
      verifySelection(pack);
      GripSelectionTest.verify(pack);
      ProviderItemsTest.verify(pack);
    }
    System.out.println("Climbing gear resolved with independent hand model settings.");
  }

  private static void verifySelection(PackResources pack) throws IOException {
    var category = Category.TOOLS;
    var catalogue = HeldModelsMod.ENDURANCE_EQUIPMENT;
    var disabled = Preferences.defaults().withAll(category, false);
    for (String name : GEAR) {
      var item = ResourceLocation.fromNamespaceAndPath("endurance", name);
      var settings = disabled.withItem(item, category, Choice.ON);
      var enabled =
          catalogue.entrySet().stream()
              .filter(entry -> settings.enabled(entry.getKey(), entry.getValue()))
              .map(java.util.Map.Entry::getKey)
              .collect(Collectors.toSet());
      var resources = ItemModelResources.select(pack, enabled);
      for (String other : GEAR) {
        var path =
            ResourceLocation.fromNamespaceAndPath("endurance", "models/item/" + other + ".json");
        boolean visible = resources.getResource(PackType.CLIENT_RESOURCES, path) != null;
        require(visible == name.equals(other), "Independent hand model selection: " + other);
      }
      require(catalogue.get(item) == category, "Category setting: " + item);
      verifyModel(resources, item);
    }
  }

  private static void verifyModel(PackResources pack, ResourceLocation item) throws IOException {
    var model = read(pack, item.withPrefix("item/"));
    var views = model.getAsJsonObject("perspectives");
    require(
        model.get("loader").getAsString().equals("neoforge:separate_transforms")
            && views.keySet().equals(HANDS),
        "Only hand contexts use the 3D model: " + item);
    var icon =
        model.getAsJsonObject("base").getAsJsonObject("textures").get("layer0").getAsString();
    require(icon.equals(item.withPrefix("item/").toString()), "Native icon: " + item);
    for (String hand : HANDS) {
      var target = ResourceLocation.parse(views.getAsJsonObject(hand).get("parent").getAsString());
      var shape = read(pack, target);
      require(shape.getAsJsonObject("display").has(hand), "Missing grip transform: " + hand);
      require(shape.getAsJsonArray("elements").size() > 1, "Solid equipment: " + item);
      var texture =
          ResourceLocation.parse(shape.getAsJsonObject("textures").get("gear").getAsString());
      require(
          pack.getResource(
                  PackType.CLIENT_RESOURCES,
                  texture.withPath("textures/" + texture.getPath() + ".png"))
              != null,
          "Missing material: " + texture);
    }
  }

  private static JsonObject read(PackResources pack, ResourceLocation model) throws IOException {
    var path = model.withPath("models/" + model.getPath() + ".json");
    var stream = pack.getResource(PackType.CLIENT_RESOURCES, path);
    require(stream != null, "Missing model: " + model);
    try (var reader = new InputStreamReader(stream.get(), StandardCharsets.UTF_8)) {
      return JsonParser.parseReader(reader).getAsJsonObject();
    }
  }

  private static void require(boolean ok, String message) {
    if (!ok) throw new AssertionError(message);
  }
}
