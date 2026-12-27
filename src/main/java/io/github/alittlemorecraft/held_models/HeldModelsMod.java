package io.github.alittlemorecraft.held_models;

import io.github.alittlemorecraft.held_models.HeldModelsConfig.Category;
import io.github.alittlemorecraft.held_models.client.HeldModelsConfigScreen;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import org.jetbrains.annotations.Nullable;

@Mod(value = HeldModelsMod.ID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = HeldModelsMod.ID, value = Dist.CLIENT)
public final class HeldModelsMod {
  public static final String ID = "held_models";
  public static final ResourceLocation FLINT_AND_STEEL =
      ResourceLocation.withDefaultNamespace("flint_and_steel");
  public static final ModelResourceLocation STEEL =
      ModelResourceLocation.standalone(
          ResourceLocation.fromNamespaceAndPath(ID, "item/embers/steel"));
  static final ResourceLocation MODEL_PACK = ResourceLocation.fromNamespaceAndPath(ID, "models");
  static final ResourceLocation SMOKE_ARROW =
      ResourceLocation.fromNamespaceAndPath("evasion", "smoke_arrow");
  private static final ResourceLocation SMOKE_BOMB =
      ResourceLocation.fromNamespaceAndPath("evasion", "smoke_bomb");
  private static final Map<ResourceLocation, Category> EVASION_EQUIPMENT =
      Map.of(
          ResourceLocation.fromNamespaceAndPath("evasion", "slipstep_phial"),
          Category.INSTRUMENTS_AND_OTHER_ITEMS,
          ResourceLocation.fromNamespaceAndPath("evasion", "revealing_powder"),
          Category.INSTRUMENTS_AND_OTHER_ITEMS,
          ResourceLocation.fromNamespaceAndPath("evasion", "blink_phial"),
          Category.INSTRUMENTS_AND_OTHER_ITEMS,
          ResourceLocation.fromNamespaceAndPath("evasion", "blink_phial_ii"),
          Category.INSTRUMENTS_AND_OTHER_ITEMS,
          ResourceLocation.fromNamespaceAndPath("evasion", "blink_phial_iii"),
          Category.INSTRUMENTS_AND_OTHER_ITEMS,
          ResourceLocation.fromNamespaceAndPath("evasion", "throwing_knife"),
          Category.WEAPONS_AND_AMMUNITION,
          ResourceLocation.fromNamespaceAndPath("evasion", "smoke_cartridge"),
          Category.WEAPONS_AND_AMMUNITION,
          ResourceLocation.fromNamespaceAndPath("evasion", "signal_rocket"),
          Category.WEAPONS_AND_AMMUNITION,
          ResourceLocation.fromNamespaceAndPath("evasion", "smoke_disperser"),
          Category.WEAPONS_AND_AMMUNITION);
  static final Map<ResourceLocation, HookModel> ENDURANCE_HOOKS = enduranceHooks();
  static final Map<ResourceLocation, Category> ENDURANCE_EQUIPMENT = enduranceEquipment();
  private static final Map<ResourceLocation, ResourceLocation> EQUIPMENT_MODELS =
      Stream.concat(EVASION_EQUIPMENT.keySet().stream(), ENDURANCE_EQUIPMENT.keySet().stream())
          .collect(
              Collectors.toUnmodifiableMap(
                  item -> item.withPath("models/item/" + item.getPath() + ".json"),
                  Function.identity()));
  private static final ResourceLocation SMOKE_ARROW_MODEL =
      SMOKE_ARROW.withPath("models/item/smoke_arrow.json");
  private static final ResourceLocation SMOKE_BOMB_MODEL =
      SMOKE_BOMB.withPath("models/item/smoke_bomb.json");
  private static Function<List<PackResources>, Map<ResourceLocation, Category>> packItems =
      packs -> Map.of();
  private static BooleanSupplier masterEnabled = () -> true;

  public HeldModelsMod(ModContainer container) {
    io.github.alittlemorecraft.held_models.compat.ProviderBuckets.register();
    HeldModelsConfig.register(container);
    HeldModelsConfigScreen.register(container, HeldModelsMod::masterEnabled);
  }

  public static void registerPackItems(
      Function<List<PackResources>, Map<ResourceLocation, Category>> items,
      BooleanSupplier master) {
    packItems = Objects.requireNonNull(items);
    masterEnabled = Objects.requireNonNull(master);
  }

  public static boolean isEnabled(ResourceLocation id) {
    return ItemModelResources.active(id);
  }

  static boolean masterEnabled() {
    return masterEnabled.getAsBoolean();
  }

