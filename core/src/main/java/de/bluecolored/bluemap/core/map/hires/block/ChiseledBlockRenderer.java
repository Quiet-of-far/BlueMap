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

import com.flowpowered.math.TrigMath;
import com.flowpowered.math.vector.Vector3f;
import com.flowpowered.math.vector.Vector3i;
import com.flowpowered.math.vector.Vector4f;
import de.bluecolored.bluemap.core.logger.Logger;
import de.bluecolored.bluemap.core.map.TextureGallery;
import de.bluecolored.bluemap.core.map.hires.RenderSettings;
import de.bluecolored.bluemap.core.map.hires.TileModel;
import de.bluecolored.bluemap.core.map.hires.TileModelView;
import de.bluecolored.bluemap.core.map.hires.block.color.BlockColorCalculator;
import de.bluecolored.bluemap.core.resources.ResourcePath;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.ResourcePack;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.blockstate.Variant;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.model.Element;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.model.Face;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.model.Model;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.texture.Texture;
import de.bluecolored.bluemap.core.util.Direction;
import de.bluecolored.bluemap.core.util.Key;
import de.bluecolored.bluemap.core.util.math.Color;
import de.bluecolored.bluemap.core.util.math.MatrixM4f;
import de.bluecolored.bluemap.core.util.math.VectorM3f;
import de.bluecolored.bluemap.core.world.BlockState;
import de.bluecolored.bluemap.core.world.LightData;
import de.bluecolored.bluemap.core.world.block.BlockNeighborhood;
import de.bluecolored.bluemap.core.world.block.ExtendedBlock;
import de.bluecolored.bluemap.core.world.mca.blockentity.ChiseledBlockData;
import de.bluecolored.bluemap.core.world.mca.blockentity.ChiseledBlockEntity;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Renders the dynamic 16^3 voxel model stored by Chisels & Bits. */
final class ChiseledBlockRenderer {

    private static final float BIT_SCALE = 1f / ChiseledBlockData.SIZE;

    private final ResourcePack resourcePack;
    private final TextureGallery textureGallery;
    private final RenderSettings renderSettings;
    private final BlockColorCalculator blockColorCalculator;
    private final ResourceModelRenderer missingRenderer;

    ChiseledBlockRenderer(ResourcePack resourcePack, TextureGallery textureGallery, RenderSettings renderSettings) {
        this.resourcePack = resourcePack;
        this.textureGallery = textureGallery;
        this.renderSettings = renderSettings;
        this.blockColorCalculator = resourcePack.createBlockColorCalculator();
        this.missingRenderer = new ResourceModelRenderer(resourcePack, textureGallery, renderSettings);
    }

    void render(BlockNeighborhood block, TileModelView model, Color blockColor) {
        if (!(block.getBlockEntity() instanceof ChiseledBlockEntity entity)) return;
        ChiseledBlockData data = entity.getChiseledData().orElse(null);
        if (data == null) {
            missingRenderer.render(block, new Variant(ResourcePack.MISSING_BLOCK_MODEL), model, blockColor);
            return;
        }

        blockColor.set(0f, 0f, 0f, 0f, false);
        TopColor topColor = new TopColor();
        Map<LayerKey, List<FaceLayer>> layerCache = new HashMap<>();
        EnumMap<Direction, int[][]> masks = buildMasks(block, data);
        for (Direction direction : Direction.values()) {
            if (renderSettings.isRenderTopOnly() && direction != Direction.UP) continue;
            renderMasks(block, data, direction, masks.get(direction), model, topColor, layerCache);
        }
        topColor.apply(blockColor);
    }

