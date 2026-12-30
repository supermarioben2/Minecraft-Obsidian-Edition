# Snow on the leaves of new land

**Simple Snowy Fix** by KostromDan (https://github.com/KostromDan/Simple-Snowy-Fix) fixes MC-119599, new trees without snow at the
borders of chunks. It is under the GNU LGPL 3.0 ([LGPL-3.0.txt](LGPL-3.0.txt), [GPL-3.0.txt](GPL-3.0.txt)).

The idea, to put the snow down once all trees are there, comes from it. How that is done here is this project's own (`LandSnow`):
a chunk's snow is finished when the eight chunks around it have been made. None of the mod's code is included.
