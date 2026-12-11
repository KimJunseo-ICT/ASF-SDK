package com.minecrafteft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public final class Ai2ItemRenderer extends BlockEntityWithoutLevelRenderer {
    private static Ai2ItemRenderer instance;
    private Ai2ItemRenderer() { super(Minecraft.getInstance().getBlockEntityRenderDispatcher(),Minecraft.getInstance().getEntityModels()); }
    public static Ai2ItemRenderer instance() { if(instance==null) instance=new Ai2ItemRenderer();return instance; }
    @Override public void renderByItem(ItemStack stack,ItemDisplayContext context,PoseStack pose,MultiBufferSource buffers,int light,int overlay) {
        pose.pushPose();
        pose.translate(.5,.5,.5);
        if(stack.getItem()==com.minecrafteft.registry.ModContent.ALU_SPLINT.get()) {
            // Match the original item display's .89-block width across the roll.
            pose.scale(6.3F,6.3F,6.3F);
            AluSplintModel.rolled(pose,buffers,light);
            pose.popPose();
            return;
        }
        if(stack.getItem()==com.minecrafteft.registry.ModContent.ANALGIN.get()) {
            // Blister sheet, always shown full (no per-use change for now).
            float sheet=context==ItemDisplayContext.GUI?3.3F:2.4F;
            pose.scale(sheet,sheet,sheet);
            if(context==ItemDisplayContext.GUI) {
                pose.mulPose(Axis.YP.rotationDegrees(-18));
                pose.mulPose(Axis.ZP.rotationDegrees(-20));
            }
            AnalginModel.blister(pose,buffers,light,0,-1,0);
            pose.popPose();
            return;
        }
        if(stack.getItem()==com.minecrafteft.registry.ModContent.SOPPO_DOGTAG.get()) {
            // Placed like the basic dogtag model: the top of the chain near the top of the block, hanging down.
            // NONE is the first-person dogtag hold (Ai2FirstPersonRenderer); it and the third-person hands swing.
            if(context==ItemDisplayContext.GUI) SoppoDogtagModel.icon(pose,buffers,light);
            else {
                boolean first=context==ItemDisplayContext.NONE || context.firstPerson();
                boolean held=first || context==ItemDisplayContext.THIRD_PERSON_LEFT_HAND || context==ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
                var sway=held?KeyringSway.angles(KeyringSway.holder(first),KeyringSway.partial()):new float[2];
                pose.translate(0,.47F,0);
                SoppoDogtagModel.render(pose,buffers,light,sway[0],sway[1]);
            }
            pose.popPose();
            return;
        }
        if(stack.getItem() instanceof com.minecrafteft.phone.PhoneItem) {
            // Carried in the off hand but not raised with F: nothing in the hand.
            if(context.firstPerson() || context==ItemDisplayContext.THIRD_PERSON_LEFT_HAND || context==ItemDisplayContext.THIRD_PERSON_RIGHT_HAND) {
                if(!com.minecrafteft.phone.PhoneItem.raised(stack)) { pose.popPose();return; }
            }
            // .64 tall handset: fill the slot by height, turned a little to show the bumpers and side keys.
            var model=com.minecrafteft.phone.PhoneItem.model(stack);
            boolean charm=model.soppo;
            float s=context==ItemDisplayContext.GUI?(charm?1.12F:1.38F):1.1F;
            // The Soppo keyring hangs off the left side: shift the slot view right so the charm fits too.
            if(charm && context==ItemDisplayContext.GUI) pose.translate(.11F,.02F,0);
            pose.scale(s,s,s);
            if(context==ItemDisplayContext.GUI) {
                pose.mulPose(Axis.YP.rotationDegrees(-20));
                pose.mulPose(Axis.XP.rotationDegrees(6));
            }
            boolean held=context.firstPerson() || context==ItemDisplayContext.THIRD_PERSON_LEFT_HAND || context==ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
            var sway=charm && held?KeyringSway.angles(KeyringSway.holder(context.firstPerson()),KeyringSway.partial()):new float[2];
            // Foldables are shown folded as items; they open only in the landscape app view.
            PhoneModel.render(pose,buffers,light,model,sway[0],sway[1],0);
            pose.popPose();
            return;
        }
        if(stack.getItem() instanceof com.minecrafteft.medical.InjectorItem injector) {
            // Pen is .94 long like the old template; the item JSON display tilts it across the slot.
            InjectorModel.closed(pose,buffers,light,injector.kind);
            pose.popPose();
            return;
        }
        if(stack.getItem()==com.minecrafteft.registry.ModContent.SECURE_CONTAINER.get()) {
            // Block-sized case (.80 wide, .54 tall), bottom-origin: centre it, then show it like a block in the slot.
            if(context==ItemDisplayContext.GUI) {
                pose.mulPose(Axis.XP.rotationDegrees(28));
                pose.mulPose(Axis.YP.rotationDegrees(-35));
                pose.scale(.86F,.86F,.86F);
            }
            pose.translate(0,-SecureContainerShape.HEIGHT/2,0);
            SecureContainerModel.render(pose,buffers,light);
            pose.popPose();
            return;
        }
        if(stack.getItem()==com.minecrafteft.registry.ModContent.TACTICAL_SLING.get()) {
            // Bag plus its sling loop is about .66 tall; sized so the loop stays inside a 3x3 stash footprint.
            if(context==ItemDisplayContext.GUI) {
                pose.scale(1.28F,1.28F,1.28F);
                pose.mulPose(Axis.XP.rotationDegrees(8));
                pose.mulPose(Axis.YP.rotationDegrees(-28));
                pose.mulPose(Axis.ZP.rotationDegrees(-6));
            }
            TacticalSlingModel.item(pose,buffers,light);
            pose.popPose();
            return;
        }
        if(stack.getItem()==com.minecrafteft.registry.ModContent.TAKEDOWN_SLING.get()) {
            // Model is in true block units (.82 long); the JSON display sizes each view. In the slot it fits by height.
            if(context==ItemDisplayContext.GUI) {
                pose.scale(1.12F,1.12F,1.12F);
                pose.mulPose(Axis.XP.rotationDegrees(8));
                pose.mulPose(Axis.YP.rotationDegrees(-28));
                pose.mulPose(Axis.ZP.rotationDegrees(-6));
            }
            TakedownBagModel.item(pose,buffers,light);
            pose.popPose();
            return;
        }
        float scale=context==ItemDisplayContext.GUI?2.45F:1.65F;
        pose.scale(scale,scale,scale);
        if(context==ItemDisplayContext.GUI) {
            pose.mulPose(Axis.XP.rotationDegrees(10));
            pose.mulPose(Axis.YP.rotationDegrees(-22));
            pose.mulPose(Axis.ZP.rotationDegrees(-8));
        }
        if (stack.getItem() instanceof com.minecrafteft.medical.MedikitItem kit
                && kit.type == com.minecrafteft.medical.MedikitType.IFAK) {
            IfakPouchModel.kit(pose, buffers, light);
        } else if (stack.getItem() instanceof com.minecrafteft.medical.MedikitItem kit
                && kit.type == com.minecrafteft.medical.MedikitType.SALEWA) {
            // 1.8x taller than the IFAK: fit the slot by height instead of the shared scale.
            if (context == ItemDisplayContext.GUI) pose.scale(.6F, .6F, .6F);
            SalewaKitModel.bag(pose, buffers, light);
        } else if (stack.getItem() instanceof com.minecrafteft.medical.MedikitItem kit
                && kit.type == com.minecrafteft.medical.MedikitType.AFAK) {
            AfakKitModel.kit(pose, buffers, light);
        } else if (stack.getItem() instanceof com.minecrafteft.medical.MedikitItem kit
                && kit.type == com.minecrafteft.medical.MedikitType.CAR) {
            // .60 wide like the Salewa kit is tall: same slot fit.
            if (context == ItemDisplayContext.GUI) pose.scale(.6F, .6F, .6F);
            CarKitModel.kit(pose, buffers, light);
        } else {
            Ai2CaseModel.kit(pose,buffers,light);
        }
        pose.popPose();
    }
}