    private EnumMap<Direction, int[][]> buildMasks(BlockNeighborhood block, ChiseledBlockData data) {
        EnumMap<Direction, int[][]> masks = new EnumMap<>(Direction.class);
        for (Direction direction : Direction.values()) masks.put(direction, new int[17][256]);

        for (int x = 0; x < ChiseledBlockData.SIZE; x++) {
            for (int y = 0; y < ChiseledBlockData.SIZE; y++) {
                for (int z = 0; z < ChiseledBlockData.SIZE; z++) {
                    ChiseledBlockData.Material material = data.get(x, y, z);
                    if (material.isAir()) continue;
                    int maskValue = data.getPaletteIndex(x, y, z) + 1;

                    for (Direction direction : Direction.values()) {
                        if (!isFaceVisible(block, data, material, x, y, z, direction)) continue;
                        int plane = switch (direction) {
                            case WEST -> x;
                            case EAST -> x + 1;
                            case DOWN -> y;
                            case UP -> y + 1;
                            case NORTH -> z;
                            case SOUTH -> z + 1;
                        };
                        int a = switch (direction.getAxis()) {
                            case X -> z;
                            case Y, Z -> x;
                        };
                        int b = switch (direction.getAxis()) {
                            case X, Z -> y;
                            case Y -> z;
                        };
                        masks.get(direction)[plane][b * ChiseledBlockData.SIZE + a] = maskValue;
                    }
                }
            }
        }
        return masks;
    }

    private boolean isFaceVisible(BlockNeighborhood block, ChiseledBlockData data,
                                  ChiseledBlockData.Material material,
                                  int x, int y, int z, Direction direction) {
        Vector3i delta = direction.toVector();
        int nx = x + delta.getX(), ny = y + delta.getY(), nz = z + delta.getZ();
        if (inside(nx) && inside(ny) && inside(nz))
            return materialsSeparate(material, data.get(nx, ny, nz));

        ExtendedBlock neighborBlock = block.getNeighborBlock(delta.getX(), delta.getY(), delta.getZ());
        if (neighborBlock.getBlockEntity() instanceof ChiseledBlockEntity neighborEntity) {
            ChiseledBlockData neighborData = neighborEntity.getChiseledData().orElse(null);
            if (neighborData != null) {
                if (nx < 0) nx = ChiseledBlockData.SIZE - 1;
                else if (nx >= ChiseledBlockData.SIZE) nx = 0;
                if (ny < 0) ny = ChiseledBlockData.SIZE - 1;
                else if (ny >= ChiseledBlockData.SIZE) ny = 0;
                if (nz < 0) nz = ChiseledBlockData.SIZE - 1;
                else if (nz >= ChiseledBlockData.SIZE) nz = 0;
                return materialsSeparate(material, neighborData.get(nx, ny, nz));
            }
        }

        return !neighborBlock.getProperties().isCulling();
    }

    private boolean materialsSeparate(ChiseledBlockData.Material current, ChiseledBlockData.Material neighbor) {
        if (neighbor.isAir()) return true;
        if (current.equals(neighbor)) return false;
        return isOpaque(current.blockState()) != isOpaque(neighbor.blockState());
    }

    private boolean isOpaque(BlockState state) {
        return resourcePack.getBlockProperties(state).isCulling();
    }

    private void renderMasks(BlockNeighborhood block, ChiseledBlockData data, Direction direction,
                             int[][] planes, TileModelView target, TopColor topColor,
                             Map<LayerKey, List<FaceLayer>> layerCache) {
        for (int plane = 0; plane < planes.length; plane++) {
            int[] mask = planes[plane];
            for (Rectangle rectangle : mergeMask(mask)) {
                ChiseledBlockData.Material material = data.getPalette().get(rectangle.value - 1);
                renderRectangle(block, material, direction, plane,
                        rectangle.a, rectangle.b, rectangle.width, rectangle.height,
                        target, topColor, layerCache);
            }
        }
    }

    static List<Rectangle> mergeMask(int[] mask) {
        if (mask.length != ChiseledBlockData.SIZE * ChiseledBlockData.SIZE)
            throw new IllegalArgumentException("Expected a 16x16 Chisels & Bits face mask");

        List<Rectangle> rectangles = new ArrayList<>();
        for (int b = 0; b < ChiseledBlockData.SIZE; b++) {
            for (int a = 0; a < ChiseledBlockData.SIZE; ) {
                int value = mask[b * ChiseledBlockData.SIZE + a];
                if (value == 0) { a++; continue; }

                int width = 1;
                while (a + width < ChiseledBlockData.SIZE &&
                        mask[b * ChiseledBlockData.SIZE + a + width] == value) width++;

                int height = 1;
                heightLoop:
                while (b + height < ChiseledBlockData.SIZE) {
                    for (int i = 0; i < width; i++) {
                        if (mask[(b + height) * ChiseledBlockData.SIZE + a + i] != value)
                            break heightLoop;
                    }
                    height++;
                }

                for (int db = 0; db < height; db++)
                    for (int da = 0; da < width; da++)
                        mask[(b + db) * ChiseledBlockData.SIZE + a + da] = 0;

                rectangles.add(new Rectangle(value, a, b, width, height));
                a += width;
            }
        }
        return rectangles;
    }

