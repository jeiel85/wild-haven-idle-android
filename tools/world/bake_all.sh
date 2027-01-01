#!/bin/bash
# 동물을 세 묶음으로 나눠 함께 굽는다.
cd "$(dirname "$0")"; python bake_noise.py & python bake_leaf.py & (python land.py && python flora.py) | tail -2 & wait
python bake_beasts.py rabbit,fox,hedgehog,squirrel,owl,mandarin & python bake_beasts.py deer,lynx,raccoondog,kingfisher,heron,crane & python bake_beasts.py otter,waterdeer,marten,goral,bear & wait
