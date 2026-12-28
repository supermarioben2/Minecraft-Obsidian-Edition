# Night sky, darkness and eyes

The Night Sky and Realistic Darkness of Minecraft: Obsidian Edition build on three projects.

| Project | Author | Licence | What we took from it | Our files |
|---|---|---|---|---|
| [StellarView](https://github.com/Povstalec/StellarView) | Povstalec | MIT | The moon's orbit, coloured stars, the Milky Way and its dust clouds | `NightSky`, `RenderGlobal` |
| [More Darkness](https://github.com/payangar-dev/more-darkness) | Payangar | MIT | The dark light map, nights that follow the moon, murky water, eyes that adapt, sight without colour, glare | `Darkness`, `EyeEffects`, `EntityRenderer` |
| [Realistic Dark](https://modrinth.com/shader/realistic-dark) | dairycultist | CC0 (public domain) | Blur, noise and the colour eigengrau in the dark | `EyeEffects` |

The licences are those in the projects' own source repositories, in the versions we used (August 2026). The mods' download pages on Modrinth named other licences for StellarView and More Darkness when this was written.

None of their pictures or other asset files are included: star and glow pictures are made by our code, and the moon is the one from the player's own copy of the game.

The way the sun, moon, stars and Milky Way keep their shape at the edges of the view (`SkyShape`) was written for this project. StellarView and Angelica were studied for it, and both draw the sky with the same perspective as the land. The idea to correct single things and leave everything around them in perspective comes from "Distortion-Free Wide-Angle Portraits on Camera Phones" by YiChang Shih, Wei-Sheng Lai and Chia-Kai Liang (2019). None of its code is used.

## StellarView

Copyright (c) 2024 Povstalec

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.

## More Darkness

MIT License

Copyright (c) 2025 Payangar

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