    private void renderRectangle(BlockNeighborhood block, ChiseledBlockData.Material material,
                                 Direction direction, int plane, int a, int b, int width, int height,
                                 TileModelView target, TopColor topColor,
                                 Map<LayerKey, List<FaceLayer>> layerCache) {
        int[] light = faceLight(block, direction);
        if (block.isRemoveIfCave() &&
                (renderSettings.isCaveDetectionUsesBlockLight() ? Math.max(light[0], light[1]) : light[0]) == 0)
            return;

        float minA = a * BIT_SCALE, maxA = (a + width) * BIT_SCALE;
        float minB = b * BIT_SCALE, maxB = (b + height) * BIT_SCALE;
        float p = plane * BIT_SCALE;
        Vec[] corners = rectangleCorners(direction, p, minA, minB, maxA, maxB);

        LayerKey layerKey = new LayerKey(material, direction);
        List<FaceLayer> layers = layerCache.computeIfAbsent(layerKey,
                ignored -> resolveLayers(block, material, direction));
        for (FaceLayer layer : layers) {
            float[][] uv = new float[4][2];
            for (int i = 0; i < 4; i++) uv[i] = layer.uvAt(corners[i]);

            int start = target.add(2);
            TileModel model = target.getTileModel();
            setTriangle(model, start, corners[0], corners[1], corners[2], uv[0], uv[1], uv[2], layer, block, material, light);
            setTriangle(model, start + 1, corners[0], corners[2], corners[3], uv[0], uv[2], uv[3], layer, block, material, light);

            if (direction == Direction.UP)
                topColor.add(layer, material, block, width * height * BIT_SCALE * BIT_SCALE, light);
        }
    }

    private void setTriangle(TileModel model, int triangle, Vec p0, Vec p1, Vec p2,
                             float[] uv0, float[] uv1, float[] uv2, FaceLayer layer,
                             BlockNeighborhood block, ChiseledBlockData.Material material, int[] light) {
        model.setPositions(triangle, p0.x,p0.y,p0.z, p1.x,p1.y,p1.z, p2.x,p2.y,p2.z);
        model.setUvs(triangle, uv0[0],uv0[1], uv1[0],uv1[1], uv2[0],uv2[1]);
        model.setMaterialIndex(triangle, layer.materialId);

        if (layer.tinted) {
            Color tint = new Color();
            blockColorCalculator.getBlockColor(block, material.blockState(), tint);
            model.setColor(triangle, tint.r, tint.g, tint.b);
        } else {
            model.setColor(triangle, 1f, 1f, 1f);
        }

        model.setSunlight(triangle, light[0]);
        model.setBlocklight(triangle, Math.max(light[1], layer.lightEmission));
        model.setAOs(triangle, 1f, 1f, 1f);
    }

