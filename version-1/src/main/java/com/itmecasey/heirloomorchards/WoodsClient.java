package com.itmecasey.heirloomorchards;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.heirloomorchards.ModInfo;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.BoatModel;
import net.minecraft.client.model.ChestBoatModel;
import net.minecraft.client.renderer.blockentity.HangingSignRenderer;
import net.minecraft.client.renderer.blockentity.SignRenderer;
import net.minecraft.resources.ResourceLocation;

/** How the signs and boats are drawn. */
final class WoodsClient {
    private WoodsClient() {
    }

    static void register() {
        BarelyCoreClient.blockEntityRenderer(() -> Woods.SIGN.get(), SignRenderer::new);
        BarelyCoreClient.blockEntityRenderer(() -> Woods.HANGING_SIGN.get(), HangingSignRenderer::new);
        for (String set : Woods.SETS) {
            ModelLayerLocation boat = layer("boat/" + set);
            ModelLayerLocation chest = layer("chest_boat/" + set);
            BarelyCoreClient.modelLayer(boat, BoatModel::createBodyModel);
            BarelyCoreClient.modelLayer(chest, ChestBoatModel::createBodyModel);
            BarelyCoreClient.entityRenderer(() -> Woods.BOATS.get(set).get(), context -> new OrchardBoatRenderer<>(context, boat,
                    texture("boat/" + set), new BoatModel(context.bakeLayer(boat))));
            BarelyCoreClient.entityRenderer(() -> Woods.CHEST_BOATS.get(set).get(), context -> new OrchardBoatRenderer<>(context, chest,
                    texture("chest_boat/" + set), new ChestBoatModel(context.bakeLayer(chest))));
        }
    }

    private static ResourceLocation texture(String path) {
        return ResourceLocation.fromNamespaceAndPath(ModInfo.ID, "textures/entity/" + path + ".png");
    }

    private static ModelLayerLocation layer(String path) {
        return new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(ModInfo.ID, path), "main");
    }
}