  static void refreshCatalogue(List<PackResources> packs) {
    var supported = new LinkedHashMap<>(VanillaHeldModels.supportedItems());
    var mods = ModList.get();
    if (mods != null && mods.isLoaded("evasion")) {
      supported.put(SMOKE_ARROW, Category.WEAPONS_AND_AMMUNITION);
      supported.put(SMOKE_BOMB, Category.WEAPONS_AND_AMMUNITION);
      supported.putAll(EVASION_EQUIPMENT);
    }
    if (mods != null && mods.isLoaded("endurance")) {
      ENDURANCE_EQUIPMENT.forEach(
          (id, category) -> {
            if (BuiltInRegistries.ITEM.containsKey(id)) supported.put(id, category);
          });
    }
    ProviderItems.addInstalled(supported, BuiltInRegistries.ITEM::containsKey);
    packItems.apply(packs).forEach(supported::putIfAbsent);
    HeldModelsConfig.setSupportedItems(supported);
  }

  record HookModel(ResourceLocation item, ModelResourceLocation head) {}

  // Endurance identifies a cast by its head. The assembled hook owns the whole cast.
  private static Map<ResourceLocation, HookModel> enduranceHooks() {
    var hooks = new LinkedHashMap<ResourceLocation, HookModel>();
    for (var material : List.of("copper", "iron", "gold", "diamond", "netherite")) {
      var head = ResourceLocation.fromNamespaceAndPath("endurance", material + "_hook_head");
      var item = head.withPath(material + "_grappling_hook");
      var model =
          ResourceLocation.fromNamespaceAndPath(ID, "item/endurance/heads/" + head.getPath());
      hooks.put(head, new HookModel(item, ModelResourceLocation.standalone(model)));
    }
    return Map.copyOf(hooks);
  }

  private static Map<ResourceLocation, Category> enduranceEquipment() {
    var items = new LinkedHashMap<ResourceLocation, Category>();
    ENDURANCE_HOOKS.forEach(
        (head, hook) -> {
          items.put(hook.item(), Category.TOOLS);
          items.put(head, Category.TOOLS);
        });
    for (var tool :
        List.of(
            "climbing_rope",
            "iron_anchor",
            "sliding_ring",
            "climbing_pick",
            "reinforced_climbing_pick",
            "safety_tether",
            "reinforced_safety_tether",
            "zipline_trolley",
            "reinforced_zipline_trolley",
            "stopper_ring",
            "copper_stopper_ring",
            "grappling_hook_handle",
            "soft_grappling_hook_handle",
            "stabilizing_grappling_hook_handle")) {
      items.put(ResourceLocation.fromNamespaceAndPath("endurance", tool), Category.TOOLS);
    }
    for (var glider : List.of("basic_glider", "woven_glider", "reinforced_glider")) {
      items.put(
          ResourceLocation.fromNamespaceAndPath("endurance", glider),
          Category.INSTRUMENTS_AND_OTHER_ITEMS);
    }
    return Map.copyOf(items);
  }

  static @Nullable ResourceLocation builtInOwner(ResourceLocation resource) {
    if (SMOKE_ARROW_MODEL.equals(resource)) return SMOKE_ARROW;
    if (SMOKE_BOMB_MODEL.equals(resource)) return SMOKE_BOMB;
    var item = EQUIPMENT_MODELS.get(resource);
    if (item != null) return item;
    if (ProviderItems.hasNamespace(resource.getNamespace()))
      return ProviderItems.modelOwner(resource, ProviderItems::supports);
    return VanillaHeldModels.builtInOwner(resource);
  }

  @SubscribeEvent
  public static void registerEquipmentModels(ModelEvent.RegisterAdditional event) {
    if (isEnabled(FLINT_AND_STEEL) && ModList.get().isLoaded("punchy")) event.register(STEEL);
    for (var hook : ENDURANCE_HOOKS.values()) {
      if (isEnabled(hook.item())) event.register(hook.head());
    }
    for (String path :
        List.of(
            "smoke_arrow", "smoke_bomb", "smoke_disperser", "throwing_knife", "signal_rocket")) {
      var item = SMOKE_BOMB.withPath(path);
      if (isEnabled(item)) {
        event.register(
            ModelResourceLocation.standalone(
                ResourceLocation.fromNamespaceAndPath(ID, "item/evasion/" + path)));
      }
    }
  }

  @SubscribeEvent
  public static void registerModels(AddPackFindersEvent event) {
    event.addPackFinders(
        MODEL_PACK,
        PackType.CLIENT_RESOURCES,
        Component.translatable("resourcePack.held_models.name"),
        PackSource.BUILT_IN,
        true,
        Pack.Position.TOP);
  }
}
