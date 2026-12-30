# FoamFix

Several savings of memory and time are ideas of **FoamFix** by Adrian "asie" Siekierka and others
(https://github.com/asiekierka/FoamFix): moving textures kept on the graphics card, blocks that don't load land beyond the
edge, hoppers that know when they are empty or full, entity data without a map, and sharing what is held in memory many times.

They were written anew for this project (`AnimationFrames`, `NibbleArray`, `DataWatcher`, `TileEntityHopper`, `WorldServer`,
`SoundManager`, `OpenLink`). None of the mod's code is included. FoamFix for later versions is under the GNU LGPL 3.0
([LGPL-3.0.txt](LGPL-3.0.txt), [GPL-3.0.txt](GPL-3.0.txt)). Its `FastTextureAtlasSprite` is under the MIT licence, Copyright (c)
2015 Kobata, 2017 asiekierka, and so is its version for Minecraft 1.7.10:

> Copyright (c) 2015 Vincent Lee
> Copyright (c) 2020, 2021 Adrian "asie" Siekierka
>
> Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation
> files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy,
> modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software
> is furnished to do so, subject to the following conditions:
>
> The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.
>
> THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE
> WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR
> COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE,
> ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.

Continuing only the sounds that were paused comes from Forkage by immibis, which FoamFix brought along.