    private List<FaceLayer> resolveLayers(BlockNeighborhood block, ChiseledBlockData.Material material, Direction targetDirection) {
        BlockState state = material.blockState();
        if (material.hasVariant()) {
            Logger.global.noFloodWarning("chisels-and-bits-variant-" + state.getId().getFormatted(),
                    "Chisels & Bits material variant data is not supported; using its base block state: " + state.getId());
        }
        var stateResource = resourcePack.getBlockState(state);
        List<FaceLayer> result = new ArrayList<>();
        if (stateResource != null) {
            stateResource.forEach(state, block.getX(), block.getY(), block.getZ(), variant -> {
                Model model = variant.getModel().getResource(resourcePack.getModels()::get);
                if (model == null || model.getElements() == null) return;
                for (Element element : model.getElements()) {
                    if (element == null) continue;
                    for (var entry : element.getFaces().entrySet()) {
                        FaceLayer layer = createLayer(model, element, entry.getKey(), entry.getValue(), variant);
                        if (layer != null && layer.direction == targetDirection) result.add(layer);
                    }
                }
            });
        }

        if (result.isEmpty()) {
            Key texture = fallbackTexture(state);
            Logger.global.noFloodWarning("chisels-and-bits-material-" + state.getId().getFormatted(),
                    "No static face model could be resolved for Chisels & Bits material: " + state.getId());
            result.add(FaceLayer.fallback(targetDirection, new ResourcePath<>(texture), textureGallery));
        }
        return result;
    }

    private FaceLayer createLayer(Model model, Element element, Direction sourceDirection, Face face, Variant variant) {
        Vec[] source = elementCorners(element, sourceDirection, variant);
        Vec edge1 = source[1].minus(source[0]);
        Vec edge2 = source[3].minus(source[0]);
        Vec normal = edge1.cross(edge2);
        if (normal.lengthSquared() < 1e-8f) return null;
        Direction direction = closestDirection(normal);

        ResourcePath<Texture> texture = face.getTexture().getTexturePath(model.getTextures()::get);
        int materialId = textureGallery.get(texture);
        float[][] uv = faceUvs(face, sourceDirection, variant);
        return new FaceLayer(direction, source[0], edge1, edge2, uv[0], uv[1], uv[3],
                texture, materialId, face.getTintindex() >= 0, element.getLightEmission());
    }

    private Vec[] elementCorners(Element element, Direction direction, Variant variant) {
        Vector3f from = element.getFrom(), to = element.getTo();
        float minX=from.getX(), minY=from.getY(), minZ=from.getZ();
        float maxX=to.getX(), maxY=to.getY(), maxZ=to.getZ();
        Vec[] corners = switch (direction) {
            case DOWN -> new Vec[]{new Vec(minX,minY,minZ),new Vec(maxX,minY,minZ),new Vec(maxX,minY,maxZ),new Vec(minX,minY,maxZ)};
            case UP -> new Vec[]{new Vec(minX,maxY,maxZ),new Vec(maxX,maxY,maxZ),new Vec(maxX,maxY,minZ),new Vec(minX,maxY,minZ)};
            case NORTH -> new Vec[]{new Vec(maxX,minY,minZ),new Vec(minX,minY,minZ),new Vec(minX,maxY,minZ),new Vec(maxX,maxY,minZ)};
            case SOUTH -> new Vec[]{new Vec(minX,minY,maxZ),new Vec(maxX,minY,maxZ),new Vec(maxX,maxY,maxZ),new Vec(minX,maxY,maxZ)};
            case WEST -> new Vec[]{new Vec(minX,minY,minZ),new Vec(minX,minY,maxZ),new Vec(minX,maxY,maxZ),new Vec(minX,maxY,minZ)};
            case EAST -> new Vec[]{new Vec(maxX,minY,maxZ),new Vec(maxX,minY,minZ),new Vec(maxX,maxY,minZ),new Vec(maxX,maxY,maxZ)};
        };
        MatrixM4f elementTransform = new MatrixM4f().copy(element.getRotation().getMatrix()).scale(1f/16f,1f/16f,1f/16f);
        for (Vec corner : corners) {
            corner.transform(elementTransform);
            if (variant.isTransformed()) corner.transform(variant.getTransformMatrix());
        }
        return corners;
    }

    private float[][] faceUvs(Face face, Direction direction, Variant variant) {
        Vector4f raw = face.getUv();
        float minU=raw.getX()/16f, minV=raw.getY()/16f, maxU=raw.getZ()/16f, maxV=raw.getW()/16f;
        float[][] base = {{minU,maxV},{maxU,maxV},{maxU,minV},{minU,minV}};
        float[][] uv = new float[4][2];
        int rotation = Math.floorMod(Math.floorDiv(face.getRotation(), 90), 4);
        for (int i=0;i<4;i++) uv[i] = base[(rotation+i)%4].clone();

        if (variant.isUvlock() && variant.isTransformed()) {
            float angle = uvLockRotation(direction, variant);
            float cos = TrigMath.cos(angle), sin = TrigMath.sin(angle);
            for (float[] point : uv) {
                float x=point[0]-0.5f, y=point[1]-0.5f;
                point[0] = x*cos-y*sin+0.5f;
                point[1] = x*sin+y*cos+0.5f;
            }
        }
        return uv;
    }

