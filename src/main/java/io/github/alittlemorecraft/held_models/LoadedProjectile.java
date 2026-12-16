package io.github.alittlemorecraft.held_models;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Transformation;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.QuadTransformers;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

@EventBusSubscriber(modid = HeldModelsMod.ID, value = Dist.CLIENT)
public final class LoadedProjectile extends BakedModelWrapper<BakedModel> {
  private static final ResourceLocation SMOKE = HeldModelsMod.SMOKE_ARROW;
  private static final ResourceLocation NOCKED =
      ResourceLocation.parse("smoke_screens:smoke_arrow_nocked");
  private static final Map<ResourceLocation, ModelResourceLocation> MODELS =
      Map.of(
          ResourceLocation.withDefaultNamespace("arrow"),
          id("relics/arrow"),
          ResourceLocation.withDefaultNamespace("tipped_arrow"),
          id("relics/tipped_arrow"),
          ResourceLocation.withDefaultNamespace("spectral_arrow"),
          id("relics/spectral_arrow"),
          ResourceLocation.withDefaultNamespace("firework_rocket"),
          id("embers/firework_rocket"),
          SMOKE,
          id("smoke_screens/smoke_arrow"));
  private static final Map<Key, LoadedProjectile> CACHE = new LinkedHashMap<>();
  private final List<BakedQuad> quads;

  private record Ammo(ResourceLocation item, int color, boolean flat) {}

  private record Key(BakedModel base, float draw, List<Ammo> loads) {}

  private static ModelResourceLocation id(String path) {
    return ModelResourceLocation.standalone(
        ResourceLocation.fromNamespaceAndPath(HeldModelsMod.ID, "item/" + path));
  }

  @SubscribeEvent
  public static void register(ModelEvent.RegisterAdditional event) {
    MODELS.forEach(
        (item, model) -> {
          if (!item.equals(SMOKE) && HeldModelsMod.isEnabled(item)) event.register(model);
        });
  }

  @SubscribeEvent
  public static void reload(ModelEvent.BakingCompleted event) {
    CACHE.clear();
  }

  public static BakedModel resolve(
      ResourceLocation id, BakedModel base, ItemStack stack, @Nullable LivingEntity entity) {
    if (!id.getNamespace().equals(HeldModelsMod.ID)) return base;
    float draw =
        switch (id.getPath()) {
          case "item/relics/bow_0", "item/relics/flame_0" -> 6.02F;
          case "item/relics/bow_1", "item/relics/flame_1" -> 9.12F;
          case "item/relics/bow_2", "item/relics/flame_2" -> 11.67F;
          case "item/relics/crossbow_loaded" -> 0F;
          default -> -1F;
        };
    if (draw < 0) return base;
    List<Ammo> loads;
    if (draw > 0) {
      if (entity == null || !stack.is(Items.BOW)) return base;
      // Evasion synchronizes the nocked arrow separately from a remote player's inventory.
      var nocked = NeoForgeRegistries.ATTACHMENT_TYPES.get(NOCKED);
      loads =
          List.of(
              nocked != null && entity.hasData(nocked)
                  ? new Ammo(SMOKE, -1, !HeldModelsMod.isEnabled(SMOKE))
                  : ammo(entity.getProjectile(stack)));
    } else {
      var charged =
          stack.getOrDefault(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY);
      loads = charged.getItems().stream().limit(3).map(LoadedProjectile::ammo).toList();
      if (loads.isEmpty()) return base;
    }
    var key = new Key(base, draw, loads);
    if (CACHE.size() >= 128 && !CACHE.containsKey(key))
      CACHE.remove(CACHE.keySet().iterator().next());
    return CACHE.computeIfAbsent(key, LoadedProjectile::new);
  }

  private static Ammo ammo(ItemStack stack) {
    var item = BuiltInRegistries.ITEM.getKey(stack.getItem());
    if (stack.is(Items.ARROW)
        && stack
            .getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
            .contains(SMOKE.toString())) item = SMOKE;
    if (!MODELS.containsKey(item)) item = ResourceLocation.withDefaultNamespace("arrow");
    int color =
        stack.is(Items.TIPPED_ARROW)
            ? stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).getColor()
            : -1;
    return new Ammo(item, color, !HeldModelsMod.isEnabled(item));
  }

  private LoadedProjectile(Key key) {
    super(key.base());
    var result = new ArrayList<>(faces(originalModel));
    var manager = Minecraft.getInstance().getModelManager();
    int index = 0;
    for (Ammo ammo : key.loads()) {
      var model =
          manager.getModel(
              ammo.flat() ? ModelResourceLocation.inventory(ammo.item()) : MODELS.get(ammo.item()));
      if (model == manager.getMissingModel()) continue;
      boolean rocket = ammo.item().getPath().equals("firework_rocket");
      boolean smoke = ammo.item().equals(SMOKE);
      float side =
          switch (index++) {
            case 1 -> -1;
            case 2 -> 1;
            default -> 0;
          };
      // Both meshes have their string in local coordinates. Place the tail at its moving centre.
      var pose = new Matrix4f();
      if (key.draw() > 0) {
        pose.translate(.5F + key.draw() / 16, .5F, .5F)
            .rotateZ((float) Math.PI / 2)
            .rotateX((float) Math.atan2(1.55F, key.draw()));
      } else {
        pose.translate(.5F + side * (rocket ? .18F : .095F), rocket ? .644F : .596F, .65F)
            .rotateY(-side * .13F)
            .rotateX(-(float) Math.PI / 2);
      }
      if (ammo.flat()) {
        pose.rotateY((float) Math.PI / 2)
            .rotateZ((float) Math.PI / 4)
            .scale(.78F)
            .translate(-.15625F, -.15625F, -.5F);
      } else {
        float scale = rocket ? .77F : smoke ? .85F : 1F;
        pose.scale(scale).translate(-.5F, rocket ? -.15F : smoke ? -.05625F : -.085F, -.5F);
      }
      for (var quad : QuadTransformers.applying(new Transformation(pose)).process(faces(model))) {
        if (quad.isTinted() && ammo.color() != -1) {
          QuadTransformers.applyingColor(0xff000000 | ammo.color()).processInPlace(quad);
          quad =
              new BakedQuad(
                  quad.getVertices(),
                  -1,
                  quad.getDirection(),
                  quad.getSprite(),
                  quad.isShade(),
                  quad.hasAmbientOcclusion());
        }
        result.add(quad);
      }
    }
    quads = List.copyOf(result);
  }

  private static List<BakedQuad> faces(BakedModel model) {
    return model.getQuads(null, null, RandomSource.create(0), ModelData.EMPTY, null);
  }

  @Override
  public List<BakedQuad> getQuads(
      @Nullable BlockState state, @Nullable Direction side, RandomSource random) {
    return side == null ? quads : List.of();
  }

  @Override
  public List<BakedQuad> getQuads(
      @Nullable BlockState state,
      @Nullable Direction side,
      RandomSource random,
      ModelData data,
      @Nullable RenderType type) {
    return getQuads(state, side, random);
  }

  @Override
  public List<BakedModel> getRenderPasses(ItemStack stack, boolean fabulous) {
    return List.of(this);
  }

  @Override
  public BakedModel applyTransform(ItemDisplayContext context, PoseStack pose, boolean left) {
    originalModel.applyTransform(context, pose, left);
    return this;
  }
}
