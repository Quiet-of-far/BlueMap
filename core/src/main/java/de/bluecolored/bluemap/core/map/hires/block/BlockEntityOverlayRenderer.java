/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 *
 * Copyright (c) Blue (Lukas Rieger) <https://bluecolored.de>
 * Copyright (c) contributors
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */
package de.bluecolored.bluemap.core.map.hires.block;

import de.bluecolored.bluemap.core.logger.Logger;
import de.bluecolored.bluemap.core.map.TextureGallery;
import de.bluecolored.bluemap.core.map.hires.TileModelView;
import de.bluecolored.bluemap.core.map.hires.entity.special.SpecialEntityRenderUtil;
import de.bluecolored.bluemap.core.map.hires.entity.special.PlayerSkinResolver;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.ResourcePack;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.font.MinecraftFont;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.texture.Texture;
import de.bluecolored.bluemap.core.util.Key;
import de.bluecolored.bluemap.core.world.BlockEntity;
import de.bluecolored.bluemap.core.world.block.BlockNeighborhood;
import de.bluecolored.bluemap.core.world.mca.blockentity.BannerBlockEntity;
import de.bluecolored.bluemap.core.world.mca.blockentity.SignBlockEntity;
import de.bluecolored.bluemap.core.world.mca.blockentity.SkullBlockEntity;

import java.awt.image.BufferedImage;
import java.util.Map;

final class BlockEntityOverlayRenderer {
    private static final String[] DYE_NAMES = {
            "white","orange","magenta","light_blue","yellow","lime","pink","gray",
            "light_gray","cyan","purple","blue","brown","green","red","black"
    };
    private static final int[] DYE_COLORS = {
            0xF9FFFE,0xF9801D,0xC74EBD,0x3AB3DA,0xFED83D,0x80C71F,0xF38BAA,0x474F52,
            0x9D9D97,0x169C9C,0x8932B8,0x3C44AA,0x835432,0x5E7C16,0xB02E26,0x1D1D21
    };
    private static final Map<String, String> LEGACY_PATTERNS = Map.ofEntries(
            Map.entry("bs","stripe_bottom"), Map.entry("ts","stripe_top"), Map.entry("ls","stripe_left"),
            Map.entry("rs","stripe_right"), Map.entry("cs","stripe_center"), Map.entry("ms","stripe_middle"),
            Map.entry("drs","stripe_downright"), Map.entry("dls","stripe_downleft"), Map.entry("ss","small_stripes"),
            Map.entry("cr","cross"), Map.entry("sc","straight_cross"), Map.entry("ld","diagonal_left"),
            Map.entry("rud","diagonal_up_right"), Map.entry("lud","diagonal_up_left"), Map.entry("rd","diagonal_right"),
            Map.entry("vh","half_vertical"), Map.entry("vhr","half_vertical_right"), Map.entry("hh","half_horizontal"),
            Map.entry("hhb","half_horizontal_bottom"), Map.entry("bl","square_bottom_left"),
            Map.entry("br","square_bottom_right"), Map.entry("tl","square_top_left"), Map.entry("tr","square_top_right"),
            Map.entry("bt","triangle_bottom"), Map.entry("tt","triangle_top"), Map.entry("bts","triangles_bottom"),
            Map.entry("tts","triangles_top"), Map.entry("mc","circle"), Map.entry("mr","rhombus"),
            Map.entry("bo","border"), Map.entry("cbo","curly_border"), Map.entry("bri","bricks"),
            Map.entry("gra","gradient"), Map.entry("gru","gradient_up"), Map.entry("cre","creeper"),
            Map.entry("sku","skull"), Map.entry("flo","flower"), Map.entry("moj","mojang"), Map.entry("glb","globe"),
            Map.entry("pig","piglin"), Map.entry("flw","flow"), Map.entry("gus","guster")
    );

    private final ResourcePack resourcePack;
    private final TextureGallery textureGallery;
    private final PlayerSkinResolver playerSkinResolver;
    private final MinecraftFont font;

    BlockEntityOverlayRenderer(ResourcePack resourcePack, TextureGallery textureGallery) {
        this.resourcePack = resourcePack;
        this.textureGallery = textureGallery;
        this.playerSkinResolver = new PlayerSkinResolver(textureGallery);
        this.font = resourcePack.getFonts().getDefault();
    }

    int playerSkinMaterial(BlockNeighborhood block) {
        if (!block.getBlockState().getId().getValue().contains("player_")) return -1;
        if (!(block.getBlockEntity() instanceof SkullBlockEntity skull)) return -1;
        return playerSkinResolver.material(skull.getEffectiveProfile());
    }

    void render(BlockNeighborhood block, TileModelView model) {
        String blockName = block.getBlockState().getId().getValue();
        if (blockName.contains("sign")) {
            BlockEntity blockEntity = block.getBlockEntity();
            if (blockEntity instanceof SignBlockEntity sign) renderSign(block, sign, model);
            return;
        }

        if (blockName.equals("enchanting_table")) renderEnchantingBook(block, model);
    }

