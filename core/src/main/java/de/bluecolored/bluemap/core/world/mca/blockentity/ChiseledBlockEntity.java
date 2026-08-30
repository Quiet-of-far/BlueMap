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
package de.bluecolored.bluemap.core.world.mca.blockentity;

import de.bluecolored.bluemap.core.logger.Logger;
import de.bluecolored.bluenbt.NBTName;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.util.Optional;

/** Raw and lazily decoded data of a Chisels & Bits chiseled block. */
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuppressWarnings("FieldMayBeFinal")
public class ChiseledBlockEntity extends MCABlockEntity {

    @NBTName("data")
    private Object payloadData;

    private boolean compressed;

    @EqualsAndHashCode.Exclude
    @ToString.Exclude
    private transient volatile ChiselsAndBitsDecoder.Result decoded;

    public Optional<ChiseledBlockData> getChiseledData() {
        ChiselsAndBitsDecoder.Result result = decoded;
        if (result == null) {
            synchronized (this) {
                result = decoded;
                if (result == null) decoded = result = ChiselsAndBitsDecoder.decode(payloadData, compressed);
            }
        }

        if (!result.isSuccess()) {
            Logger.global.noFloodWarning(
                    "chisels-and-bits-data-" + getX() + "-" + getY() + "-" + getZ(),
                    "Failed to decode Chisels & Bits block at " + getX() + "," + getY() + "," + getZ() + ": " + result.error()
            );
            return Optional.empty();
        }

        return Optional.of(result.data());
    }
}
