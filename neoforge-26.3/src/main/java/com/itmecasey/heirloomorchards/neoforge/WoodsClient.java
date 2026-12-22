package com.itmecasey.heirloomorchards.neoforge;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.heirloomorchards.ModInfo;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.object.boat.BoatModel;
import net.minecraft.client.renderer.blockentity.HangingSignRenderer;
import net.minecraft.client.renderer.blockentity.StandingSignRenderer;
import net.minecraft.client.renderer.entity.BoatRenderer;
import net.minecraft.resources.Identifier;

/** How the signs and boats are drawn. */
final class WoodsClient {
    private WoodsClient() {
    }

    static void register() {
        BarelyCoreClient.blockEntityRenderer(() -> Woods.SIGN.get(), StandingSignRenderer::new);
        BarelyCoreClient.blockEntityRenderer(() -> Woods.HANGING_SIGN.get(), HangingSignRenderer::new);
        for (String set : Woods.SETS) {
            ModelLayerLocation boat = layer("boat/" + set);
            ModelLayerLocation chest = layer("chest_boat/" + set);
            BarelyCoreClient.modelLayer(boat, BoatModel::createBoatModel);
            BarelyCoreClient.modelLayer(chest, BoatModel::createChestBoatModel);
            BarelyCoreClient.entityRenderer(() -> Woods.BOATS.get(set).get(), context -> new BoatRenderer(context, boat));
            BarelyCoreClient.entityRenderer(() -> Woods.CHEST_BOATS.get(set).get(), context -> new BoatRenderer(context, chest));
        }
    }

    private static ModelLayerLocation layer(String path) {
        return new ModelLayerLocation(Identifier.fromNamespaceAndPath(ModInfo.ID, path), "main");
    }
}
