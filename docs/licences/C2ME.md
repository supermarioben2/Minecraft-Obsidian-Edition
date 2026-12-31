# C2ME

Preparing land on other processor threads is an idea of **C2ME** (Concurrent Chunk Management Engine) by ishland and the other
members of RelativityMC (https://github.com/RelativityMC/C2ME-fabric), which does it for Minecraft 1.20 and later. So are reading
saved land ahead of time and letting the thread that writes land catch up when much is waiting.

They were written anew for this project (`LandAhead`, `LandMaker`, `AnvilChunkLoader`, `ThreadedFileIOBase`). C2ME is under the GNU
LGPL 3.0 or later ([LGPL-3.0.txt](LGPL-3.0.txt), [GPL-3.0.txt](GPL-3.0.txt)). Its part for graphics cards (`c2me-opts-accel-opencl`), which has
all rights reserved, was not used in any way.