    int bannerMaterial(BlockNeighborhood block) {
        if (!(block.getBlockEntity() instanceof BannerBlockEntity banner) || banner.getPatterns().isEmpty())
            return -1;
        try {
            String blockName = block.getBlockState().getId().getValue();
            BufferedImage image = createBannerTexture(dyeColor(bannerBaseName(blockName)));
            for (BannerBlockEntity.Pattern pattern : banner.getPatterns())
                applyPattern(image, pattern);
            return SpecialEntityRenderUtil.registerTexture(textureGallery, "banner", image);
        } catch (Exception exception) {
            Logger.global.noFloodWarning("banner-texture-" + block.getX() + "-" + block.getY() + "-" + block.getZ(),
                    "Failed to compose banner texture at " + block.getX() + "," + block.getY() + "," + block.getZ() + ": " + exception);
            return -1;
        }
    }

    private void renderSign(BlockNeighborhood block, SignBlockEntity sign, TileModelView model) {
        String blockName = block.getBlockState().getId().getValue();
        boolean wall = blockName.contains("wall_");
        boolean hanging = blockName.contains("hanging_sign");
        float minX = hanging ? 1f / 16f : 0.01f;
        float maxX = hanging ? 15f / 16f : 0.99f;
        float minY = hanging ? 0f : wall ? 4.333f / 16f : 9.333f / 16f;
        float maxY = hanging ? 10f / 16f : wall ? 12.333f / 16f : 17.333f / 16f;
        float minZ = hanging ? 7f / 16f : wall ? 0.25f / 16f : 7.25f / 16f;
        float maxZ = hanging ? 9f / 16f : wall ? 1.75f / 16f : 8.75f / 16f;
        int[] lights = decorationLight(block);
        try {
            SignBlockEntity.TextData front = sign.getFrontText();
            if (front != null) {
                BufferedImage image = signTexture(front);
                int material = SpecialEntityRenderUtil.registerTexture(textureGallery, "sign", image);
                SpecialEntityRenderUtil.addQuad(model, material, minX,minY,maxX,maxY,
                        maxZ + 0.002f, lights[0],
                        front.isHasGlowingText() ? 15 : lights[1],false);
            }
            SignBlockEntity.TextData back = sign.getBackText();
            if (back != null) {
                BufferedImage image = signTexture(back);
                int material = SpecialEntityRenderUtil.registerTexture(textureGallery, "sign", image);
                SpecialEntityRenderUtil.addQuad(model, material, minX,minY,maxX,maxY,
                        minZ - 0.002f, lights[0],
                        back.isHasGlowingText() ? 15 : lights[1],true);
            }
        } catch (Exception ignored) {}
    }

    /**
     * Renders the non-persistent enchanting-table book animation at a stable,
     * open pose. The overlay is authored in block-local coordinates, so the
     * surrounding block renderer can apply its variant transform exactly once.
     */
    private void renderEnchantingBook(BlockNeighborhood block, TileModelView model) {
        Key texture = Key.minecraft("entity/enchanting_table_book");
        if (textureGallery.hasSource() && !textureGallery.contains(texture)) {
            Logger.global.noFloodWarning("missing-enchanting-table-book-texture",
                    "Skipping enchanting-table book because texture 'minecraft:entity/enchanting_table_book' is missing.");
            return;
        }

        int material = textureGallery.get(texture);
        int[] lights = decorationLight(block);
        addEnchantingBook(model, material, lights[0], lights[1]);
    }

    static void addEnchantingBook(TileModelView model, int material, int skyLight, int blockLight) {
        int start = model.getTileModel().size();

        // Covers, page blocks and the centre seam. A small real thickness is
        // intentional: it preserves the silhouette under FrontSide culling
        // while remaining visually equivalent to vanilla's near-zero lids.
        int leftStart = model.getTileModel().size();
        SpecialEntityRenderUtil.addBox(model.initialize(), material,
                -0.39f, -0.018f, -0.31f, 0f, 0f, 0.31f, skyLight, blockLight);
        model.initialize(leftStart).rotate(-9f, 0f, 0f, 1f);

        int rightStart = model.getTileModel().size();
        SpecialEntityRenderUtil.addBox(model.initialize(), material,
                0f, -0.018f, -0.31f, 0.39f, 0f, 0.31f, skyLight, blockLight);
        model.initialize(rightStart).rotate(9f, 0f, 0f, 1f);

        int leftPagesStart = model.getTileModel().size();
        SpecialEntityRenderUtil.addBox(model.initialize(), material,
                -0.34f, 0f, -0.27f, -0.015f, 0.055f, 0.27f, skyLight, blockLight);
        model.initialize(leftPagesStart).rotate(-9f, 0f, 0f, 1f);

        int rightPagesStart = model.getTileModel().size();
        SpecialEntityRenderUtil.addBox(model.initialize(), material,
                0.015f, 0f, -0.27f, 0.34f, 0.055f, 0.27f, skyLight, blockLight);
        model.initialize(rightPagesStart).rotate(9f, 0f, 0f, 1f);

        SpecialEntityRenderUtil.addBox(model.initialize(), material,
                -0.025f, -0.025f, -0.31f, 0.025f, 0.045f, 0.31f, skyLight, blockLight);

        // Vanilla floats the book above the table. Its transient yaw and page
        // animation are not serialized, so use a deterministic diagonal pose.
        model.initialize(start).rotate(-22.5f, 0f, 1f, 0f).translate(0.5f, 1.12f, 0.5f);
    }