    private float uvLockRotation(Direction direction, Variant variant) {
        VectorM3f normal = new VectorM3f(0,0,0).set(direction.toVector()).rotateAndScale(variant.getTransformMatrix());
        VectorM3f up = new VectorM3f(0,0,0).set(direction.getLocalUp().toVector()).rotateAndScale(variant.getTransformMatrix());
        VectorM3f worldUp = new VectorM3f(0,1,0);
        float dot = worldUp.dot(normal);
        VectorM3f projected = new VectorM3f(-normal.x*dot, 1f-normal.y*dot, -normal.z*dot);
        if (projected.lengthSquared() < 0.01) {
            Direction upDown = normal.y > 0 ? Direction.UP : Direction.DOWN;
            projected.set(upDown.getLocalUp().toVector());
        } else projected.normalize();
        dot = up.dot(projected);
        VectorM3f cross = new VectorM3f(up.x,up.y,up.z).cross(projected);
        return (float) TrigMath.atan2(cross.dot(normal), dot);
    }

    private int[] faceLight(BlockNeighborhood block, Direction direction) {
        Vector3i delta = direction.toVector();
        LightData current = block.getLightData();
        LightData neighbor = block.getNeighborBlock(delta.getX(), delta.getY(), delta.getZ()).getLightData();
        return new int[]{Math.max(current.getSkyLight(), neighbor.getSkyLight()),
                Math.max(current.getBlockLight(), neighbor.getBlockLight())};
    }

    private Key fallbackTexture(BlockState state) {
        String id = state.getId().getFormatted();
        if (id.equals("minecraft:water") || id.equals("minecraft:bubble_column")) return Key.minecraft("block/water_still");
        if (id.equals("minecraft:lava")) return Key.minecraft("block/lava_still");
        return ResourcePack.MISSING_TEXTURE;
    }

    private static boolean inside(int value) { return value >= 0 && value < ChiseledBlockData.SIZE; }

    private static Direction closestDirection(Vec normal) {
        float ax=Math.abs(normal.x), ay=Math.abs(normal.y), az=Math.abs(normal.z);
        if (ay >= ax && ay >= az) return normal.y >= 0 ? Direction.UP : Direction.DOWN;
        if (ax >= az) return normal.x >= 0 ? Direction.EAST : Direction.WEST;
        return normal.z >= 0 ? Direction.SOUTH : Direction.NORTH;
    }

    static Vec[] rectangleCorners(Direction direction, float plane, float minA, float minB, float maxA, float maxB) {
        return switch (direction) {
            case DOWN -> new Vec[]{new Vec(minA,plane,minB),new Vec(maxA,plane,minB),new Vec(maxA,plane,maxB),new Vec(minA,plane,maxB)};
            case UP -> new Vec[]{new Vec(minA,plane,maxB),new Vec(maxA,plane,maxB),new Vec(maxA,plane,minB),new Vec(minA,plane,minB)};
            case NORTH -> new Vec[]{new Vec(maxA,minB,plane),new Vec(minA,minB,plane),new Vec(minA,maxB,plane),new Vec(maxA,maxB,plane)};
            case SOUTH -> new Vec[]{new Vec(minA,minB,plane),new Vec(maxA,minB,plane),new Vec(maxA,maxB,plane),new Vec(minA,maxB,plane)};
            case WEST -> new Vec[]{new Vec(plane,minB,minA),new Vec(plane,minB,maxA),new Vec(plane,maxB,maxA),new Vec(plane,maxB,minA)};
            case EAST -> new Vec[]{new Vec(plane,minB,maxA),new Vec(plane,minB,minA),new Vec(plane,maxB,minA),new Vec(plane,maxB,maxA)};
        };
    }

