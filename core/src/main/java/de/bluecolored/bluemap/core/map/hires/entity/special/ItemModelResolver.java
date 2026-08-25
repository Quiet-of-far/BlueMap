/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 *
 * Copyright (c) Blue (Lukas Rieger) <https://bluecolored.de>
 * Copyright (c) contributors
 */
package de.bluecolored.bluemap.core.map.hires.entity.special;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.bluecolored.bluemap.core.resources.ResourcePath;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.ResourcePack;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.model.Model;
import de.bluecolored.bluemap.core.util.Key;
import de.bluecolored.bluemap.core.world.mca.entity.ItemStackData;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Resolves the 1.21.4+ item-definition indirection to static resource models. */
final class ItemModelResolver {
    record ResolvedModel(ResourcePath<Model> path, JsonArray tints) {}

    private final ResourcePack resourcePack;

    ItemModelResolver(ResourcePack resourcePack) {
        this.resourcePack = resourcePack;
    }

    List<ResourcePath<Model>> resolve(ItemStackData item) {
        return resolveDetailed(item).stream().map(ResolvedModel::path).toList();
    }

    List<ResolvedModel> resolveDetailed(ItemStackData item) {
        JsonObject definition = resourcePack.getItemDefinitions().get(item.getId());
        List<ResolvedModel> result = new ArrayList<>();
        if (definition != null && definition.has("model"))
            resolveNode(definition.get("model"), item, result, 0);

        if (result.isEmpty()) {
            ResourcePath<Model> legacy = new ResourcePath<>(item.getId().getNamespace(), "item/" + item.getId().getValue());
            if (resourcePack.getModels().get(legacy) != null) result.add(new ResolvedModel(legacy, new JsonArray()));
        }
        return result;
    }

    private void resolveNode(JsonElement element, ItemStackData item, List<ResolvedModel> result, int depth) {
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
                if (models != null) models.forEach(child -> resolveNode(child, item, result, depth + 1));
            }
            case "condition" -> resolveNode(node.get(componentPresent(node, item) ? "on_true" : "on_false"),
                    item, result, depth + 1);
            case "select" -> {
                JsonElement selected = selectCase(node, item);
                resolveNode(selected != null ? selected : node.get("fallback"), item, result, depth + 1);
            }
            case "range_dispatch" -> {
                JsonElement selected = rangeCase(node, item);
                resolveNode(selected != null ? selected : node.get("fallback"), item, result, depth + 1);
            }
            case "special" -> {
                String base = string(node, "base", null);
                if (base != null) result.add(new ResolvedModel(new ResourcePath<>(base), new JsonArray()));
            }
            case "empty" -> { }
            default -> resolveNode(node.get("fallback"), item, result, depth + 1);
        }
    }

    private static boolean componentPresent(JsonObject node, ItemStackData item) {
        String component = string(node, "component", string(node, "property", ""));
        Object value = component(item, component);
        if (value instanceof Boolean bool) return bool;
        return value != null;
    }

    private static JsonElement selectCase(JsonObject node, ItemStackData item) {
        Object value = component(item, string(node, "component", string(node, "property", "")));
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
        double value = numericComponent(item, string(node, "component", string(node, "property", "")));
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