    private BufferedImage signTexture(SignBlockEntity.TextData data) {
        int rgb = dyeColor(data.getColor());
        int foreground = 0xff000000 | rgb;
        return SpecialEntityRenderUtil.renderSignText(font, data.getMessages(), foreground, 0x00000000,
                data.isHasGlowingText(), 0);
    }

    private BufferedImage createBannerTexture(int color) throws Exception {
        Texture baseTexture = resourcePack.getTextures().get(Key.minecraft("entity/banner_base"));
        if (baseTexture == null)
            baseTexture = resourcePack.getTextures().get(Key.minecraft("entity/banner/base"));
        BufferedImage base = baseTexture == null ? null : baseTexture.getTextureImage();
        BufferedImage image = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int source = base == null ? 0xffffffff : base.getRGB(
                        x * base.getWidth() / image.getWidth(), y * base.getHeight() / image.getHeight());
                int alpha = source >>> 24;
                int luminance = ((source >> 16) & 0xff) + ((source >> 8) & 0xff) + (source & 0xff);
                luminance /= 3;
                int r = ((color >> 16) & 0xff) * luminance / 255;
                int g = ((color >> 8) & 0xff) * luminance / 255;
                int b = (color & 0xff) * luminance / 255;
                image.setRGB(x, y, alpha << 24 | r << 16 | g << 8 | b);
            }
        }
        return image;
    }

    private void applyPattern(BufferedImage target, BannerBlockEntity.Pattern pattern) throws Exception {
        Key asset = patternAsset(pattern.getPattern());
        Texture maskTexture = resourcePack.getTextures().get(new Key(asset.getNamespace(), "entity/banner/" + asset.getValue()));
        if (maskTexture == null) {
            Logger.global.noFloodWarning("missing-banner-pattern-" + asset.getFormatted(),
                    "Missing banner-pattern texture: " + asset);
            return;
        }
        BufferedImage mask = maskTexture.getTextureImage();
        int color = dyeColor(pattern.getColor());
        for (int y = 0; y < target.getHeight(); y++) {
            for (int x = 0; x < target.getWidth(); x++) {
                int source = mask.getRGB(x * mask.getWidth() / target.getWidth(), y * mask.getHeight() / target.getHeight());
                int alpha = source >>> 24;
                if (alpha == 0) continue;
                int old = target.getRGB(x, y);
                float a = alpha / 255f;
                int r = Math.round(((color >> 16) & 0xff) * a + ((old >> 16) & 0xff) * (1f - a));
                int g = Math.round(((color >> 8) & 0xff) * a + ((old >> 8) & 0xff) * (1f - a));
                int b = Math.round((color & 0xff) * a + (old & 0xff) * (1f - a));
                target.setRGB(x, y, 0xff000000 | r << 16 | g << 8 | b);
            }
        }
    }

    static Key patternAsset(Object value) {
        if (value instanceof Key key) return key;
        if (value instanceof Map<?, ?> map) {
            Object asset = map.get("asset_id");
            if (asset != null) value = asset;
        }
        String id = String.valueOf(value);
        Key key = Key.parse(id);
        return new Key(key.getNamespace(), LEGACY_PATTERNS.getOrDefault(key.getValue(), key.getValue()));
    }

    private static int[] decorationLight(BlockNeighborhood block) {
        int sky = block.getSunLightLevel();
        int light = block.getBlockLightLevel();
        int[][] offsets = {{1,0},{-1,0},{0,1},{0,-1}};
        for (int[] offset : offsets) {
            var neighbor = block.getNeighborBlock(offset[0], 0, offset[1]);
            sky = Math.max(sky, neighbor.getSunLightLevel());
            light = Math.max(light, neighbor.getBlockLightLevel());
        }
        return new int[]{sky, light};
    }

    private static int dyeColor(Object value) {
        if (value instanceof Number number) {
            int index = number.intValue();
            return DYE_COLORS[Math.max(0, Math.min(DYE_COLORS.length - 1, index))];
        }
        return dyeColor(String.valueOf(value));
    }

    private static int dyeColor(String name) {
        for (int i = 0; i < DYE_NAMES.length; i++) if (DYE_NAMES[i].equals(name)) return DYE_COLORS[i];
        return DYE_COLORS[15];
    }

    static String bannerBaseName(String blockName) {
        if (blockName.endsWith("_wall_banner"))
            return blockName.substring(0, blockName.length() - "_wall_banner".length());
        if (blockName.endsWith("_banner"))
            return blockName.substring(0, blockName.length() - "_banner".length());
        return blockName;
    }
}