    static final class Vec {
        float x,y,z;
        Vec(float x,float y,float z){this.x=x;this.y=y;this.z=z;}
        Vec minus(Vec other){return new Vec(x-other.x,y-other.y,z-other.z);}
        Vec cross(Vec other){return new Vec(y*other.z-z*other.y,z*other.x-x*other.z,x*other.y-y*other.x);}
        float dot(Vec other){return x*other.x+y*other.y+z*other.z;}
        float lengthSquared(){return dot(this);}
        void transform(MatrixM4f matrix){
            float nx=matrix.m00*x+matrix.m01*y+matrix.m02*z+matrix.m03;
            float ny=matrix.m10*x+matrix.m11*y+matrix.m12*z+matrix.m13;
            float nz=matrix.m20*x+matrix.m21*y+matrix.m22*z+matrix.m23;
            x=nx;y=ny;z=nz;
        }
    }

    private static final class FaceLayer {
        final Direction direction;
        final Vec origin, edge1, edge2;
        final float[] uv0, uv1, uv3;
        final ResourcePath<Texture> texture;
        final int materialId;
        final boolean tinted;
        final int lightEmission;

        private FaceLayer(Direction direction, Vec origin, Vec edge1, Vec edge2,
                          float[] uv0, float[] uv1, float[] uv3,
                          ResourcePath<Texture> texture, int materialId, boolean tinted, int lightEmission) {
            this.direction=direction; this.origin=origin; this.edge1=edge1; this.edge2=edge2;
            this.uv0=uv0; this.uv1=uv1; this.uv3=uv3; this.texture=texture;
            this.materialId=materialId; this.tinted=tinted; this.lightEmission=lightEmission;
        }

        static FaceLayer fallback(Direction direction, ResourcePath<Texture> texture, TextureGallery gallery) {
            Vec[] basis = rectangleCorners(direction, direction == Direction.UP || direction == Direction.SOUTH || direction == Direction.EAST ? 1f : 0f,
                    0f,0f,1f,1f);
            return new FaceLayer(direction,basis[0],basis[1].minus(basis[0]),basis[3].minus(basis[0]),
                    new float[]{0,1},new float[]{1,1},new float[]{0,0},texture,gallery.get(texture),false,0);
        }

        float[] uvAt(Vec point) {
            Vec relative=point.minus(origin);
            float s=edge1.lengthSquared()<1e-8f?0:relative.dot(edge1)/edge1.lengthSquared();
            float t=edge2.lengthSquared()<1e-8f?0:relative.dot(edge2)/edge2.lengthSquared();
            return new float[]{uv0[0]+s*(uv1[0]-uv0[0])+t*(uv3[0]-uv0[0]),
                    uv0[1]+s*(uv1[1]-uv0[1])+t*(uv3[1]-uv0[1])};
        }
    }

    private record LayerKey(ChiseledBlockData.Material material, Direction direction) {}

    record Rectangle(int value, int a, int b, int width, int height) {}

    private final class TopColor {
        float r,g,b,a;
        void add(FaceLayer layer, ChiseledBlockData.Material material, BlockNeighborhood block, float area, int[] light) {
            Texture texture = layer.texture == null ? null : layer.texture.getResource(resourcePack.getTextures()::get);
            if (texture == null) texture = Texture.MISSING;
            Color color = new Color().set(texture.getColorStraight());
            if (layer.tinted) color.multiply(blockColorCalculator.getBlockColor(block, material.blockState(), new Color()));
            float illumination=(1-renderSettings.getAmbientLight())*Math.max(light[0],Math.max(light[1],layer.lightEmission))/15f+renderSettings.getAmbientLight();
            float alpha=color.a*area;
            r+=color.r*illumination*alpha; g+=color.g*illumination*alpha; b+=color.b*illumination*alpha; a+=alpha;
        }
        void apply(Color target) {
            float alpha=Math.min(1f,a);
            if (a<=0) target.set(0,0,0,0,false);
            else target.set(r/a,g/a,b/a,alpha,false);
        }
    }
}
