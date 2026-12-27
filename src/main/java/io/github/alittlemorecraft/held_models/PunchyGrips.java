package io.github.alittlemorecraft.held_models;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;

/** Punchy reads its own resources independently of the baked model manager. */
final class PunchyGrips {
  private PunchyGrips() {}

  static InputStream select(InputStream source, Set<ResourceLocation> enabled) throws IOException {
    JsonObject data;
    try (var reader = new InputStreamReader(source, StandardCharsets.UTF_8)) {
      data = JsonParser.parseReader(reader).getAsJsonObject();
    }
    var profiles = data.getAsJsonObject("itemSpecific");
    if (profiles == null) {
      profiles = new JsonObject();
      data.add("itemSpecific", profiles);
    }
    profiles
        .entrySet()
        .removeIf(entry -> !enabled.contains(ResourceLocation.parse(entry.getKey())));

    // A global tool kind would also change disabled siblings and other mods' tools.
    if (data.remove("item") instanceof JsonObject groups) {
      for (var id : enabled) {
        String kind = kind(id);
        if (!groups.has(kind) || profiles.has(id.toString())) continue;
        var profile = groups.getAsJsonObject(kind).deepCopy();
        profile.addProperty("kind", kind);
        profiles.add(id.toString(), profile);
      }
    }
    return new ByteArrayInputStream(data.toString().getBytes(StandardCharsets.UTF_8));
  }

  private static String kind(ResourceLocation id) {
    // Client resources load before the server sends its tool tags.
    var item = BuiltInRegistries.ITEM.get(id);
    if (item instanceof SwordItem) return "SWORD";
    if (item instanceof AxeItem) return "AXE";
    if (item instanceof PickaxeItem) return "PICKAXE";
    if (item instanceof ShovelItem) return "SHOVEL";
    if (item instanceof HoeItem) return "HOE";
    if (item instanceof MaceItem) return "MACE";
    if (item instanceof BowItem) return "BOW";
    if (item == Items.ARROW) return "ARROW";
    if (item instanceof FishingRodItem
        || item == Items.CARROT_ON_A_STICK
        || item == Items.WARPED_FUNGUS_ON_A_STICK) return "FISHING_ROD";
    return "";
  }
}
