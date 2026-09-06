#!/usr/bin/env python3
"""Copy bounded chunks from a save, without modifying the source world.

Keeps the entity showcase and the reported negative-coordinate LOD edge.
The destination must not exist; no regions outside these windows are copied.
"""
import argparse
import pathlib
import shutil


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('source', type=pathlib.Path)
    parser.add_argument('destination', type=pathlib.Path)
    args = parser.parse_args()
    args.destination.mkdir(parents=True, exist_ok=False)
    shutil.copy2(args.source / 'level.dat', args.destination / 'level.dat')
    # The first window contains the saved mob showcase, arrows and mushrooms.
    # Include the neighboring chunks required by 32-block tiles offset by 2.
    # Without this halo the renderer correctly rejects the partial edge tiles.
    chunks = {(x, z) for x in range(-3, 5) for z in range(-4, 4)}
    chunks |= {(x, z) for x in range(-11, -6) for z in range(-18, -12)}
    for folder in ('region', 'entities'):
        target = args.destination / folder
        target.mkdir()
        for rx, rz in sorted({(x // 32, z // 32) for x, z in chunks}):
            source = args.source / folder / f'r.{rx}.{rz}.mca'
            if not source.exists():
                continue
            data = source.read_bytes()
            result = bytearray(8192)
            count = 0
            for x, z in sorted(chunks):
                if (x // 32, z // 32) != (rx, rz):
                    continue
                i = x % 32 + (z % 32) * 32
                sector = int.from_bytes(data[i*4:i*4+3], 'big')
                size = data[i*4+3]
                if not sector or not size:
                    continue
                block = data[sector*4096:(sector+size)*4096]
                if len(block) != size*4096:
                    raise ValueError(f'Truncated region: {source}')
                result[i*4:i*4+3] = (len(result)//4096).to_bytes(3, 'big')
                result[i*4+3] = size
                result[4096+i*4:4100+i*4] = data[4096+i*4:4100+i*4]
                result.extend(block)
                count += 1
            if count:
                (target / source.name).write_bytes(result)
                print(folder, source.name, count, 'chunks')
    for folder in ('datapacks', 'data'):
        if (args.source / folder).exists():
            shutil.copytree(args.source / folder, args.destination / folder)


if __name__ == '__main__':
    main()
