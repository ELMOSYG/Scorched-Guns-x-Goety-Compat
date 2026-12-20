package top.ribs.scgunsgoety.mixin;

import com.Polarice3.Goety.client.render.layer.HierarchicalArmorLayer;
import com.Polarice3.Goety.client.render.layer.HierarchicalArmor;
import com.Polarice3.Goety.client.render.model.IllagerServantModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.ClientHooks;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.renderer.GeoArmorRenderer;
import software.bernie.geckolib.util.InternalUtil;
import top.ribs.scgunsgoety.GeoArmorSupport;

/**
 * Goety's PillagerServantRenderer (and other illager-shaped servants) uses Goety's own
 * HierarchicalArmorLayer instead of vanilla HumanoidArmorLayer. GeckoLib 4.9.6 only hooks the
 * vanilla layer (its HumanoidArmorLayerMixin calls InternalUtil.tryRenderGeoArmorPiece), so any
 * GeckoLib armor (e.g. Scorched Guns Adrien/Ridgetop sets) worn by a pillager servant is skipped
 * or rendered as the wrong vanilla model. This mixin gives the hierarchical layer the same
 * GeckoLib armor path:
 *
 * <ol>
 *   <li>at render HEAD, render each worn GeckoLib armor piece through GeckoLib's own
 *       tryRenderGeoArmorPiece with Goety's outer/inner biped model, first copying the illager
 *       model's pose into it (same copyPropertiesTo call the vanilla hierarchical renderer uses);</li>
 *   <li>redirect the layer's getItemBySlot calls so the original hierarchical renderer sees
 *       ItemStack.EMPTY for those GeckoLib pieces instead of drawing them through its vanilla
 *       armor path a second time. Non-GeckoLib (vanilla) armor and banners are untouched.</li>
 * </ol>
 */
@Mixin(HierarchicalArmorLayer.class)
public abstract class HierarchicalArmorLayerMixin {
   @Shadow
   @Final
   private HumanoidModel defaultBipedModel;

   @Shadow
   @Final
   private HumanoidModel innerModel;

   @Shadow
   @Final
   private RenderLayerParent renderer;

   @Shadow
   protected abstract void setModelSlotVisible(HumanoidModel model, EquipmentSlot slot);

   /** Bitmask of EquipmentSlot#ordinal() values whose Geo armor was rendered at render HEAD. */
   @Unique
   private int scguns$geoHandledSlots;

