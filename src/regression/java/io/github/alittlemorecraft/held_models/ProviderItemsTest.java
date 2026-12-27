package io.github.alittlemorecraft.held_models;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;

final class ProviderItemsTest {
  private ProviderItemsTest() {}

  static void verify(PackResources pack) {
    var items = new HashMap<ResourceLocation, HeldModelsConfig.Category>();
    ProviderItems.addInstalled(items, id -> false);
    if (!items.isEmpty()) throw new AssertionError("Uninstalled items in the catalogue");
    var rod = ResourceLocation.parse("tide:crystal_fishing_rod");
    var watch = ResourceLocation.parse("tide:pocket_watch");
    var knife = ResourceLocation.parse("farmersdelight:iron_knife");
    var present = Set.of(rod, watch, knife, ResourceLocation.parse("tide:unknown"));
    ProviderItems.addInstalled(items, present::contains);
    if (!items.keySet().equals(Set.of(rod, watch, knife))) throw new AssertionError(items);
    var filtered = ItemModelResources.select(pack, Set.of(knife, watch));
    var type = PackType.CLIENT_RESOURCES;
    var knifePath = ResourceLocation.parse("farmersdelight:models/item/iron_knife.json");
    var cast = ResourceLocation.parse("tide:modefite_items_override/crystal_fishing_rod.json");
    if (filtered.getResource(type, knifePath) == null
        || filtered.getResource(type, cast) != null
        || ItemModelResources.select(pack, Set.of(rod)).getResource(type, cast) == null)
      throw new AssertionError("Independent provider toggles");
    var installed = Map.of("tide", "2.1.1", "modefite", "1.0.1+1.21.1");
    if (HeldModelMixinPlugin.shouldApplyForVersions("TideRodLineMixin", installed::get)
        || !HeldModelMixinPlugin.shouldApplyForVersions("ModefiteTideCastMixin", installed::get))
      throw new AssertionError("Tide without Punchy");
    ProviderItems.addInstalled(items, id -> true);
    if (items.size() != 739)
      throw new AssertionError("Expected 739 provider items, found " + items.size());
  }
}
