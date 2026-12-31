# ADR 0005: Online worlds through e4mc

Date: 2026-12-31. Status: accepted (for v0.0.18).

## Context

Two players of Obsidian Edition should be able to play together over the internet without setting up a router. e4mc offers free relays for
that. They speak QUIC to the host and expect the greeting of newer Minecraft versions from the guest; Java 8 and 1.6.4 have neither.
Privacy and safety of both players come first.

## Decision

- **e4mc's own service only.** e4mc Retro has one relay, in Germany. A Cloudflare tunnel, Silver Edition's second choice, needs a separate
  downloaded program on both computers. e4mc's direct mode ("Dialtone") shows the players each other's internet address.
- **Netty with QUIC** is the only library with this protocol for Java 8. It is loaded when a world is put online, never before.
- **No open port.** Silver Edition and e4mc Retro open the world to the local network and connect the relay to that port. Here a guest's stream is handed to
  `TcpConnection` as a socket (`OnlineSocket`), so the world can't be seen or reached on the local network. It also keeps the waiting data
  small, so the limit on queued chunks works from the guest's real speed.
- **The relay's certificate is checked** (Silver Edition accepts any), and only relays and addresses of `e4mc.link` are accepted.
- **Accounts are always checked**, through Mojang. The host's own server is not in online mode otherwise. This also covers the keys of the
  encryption, so a relay can't listen in unnoticed. The key is 2048 bits long instead of 1024, for online worlds only.
- **The guest's name is sent after encryption starts**, in a payload packet (`OE|Name`) with a version number. The original sends it readable.
  This is why guests need Obsidian Edition.
- **Login for all servers** now goes to Mojang's current service over https (`MojangLogin`). The original sent the session token over
  unencrypted http.

## Consequences

- Original 1.6.4 games can't join online worlds. The local network mode is unchanged and still takes them.
- When e4mc's service is down, so are online worlds. The address changes each time a world is opened.
- A computer for which Netty has no QUIC file can play everything else and join online worlds, but can't host them.
