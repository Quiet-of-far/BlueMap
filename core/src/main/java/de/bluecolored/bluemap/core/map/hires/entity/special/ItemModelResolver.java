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
package de.bluecolored.bluemap.core.map.hires.entity.special;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.bluecolored.bluemap.core.resources.ResourcePath;
import de.bluecolored.bluemap.core.logger.Logger;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.ResourcePack;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.model.Model;
import de.bluecolored.bluemap.core.util.Key;
import de.bluecolored.bluemap.core.world.mca.entity.ItemStackData;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Resolves the 1.21.4+ item-definition indirection to static resource models. */
final class ItemModelResolver {
    record ResolvedModel(ResourcePath<Model> path, JsonArray tints, JsonObject special) {
        ResolvedModel(ResourcePath<Model> path, JsonArray tints) { this(path, tints, null); }
    }

    private final ResourcePack resourcePack;

    ItemModelResolver(ResourcePack resourcePack) {
        this.resourcePack = resourcePack;
    }

    List<ResourcePath<Model>> resolve(ItemStackData item) {
        return resolveDetailed(item, "fixed").stream().map(ResolvedModel::path).toList();
    }

    List<ResolvedModel> resolveDetailed(ItemStackData item) {
        return resolveDetailed(item, "fixed");
    }

    List<ResolvedModel> resolveDetailed(ItemStackData item, String displayContext) {
        JsonObject definition = resourcePack.getItemDefinitions().get(item.getId());
        List<ResolvedModel> result = new ArrayList<>();
        if (definition != null && definition.has("model"))
            resolveNode(definition.get("model"), item, displayContext, result, 0);

        if (result.isEmpty()) {
            ResourcePath<Model> legacy = new ResourcePath<>(item.getId().getNamespace(), "item/" + item.getId().getValue());
            if (resourcePack.getModels().get(legacy) != null) result.add(new ResolvedModel(legacy, new JsonArray()));
        }
        return result;
    }

    private void resolveNode(JsonElement element, ItemStackData item, String displayContext,
                             List<ResolvedModel> result, int depth) {
        if (element == null || !element.isJsonObject() || depth > 24) return;
        JsonObject node = element.getAsJsonObject();
        String type = string(node, "type", "minecraft:model");
        int colon = type.indexOf(':');
        if (colon >= 0) type = type.substring(colon + 1);

        switch (type) {
            case "model" -> {
                String model = string(node, "model", null);
                if (model != null) {
                    JsonArray tints = array(node, "tints");
                    result.add(new ResolvedModel(new ResourcePath<>(model), tints == null ? new JsonArray() : tints));
                }
            }
            case "composite" -> {
                JsonArray models = array(node, "models");
                if (models != null) models.forEach(child -> resolveNode(child, item, displayContext, result, depth + 1));
            }
            case "condition" -> resolveNode(node.get(condition(node, item) ? "on_true" : "on_false"),
                    item, displayContext, result, depth + 1);
            case "select" -> {
                JsonElement selected = selectCase(node, item, displayContext);
                resolveNode(selected != null ? selected : node.get("fallback"), item, displayContext, result, depth + 1);
            }
            case "range_dispatch" -> {
                JsonElement selected = rangeCase(node, item);
                resolveNode(selected != null ? selected : node.get("fallback"), item, displayContext, result, depth + 1);
            }
            case "special" -> {
                String base = string(node, "base", null);
                JsonObject special = node.has("model") && node.get("model").isJsonObject() ?
                        node.getAsJsonObject("model") : new JsonObject();
                if (base != null) result.add(new ResolvedModel(new ResourcePath<>(base), new JsonArray(), special));
            }
            case "empty", "bundle/selected_item" -> { }
            default -> {
                Logger.global.noFloodWarning("unknown-static-item-node-" + type,
                        "Unknown static item-model node '" + type + "'; attempting its fallback");
                resolveNode(node.get("fallback"), item, displayContext, result, depth + 1);
            }
        }
    }

    private static boolean condition(JsonObject node, ItemStackData item) {
        String property = string(node, "property", "");
        return switch (shortName(property)) {
            case "using_item", "fishing_rod/cast", "bundle/has_selected_item" -> false;
            case "broken" -> numericComponent(item, "minecraft:damage") >=
                    numericComponent(item, "minecraft:max_damage") && numericComponent(item, "minecraft:max_damage") > 0;
            case "has_component" -> component(item, string(node, "component", "")) != null;
            default -> {
                Object value = component(item, string(node, "component", property));
                yield value instanceof Boolean bool ? bool : value != null;
            }
        };
    }

