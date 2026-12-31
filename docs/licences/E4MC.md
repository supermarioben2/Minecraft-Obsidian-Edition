# e4mc

Online worlds use the free relays of **e4mc** by Skye (https://github.com/vgskye/e4mc-minecraft-architectury). How the game talks to
them (`E4mcSession`, and the greeting in `OnlineWorld`) follows e4mc's source and its adaptation in
[Minecraft Silver Edition](https://github.com/phoenixinflames/Minecraft-Silver-Edition) (MIT licence, see [SILVER.md](SILVER.md)), whose
way of letting 1.6.4 use the newer relays made this possible. **e4mc Retro** by xhyrom (https://github.com/xhyrom/e4mc-retro, Apache
License 2.0) and its relay were read to understand the older protocol; its service and code are not used. The code was written anew for
this project. Obsidian Edition is not made or endorsed by the makers of e4mc.

e4mc's licence:

> MIT License
>
> Copyright (c) 2024 Skye
>
> Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the
> "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish,
> distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to
> the following conditions:
>
> The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.
>
> THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF
> MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR
> ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH
> THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.

## Netty

The connection to the relay is made with **Netty** 4.1.142 and its QUIC codec 0.0.75 (The Netty Project, https://netty.io), under the
Apache License 2.0 ([Apache-2.0.txt](Apache-2.0.txt)). They are not copied into this repository: they are downloaded from Maven Central and
checked against their SHA-1. The licences of what Netty's QUIC file contains (quiche, BoringSSL) are inside it.
