/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 *
 * Copyright (c) Blue (Lukas Rieger) <https://bluecolored.de>
 * Copyright (c) contributors
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the 'Software'), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED 'AS IS', WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */
import { ShaderChunk } from 'three';

// language=GLSL
export const LOWRES_VERTEX_SHADER = `
#include <common>
${ShaderChunk.logdepthbuf_pars_vertex}

uniform sampler2D textureImage;
uniform vec2 tileSize;
uniform vec2 textureSize;
uniform vec2 meshStep;
uniform float voidHeight;
uniform bool preparedBoundaryHeights;

varying vec3 vPosition;
varying vec3 vWorldPosition;
varying float vDistance;

float metaToHeight(vec4 meta) {
	float heightUnsigned = meta.g * 65280.0 + meta.b * 255.0;
	if (heightUnsigned >= 32768.0) {
		return heightUnsigned - 65536.0;
	} else {
		return heightUnsigned;	
	}
}

vec2 posToMetaUV(vec2 pos) {
	return vec2((pos.x + 0.5) / textureSize.x, (pos.y + 0.5) / textureSize.y + 0.5);
}

float alphaAt(vec2 pos) {
	return texture(textureImage, vec2((pos.x + 0.5) / textureSize.x, (pos.y + 0.5) / textureSize.y)).a;
}

float heightAt(vec2 pos) {
	return metaToHeight(texture(textureImage, posToMetaUV(pos)));
}

void addVisibleHeight(vec2 samplePos, inout float sum, inout float count) {
	samplePos = clamp(samplePos, vec2(0.0), tileSize);
	if (alphaAt(samplePos) > 0.0) {
		sum += heightAt(samplePos);
		count += 1.0;
	}
}

float visibleRingHeight(vec2 pos, vec2 stepSize, out float count) {
	float sum = 0.0;
	count = 0.0;
	addVisibleHeight(pos + vec2(-stepSize.x, 0.0), sum, count);
	addVisibleHeight(pos + vec2( stepSize.x, 0.0), sum, count);
	addVisibleHeight(pos + vec2(0.0, -stepSize.y), sum, count);
	addVisibleHeight(pos + vec2(0.0,  stepSize.y), sum, count);
	addVisibleHeight(pos + vec2(-stepSize.x, -stepSize.y), sum, count);
	addVisibleHeight(pos + vec2( stepSize.x, -stepSize.y), sum, count);
	addVisibleHeight(pos + vec2(-stepSize.x,  stepSize.y), sum, count);
	addVisibleHeight(pos + vec2( stepSize.x,  stepSize.y), sum, count);
	return count > 0.0 ? sum / count : voidHeight;
}

float nearestVisibleHeight(vec2 pos) {
	// The lowres mesh is deliberately much coarser than its texture. A transparent
	// mesh vertex on the edge must therefore borrow a neighbouring terrain height;
	// otherwise the shared triangle becomes a long ramp down to the void.
	float count;
	float height = visibleRingHeight(pos, meshStep, count);
	if (count > 0.0) return height;
	height = visibleRingHeight(pos, meshStep * 0.5, count);
	if (count > 0.0) return height;
	height = visibleRingHeight(pos, vec2(1.0), count);
	if (count > 0.0) return height;
	return voidHeight;
}

void main() {
	vPosition = position;
	
	vec4 meta = texture(textureImage, posToMetaUV(position.xz));
	vec4 color = texture(textureImage, vec2((position.x + 0.5) / textureSize.x,
		(position.z + 0.5) / textureSize.y));
	float height = color.a > 0.0 || preparedBoundaryHeights
		? metaToHeight(meta) : nearestVisibleHeight(position.xz);
	vPosition.y = height + 1.0 - position.x * 0.0001 - position.z * 0.0002; //including small offset-tilt to prevent z-fighting
	
	vec4 worldPos = modelMatrix * vec4(vPosition, 1);
	vec4 viewPos = viewMatrix * worldPos;
	
	vWorldPosition = worldPos.xyz;
	vDistance = -viewPos.z;
	
	gl_Position = projectionMatrix * viewPos;
		
	${ShaderChunk.logdepthbuf_vertex}
}

`;