    private static JsonElement selectCase(JsonObject node, ItemStackData item, String displayContext) {
        String property = string(node, "property", "");
        Object value = switch (shortName(property)) {
            case "display_context" -> displayContext;
            case "trim_material" -> nested(component(item, "minecraft:trim"), "material");
            case "charge_type" -> chargeType(component(item, "minecraft:charged_projectiles"));
            case "block_state" -> nested(component(item, "minecraft:block_state"), string(node, "block_state_property", ""));
            case "local_time", "context_dimension" -> null;
            default -> component(item, string(node, "component", property));
        };
        if (value == null) return null;
        JsonArray cases = array(node, "cases");
        if (cases == null) return null;
        String actual = String.valueOf(value);
        for (JsonElement element : cases) {
            if (!element.isJsonObject()) continue;
            JsonObject candidate = element.getAsJsonObject();
            JsonElement when = candidate.get("when");
            if (when != null && matches(when, actual)) return candidate.get("model");
        }
        return null;
    }

    private static boolean matches(JsonElement when, String actual) {
        if (when.isJsonArray()) {
            for (JsonElement value : when.getAsJsonArray()) if (matches(value, actual)) return true;
            return false;
        }
        return when.isJsonPrimitive() && actual.equals(when.getAsString());
    }

    private static JsonElement rangeCase(JsonObject node, ItemStackData item) {
        String property = string(node, "property", "");
        double value = switch (shortName(property)) {
            case "damage" -> damage(item);
            case "count" -> item.getCount();
            case "custom_model_data" -> numericComponent(item, "minecraft:custom_model_data");
            case "compass", "time", "crossbow/pull", "use_duration", "use_cycle" -> 0d;
            default -> numericComponent(item, string(node, "component", property));
        };
        value *= number(node, "scale", 1d);
        JsonElement selected = null;
        JsonArray entries = array(node, "entries");
        if (entries == null) return null;
        for (JsonElement element : entries) {
            if (!element.isJsonObject()) continue;
            JsonObject entry = element.getAsJsonObject();
            if (value < number(entry, "threshold", 0d)) break;
            selected = entry.get("model");
        }
        return selected;
    }

    private static Object component(ItemStackData item, String key) {
        if (key == null || key.isEmpty()) return null;
        Map<String, Object> components = item.getComponents();
        Object value = components.get(key);
        if (value == null && key.startsWith("minecraft:")) value = components.get(key.substring(10));
        return value;
    }

    private static double numericComponent(ItemStackData item, String key) {
        Object value = component(item, key);
        if (value instanceof Number number) return number.doubleValue();
        if (value instanceof Map<?, ?> map) {
            Object floats = map.get("floats");
            if (floats instanceof List<?> list && !list.isEmpty() && list.getFirst() instanceof Number number)
                return number.doubleValue();
        }
        return 0d;
    }

    private static double damage(ItemStackData item) {
        double damage = numericComponent(item, "minecraft:damage");
        double maximum = numericComponent(item, "minecraft:max_damage");
        return maximum <= 0 ? 0 : damage / maximum;
    }

    private static Object nested(Object value, String key) {
        return value instanceof Map<?, ?> map ? map.get(key) : null;
    }

    private static String chargeType(Object value) {
        if (!(value instanceof List<?> list) || list.isEmpty()) return null;
        Object first = list.getFirst();
        String id = first instanceof Map<?, ?> map ? String.valueOf(map.get("id")) : String.valueOf(first);
        return id.contains("firework_rocket") ? "rocket" : "arrow";
    }

    private static String shortName(String value) {
        int colon = value.indexOf(':');
        return colon < 0 ? value : value.substring(colon + 1);
    }

    private static String string(JsonObject object, String key, String fallback) {
        JsonElement value = object.get(key);
        return value != null && value.isJsonPrimitive() ? value.getAsString() : fallback;
    }

    private static double number(JsonObject object, String key, double fallback) {
        JsonElement value = object.get(key);
        return value != null && value.isJsonPrimitive() ? value.getAsDouble() : fallback;
    }

    private static JsonArray array(JsonObject object, String key) {
        JsonElement value = object.get(key);
        return value != null && value.isJsonArray() ? value.getAsJsonArray() : null;
    }
}
