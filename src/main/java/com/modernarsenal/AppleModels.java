package com.modernarsenal;

import com.google.common.collect.ImmutableMap;
import javax.vecmath.Matrix4f;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.renderer.block.model.ItemTransformVec3f;
import net.minecraft.client.renderer.block.model.ModelBakery;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.PerspectiveMapWrapper;
import net.minecraftforge.client.model.obj.OBJLoader;
import net.minecraftforge.common.model.TRSRTransformation;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import org.apache.commons.lang3.tuple.Pair;
import org.lwjgl.util.vector.Vector3f;

@Mod.EventBusSubscriber(modid = Arsenal.ID, value = Side.CLIENT)
public final class AppleModels {
    private static final ModelResourceLocation ICON = new ModelResourceLocation(Arsenal.id("pink_apple"), "inventory");
    private static final ModelResourceLocation MESH = new ModelResourceLocation(Arsenal.id("pink_apple.obj"), "inventory");

    @SubscribeEvent public static void register(ModelRegistryEvent event) {
        OBJLoader.INSTANCE.addDomain(Arsenal.ID);
        net.minecraftforge.client.model.ModelLoader.setCustomModelResourceLocation(Arsenal.PINK_APPLE, 0, ICON);
        ModelBakery.registerItemVariants(Arsenal.PINK_APPLE, ICON, MESH);
    }

    @SubscribeEvent public static void bake(ModelBakeEvent event) {
        IBakedModel icon = event.getModelRegistry().getObject(ICON);
        IBakedModel mesh = event.getModelRegistry().getObject(MESH);
        IBakedModel missing = event.getModelRegistry().getObject(new ModelResourceLocation("minecraft:missingno", "inventory"));
        if (icon == null || mesh == null || mesh == missing) return;
        ImmutableMap<TransformType, TRSRTransformation> transforms = ImmutableMap.of(
                TransformType.FIRST_PERSON_RIGHT_HAND, transform(12, -24, 8, .83f, 0),
                TransformType.FIRST_PERSON_LEFT_HAND, transform(12, 24, -8, .83f, 0),
                TransformType.THIRD_PERSON_RIGHT_HAND, transform(0, -20, 0, .66f, .08f),
                TransformType.THIRD_PERSON_LEFT_HAND, transform(0, 20, 0, .66f, .08f),
                TransformType.GROUND, transform(0, 0, 0, .66f, .11f));
        event.getModelRegistry().putObject(ICON, new PerspectiveMapWrapper(mesh, transforms) {
            @Override public Pair<? extends IBakedModel, Matrix4f> handlePerspective(TransformType view) {
                return view == TransformType.GUI ? icon.handlePerspective(view) : super.handlePerspective(view);
            }
        });
    }

    private static TRSRTransformation transform(float x, float y, float z, float size, float height) {
        return TRSRTransformation.blockCenterToCorner(TRSRTransformation.from(new ItemTransformVec3f(
                new Vector3f(x, y, z), new Vector3f(0, height, 0), new Vector3f(size, size, size))));
    }
}
