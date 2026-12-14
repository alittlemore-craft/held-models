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
import net.minecraft.client.resources.model.ModelResourceLocation;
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
  private static final ResourceLocation SMOKE_ARROW =
      ResourceLocation.fromNamespaceAndPath("aeroscapes_reimagine", "smoke_arrow");
  private static final ResourceLocation SMOKE_BOMB =
      ResourceLocation.fromNamespaceAndPath("smoke_screens", "smoke_bomb");
  private static final Map<ResourceLocation, Category> EVASION_EQUIPMENT =
      Map.of(
          ResourceLocation.fromNamespaceAndPath("smoke_screens", "slipstep_phial"),
          Category.INSTRUMENTS_AND_OTHER_ITEMS,
          ResourceLocation.fromNamespaceAndPath("smoke_screens", "throwing_knife"),
          Category.WEAPONS_AND_AMMUNITION,
          ResourceLocation.fromNamespaceAndPath("smoke_screens", "smoke_cartridge"),
          Category.WEAPONS_AND_AMMUNITION,
          ResourceLocation.fromNamespaceAndPath("smoke_screens", "signal_rocket"),
          Category.WEAPONS_AND_AMMUNITION,
          ResourceLocation.fromNamespaceAndPath("smoke_screens", "smoke_disperser"),
          Category.WEAPONS_AND_AMMUNITION);
  private static final Map<ResourceLocation, ResourceLocation> EVASION_MODELS =
      EVASION_EQUIPMENT.keySet().stream()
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
    if (mods != null && mods.isLoaded("smoke_screens")) {
      supported.put(SMOKE_ARROW, Category.WEAPONS_AND_AMMUNITION);
      supported.put(SMOKE_BOMB, Category.WEAPONS_AND_AMMUNITION);
      supported.putAll(EVASION_EQUIPMENT);
    }
    packItems.apply(packs).forEach(supported::putIfAbsent);
    HeldModelsConfig.setSupportedItems(supported);
  }

  static @Nullable ResourceLocation builtInOwner(ResourceLocation resource) {
    if (SMOKE_ARROW_MODEL.equals(resource)) return SMOKE_ARROW;
    if (SMOKE_BOMB_MODEL.equals(resource)) return SMOKE_BOMB;
    var item = EVASION_MODELS.get(resource);
    if (item != null) return item;
    return VanillaHeldModels.builtInOwner(resource);
  }

  @SubscribeEvent
  public static void registerEquipmentModels(ModelEvent.RegisterAdditional event) {
    if (isEnabled(FLINT_AND_STEEL) && ModList.get().isLoaded("punchy")) event.register(STEEL);
    for (String path :
        List.of(
            "smoke_arrow", "smoke_bomb", "smoke_disperser", "throwing_knife", "signal_rocket")) {
      var item = path.equals("smoke_arrow") ? SMOKE_ARROW : SMOKE_BOMB.withPath(path);
      if (isEnabled(item)) {
        event.register(
            ModelResourceLocation.standalone(
                ResourceLocation.fromNamespaceAndPath(ID, "item/smoke_screens/" + path)));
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