   @SuppressWarnings({"unchecked", "rawtypes"})
   @Inject(method = "render", at = @At("HEAD"))
   private void scguns$renderGeoArmor(
      PoseStack poseStack,
      MultiBufferSource bufferSource,
      int packedLight,
      LivingEntity entity,
      float limbSwing,
      float limbSwingAmount,
      float partialTick,
      float ageInTicks,
      float netHeadYaw,
      float headPitch,
      CallbackInfo ci
   ) {
      this.scguns$geoHandledSlots = 0;
      // Only the standard illager-servant skeleton (PillagerServant / EvokerServant, both use
      // IllagerServantModel) has the armor parts at the vanilla biped pivots this GeoArmorRenderer
      // binding is calibrated for. Special models (EnchanterModel, CryologerModel, CrusherModel,
      // GeomancerModel, IceologerModel, MountaineerModel, ...) move/duplicate armor bones; drawing
      // Geo armor there misaligns it, so hide Geo armor pieces for those types instead (vanilla
      // armor still goes through Goety's own hierarchical layer untouched).
      boolean geoSupported = this.renderer.getModel() instanceof IllagerServantModel;
      for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
         ItemStack stack = entity.getItemBySlot(slot);
         if (!GeoArmorSupport.isGeoArmor(stack, slot)) {
            continue;
         }
         if (!geoSupported) {
            // Mark hidden: the @Redirect below turns this slot into EMPTY for the original
            // HierarchicalArmorLayer, so no misaligned Geo model and no purple-black vanilla model.
            this.scguns$geoHandledSlots |= 1 << slot.ordinal();
            continue;
         }
         HumanoidModel baseModel = slot == EquipmentSlot.LEGS ? this.innerModel : this.defaultBipedModel;
         // IllagerServantModel is a HierarchicalModel, not a HumanoidModel. Its copyPropertiesTo
         // overload only accepts an IllagerServantModel; calling the generic EntityModel version is
         // a no-op. Copy the rotations AND positions from the model's actual HierarchicalArmor parts
         // (head/body/rightHand/leftHand/legs) into the biped baseModel. Positions matter: Goety's
         // original renderChestplate zeroes defaultBipedModel's arm x/y/z, so without restoring
         // them GeoArmorRenderer's arm formula (+5/+2) puts both armor arms at the chest centre.
         HierarchicalArmorLayerMixin.copyHierarchicalPose(this.renderer.getModel(), baseModel);
         boolean rendered = false;
         if (GeoRenderProvider.of(stack) != GeoRenderProvider.DEFAULT) {
            // Modern GeckoLib 4.9.6 path (Scorched Guns' own Adrien/Ridgetop etc).
            rendered = InternalUtil.tryRenderGeoArmorPiece(
               poseStack,
               bufferSource,
               entity,
               stack,
               slot,
               (HumanoidModel<LivingEntity>) baseModel,
               (HumanoidModel<LivingEntity>) baseModel,
               partialTick,
               packedLight,
               limbSwing,
               limbSwingAmount,
               ageInTicks,
               netHeadYaw,
               headPitch,
               (model, equipmentSlot) -> this.setModelSlotVisible((HumanoidModel) model, equipmentSlot)
            );
         } else {
            // Legacy GeckoLib 4.9.x path still used by Scorched Guns Extra (GeoArmorSetPartItem):
            // its IClientItemExtensions#getHumanoidArmorModel returns a prepped GeoArmorRenderer.
            // The original hierarchical layer would call modelIn.head/body/rightArm.render(), which
            // draws the vanilla biped model with the armor material's (non-existent) layer texture
            // -> purple-black blocks. Render the returned GeoArmorRenderer directly instead.
            var legacyModel = ClientHooks.getArmorModel(entity, stack, slot, baseModel);
            if (legacyModel instanceof GeoArmorRenderer<?> geoRenderer) {
               geoRenderer.renderToBuffer(poseStack, null, packedLight, OverlayTexture.NO_OVERLAY, -1);
               rendered = true;
            }
         }
         if (rendered) {
            this.scguns$geoHandledSlots |= 1 << slot.ordinal();
         }
      }
   }

   @Redirect(
      method = "render",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/LivingEntity;getItemBySlot(Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/world/item/ItemStack;"
      )
   )
   private ItemStack scguns$hideGeoArmorFromHierarchicalPath(LivingEntity entity, EquipmentSlot slot) {
      ItemStack stack = entity.getItemBySlot(slot);
      return (this.scguns$geoHandledSlots & (1 << slot.ordinal())) != 0 ? ItemStack.EMPTY : stack;
   }

   private static void copyHierarchicalPose(EntityModel<?> model, HumanoidModel baseModel) {
      if (!(model instanceof HierarchicalArmor armor)) {
         return;
      }
      // EntityModel.young defaults to TRUE (only LivingEntityRenderer sets it to entity.isBaby()
      // on the main model). The biped armor baseModel we create from ModelLayers is a plain
      // HumanoidModel, so it still had young=true; GeoArmorRenderer.applyBaseModel copies that and
      // scaleModelForBaby scales every Geo armor set down to baby size. The HierarchicalArmor parent
      // model already carries the real adult/baby state, so propagate it.
      baseModel.young = model.young;
      copyPart(first(armor.headPartArmors()), baseModel.head);
      copyPart(first(armor.bodyPartArmors()), baseModel.body);
      copyPart(first(armor.rightHandArmors()), baseModel.rightArm);
      copyPart(first(armor.leftHandArmors()), baseModel.leftArm);
      copyPart(first(armor.rightLegPartArmors()), baseModel.rightLeg);
      copyPart(first(armor.leftLegPartArmors()), baseModel.leftLeg);
   }

   private static ModelPart first(Iterable<ModelPart> parts) {
      for (ModelPart part : parts) {
         return part;
      }
      return null;
   }

   private static void copyPart(ModelPart from, ModelPart to) {
      if (from == null || to == null) {
         return;
      }
      // Positions too: Goety's original hierarchical render resets defaultBipedModel arm x/y/z to 0
      // before each frame, and GeoArmorRenderer positions the arm bones as (x + 5, 2 - y). With
      // zeroed positions both arms collapse onto the chest centre.
      to.x = from.x;
      to.y = from.y;
      to.z = from.z;
      to.xRot = from.xRot;
      to.yRot = from.yRot;
      to.zRot = from.zRot;
   }
}
