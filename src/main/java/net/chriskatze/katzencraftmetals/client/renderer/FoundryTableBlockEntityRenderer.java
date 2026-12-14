package net.chriskatze.katzencraftmetals.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.chriskatze.katzencraftmetals.block.custom.FoundryTableBlock;
import net.chriskatze.katzencraftmetals.block.entity.FoundryTableBlockEntity;
import net.chriskatze.katzencraftmetals.metal.ModMoltenMetals;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import static net.chriskatze.katzencraftmetals.block.entity.FoundryTableBlockEntity.*;

public class FoundryTableBlockEntityRenderer implements BlockEntityRenderer<FoundryTableBlockEntity> {
    // One hundredth of a model pixel, horizontal only; all vertical dimensions stay exact.
    static final float WALL_CLEARANCE = 0.01f / 16.0f;
    public FoundryTableBlockEntityRenderer(BlockEntityRendererProvider.Context context) {}
    @Override public boolean shouldRender(FoundryTableBlockEntity table, Vec3 camera) { return true; }

    @Override public void render(FoundryTableBlockEntity table, float partialTick, PoseStack poses,
                                 MultiBufferSource buffers, int light, int overlay) {
        if (table.isEmpty() || table.getLevel() == null) return;
        var metal = ModMoltenMetals.get(table.getStoredMetal()).orElse(null);
        if (metal == null) return;
        var tableState = table.getBlockState();
        if (!tableState.hasProperty(FoundryTableBlock.FACING)) return;
        float fill = table.isCooled() ? 1 : Mth.clamp(FoundryBasinFillSmoother.getDisplayedMoltenAmount(table, partialTick)
                / table.getRequiredMoltenAmount(), 0, 1);
        if (fill <= 0) return;
        float y = Mth.lerp(fill, MOLD_BOTTOM, MOLD_TOP);
        float cooling = table.isCooled() ? 1 : table.isFull()
                ? Mth.clamp((table.getCoolingProgress() + partialTick) / Math.max(1, table.getCoolingDuration()), 0, 1) : 0;
        var frame = MoltenIronAnimation.getFrame(table.getLevel().getGameTime());
        RenderType material = FoundryCastingRenderType.get(metal.animatedTexture(), FoundryIngotTextures.get(metal.id()));
        if (material == null) return; // Shader registration completes before normal world rendering.
        VertexConsumer out = buffers.getBuffer(material);
        poses.pushPose();
        poses.translate(.5,0,.5);
        poses.mulPose(Axis.YP.rotationDegrees(-FoundryTableBlock.modelRotation(tableState.getValue(FoundryTableBlock.FACING))));
        poses.translate(-.5,0,-.5);
        emitCasting(out, poses.last(), y, cooling, frame.minV(), frame.maxV(), light);
        poses.popPose();
    }

    static void emitCasting(VertexConsumer out, PoseStack.Pose pose, float top, float cooling,
                            float minV, float maxV, int light) {
        float x1=MOLD_MIN_X+WALL_CLEARANCE, x2=MOLD_MAX_X-WALL_CLEARANCE;
        float z1=MOLD_MIN_Z+WALL_CLEARANCE, z2=MOLD_MAX_Z-WALL_CLEARANCE;
        float b=MOLD_BOTTOM;
        int alpha = Math.round(cooling * 255);
        // Five outward faces. The bottom is permanently buried against the model's mold floor.
        quad(out,pose,x1,top,z1, x1,top,z2, x2,top,z2, x2,top,z1, 0,1,0, alpha,minV,maxV,light);
        quad(out,pose,x1,top,z1, x2,top,z1, x2,b,z1, x1,b,z1, 0,0,-1, alpha,minV,maxV,light);
        quad(out,pose,x2,top,z2, x1,top,z2, x1,b,z2, x2,b,z2, 0,0,1, alpha,minV,maxV,light);
        quad(out,pose,x1,top,z2, x1,top,z1, x1,b,z1, x1,b,z2, -1,0,0, alpha,minV,maxV,light);
        quad(out,pose,x2,top,z1, x2,top,z2, x2,b,z2, x2,b,z1, 1,0,0, alpha,minV,maxV,light);
    }

    private static void quad(VertexConsumer out, PoseStack.Pose pose,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3,
                             float nx, float ny, float nz, int alpha, float minV, float maxV, int light) {
        emitVertex(out, pose, x0, y0, z0, 0, 0, nx, ny, nz, alpha, minV, maxV, light);
        emitVertex(out, pose, x1, y1, z1, 0, 1, nx, ny, nz, alpha, minV, maxV, light);
        emitVertex(out, pose, x2, y2, z2, 1, 1, nx, ny, nz, alpha, minV, maxV, light);
        emitVertex(out, pose, x3, y3, z3, 1, 0, nx, ny, nz, alpha, minV, maxV, light);
    }

    private static void emitVertex(VertexConsumer out, PoseStack.Pose pose, float x, float y, float z,
                                   float u, float v, float nx, float ny, float nz,
                                   int alpha, float minV, float maxV, int light) {
        // Painted PNG bounds: X [0,16), Y [4,12). Its long axis follows local mold Z.
        float solidU = ny > 0.5f ? v : u, solidV = ny > 0.5f ? 0.25f + 0.5f * u : v;
        // Native block-local scale for molten textures; cold UVs remain independent.
        float moltenU = nx != 0 ? z : x;
        float moltenV = ny > 0.5f ? z : 1.0f - y;
        out.addVertex(pose.pose(), x, y, z)
                .setColor(255, 255, 255, alpha).setUv(moltenU, Mth.lerp(moltenV, minV, maxV))
                .setUv1(Math.round(solidU * 32767), Math.round(solidV * 32767)).setLight(light).setNormal(pose, nx, ny, nz);
    }
}
