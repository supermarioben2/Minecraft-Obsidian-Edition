# Benchmarks and the FPS display

From v0.0.6, the game can record a benchmark of how smoothly it runs, and can show the frame rate while you play.
Both follow Minecraft: Silver Edition (MIT licence); the code is our own.

## Recording a benchmark

Type `/benchmark` in chat to start recording. Type it again to stop and save.
Leaving the world, quitting or a crash also saves it.

The report is saved in the `benchmarks` folder of the game folder, as `benchmark_<date>_<time>.txt`.
Chat says where it went, with the average FPS, the 1% low and the number of stutters.

The command is handled by the game itself and never sent to the server, so it works on any server.

### What the report holds

| Part | What it means |
| --- | --- |
| Settings | Java version, operating system, CPU threads, memory, graphics card, window size and the video settings, so two reports can be compared fairly |
| Average FPS | Frames divided by time |
| 1% and 0.1% low FPS | The frame rate of the slowest 1% and 0.1% of frames. A big gap from the average means stutter |
| Frame time | The median, 90%, 99% and 99.9% frame times, and the worst, in milliseconds |
| Stutters | Frames over 2.5 times the median (and 8 ms more), and frames over 33, 50 and 100 ms |
| Server tick | Single player and hosted worlds: the average, 99% and worst tick time, and ticks over 50 ms (the server's limit) |
| Memory | The most memory used |
| Slowest frames | The 15 slowest frames, and what they spent their time on: game ticks, reading the server's messages, rebuilding chunks, and the rest (drawing, and waiting for the frame limit or the screen) |
| Server packets | Which kinds of server message took the most time to handle |
| Per second | One line per second: FPS, worst frame, server tick, chunk sections rebuilt, entities, memory, dimension and position, to find where it stuttered |

The last, shorter second is included too, so every server tick while recording is counted.

The report holds no names, folders or addresses. It does hold the graphics card's name and the player's position; see [Privacy](privacy.md).

### Tips

- Close other programs, and record for at least 30 seconds.
- To compare two settings or versions, do the same thing in the same place each time.
- The FPS display costs almost nothing, but turn it off for the most exact numbers.

## The FPS display

**Options > Video Settings > Optimisation > Show FPS**. It is off by default.

| Setting | Shows |
| --- | --- |
| Off | Nothing |
| Counter | Frames in the last second, in the top left corner |
| Graph | The time of each of the last 120 frames. Green is faster than 60 FPS, yellow faster than 30 FPS, red slower. The two lines mark 60 and 30 FPS |
| Counter + Graph | Both in one panel, with the average frame time of the last second |

While a benchmark records, the display shows a red **REC** and how long it has been recording.
The graph reads its frame times from the benchmark recorder, so both measure each frame at the same moment.
The display hides itself while the debug screen (F3) is open, which shows its own count.

## How it works

| Class | Change |
| --- | --- |
| `Benchmark` | New. The recorder, the report, and the last 240 frame times for the graph |
| `FpsDisplay` | New. Draws the counter and the graph |
| `Minecraft` | Times each frame and its game ticks; saves a running benchmark when leaving the world or crashing |
| `EntityClientPlayerMP` | Handles `/benchmark` instead of sending it |
| `NetClientHandler`, `MemoryConnection`, `TcpConnection` | Time the server's messages (only on the game's own thread) |
| `EntityRenderer`, `WorldRenderer` | Time and count chunk rebuilds |
| `GuiIngame` | Draws the FPS display |
| `GameSettings`, `EnumOptions`, `GuiVideoSettings` | The Show FPS setting, saved as `fpsDisplay` in `options.txt`. Video Settings now has eight rows, 22 pixels apart instead of 24, so the last row stays above Done on the smallest screens |

When no benchmark records, the timing calls do nothing. In tests, the frame rate with the recorder and the display off was the same as without them.

Differences from Silver Edition:

- Server tick times come from this game's own built-in server only. Silver Edition could read an old one after leaving a single player world for a server.
- Only messages handled on the game's own thread are timed. The built-in server reads its messages through the same code on its own thread.
- Messages from real servers are timed too, not only in single player.
- The last, shorter second is in the report.
- Silver Edition has a counter, and a counter with a graph. Ours also has the graph alone, and shows when a benchmark records.

## Benchmarks in testing

The developer tests (in the local `work/tests` folder, not in the repository) use the same numbers:

- `run_bench.sh <build>` flies the same route on any build (cows, new land, a full turn) with the frame rate uncapped, and measures it with the test's own frame clock. Builds that have the recorder also record `/benchmark`, and the test checks that both agree. Run it before and after a change that could affect speed, one build at a time.
- `run_cli4.sh <build> bench` checks the report against the test's own frame clock and the server's tick count, with made-up stutters that must show up at the right time and in the right column.
- `run_cli4.sh <build> cost` measures the frame rate with each display mode and while recording.
- `run_cli4.sh <build> look` takes screenshots of each mode, and checks the Show FPS button, the options file and the Video Settings layout.
