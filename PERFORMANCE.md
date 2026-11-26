# Rendering measurements

Recorded on November 26, 2026 with Minecraft 26.3, Fabric Loader 0.20.1 and Temurin 25.0.5 on Windows 11 Pro (build 26200). The machine had an Intel Core i5-12400F, AMD Radeon RX 7600 and 16 GiB RAM. Both graphics runs used AMD driver 26.11.2.

Run `./gradlew runDemo -Pbenchmark -PgraphicsBackend=opengl` or substitute `vulkan`. The harness uses the same panorama for every workload at 854 × 480, GUI scale 2, VSync off and a configured 260 FPS cap. The menu pacing in this setup produced about 60 FPS. Each workload warms up for 3 seconds and samples for 5 seconds. The HUD workload draws a clear tinted panel, metric and 80-point sparkline over the panorama. The detailed demo adds two overlapping frosted surfaces, a chart and animated details. Stress adds 72 small panels and 72 additional 80-point animated strokes. Baseline leaves FilaMCUI loaded and idle.

## Measurements

Times are milliseconds. Triples show p50 / p95 / p99. Allocation figures are the render thread's median bytes per frame in the two instrumented sections. CPU mean uses thread CPU time for Minecraft's render method. Extraction time is FilaMCUI demo wall time and includes generation of synthetic graph samples. GPU timings are the full GUI command span, including the panorama and any backdrop passes. The harness reads timestamp slots asynchronously and skips unavailable results.

### OpenGL

| Workload | Frames | Frame interval | Render wall | Render CPU mean | GUI GPU (p50 / p95 / p99) | Extraction (p50 / p95 / p99) | Bytes render / extraction |
|---|---:|---:|---:|---:|---:|---:|---:|
| baseline | 299 | 16.768 / 18.263 / 18.808 | 0.516 / 0.790 / 1.110 | 0.314 | 0.016 / 0.017 / 0.018 (n=283) | 0.000 / 0.000 / 0.000 | 6264 / 0 |
| hud | 299 | 16.741 / 18.170 / 18.821 | 0.452 / 0.712 / 0.969 | 0.261 | 0.017 / 0.018 / 0.020 (n=283) | 0.261 / 0.454 / 0.603 | 9984 / 5952 |
| demo | 299 | 16.752 / 18.141 / 18.699 | 0.487 / 0.819 / 1.047 | 0.679 | 0.104 / 0.107 / 0.109 (n=283) | 0.247 / 0.425 / 0.578 | 31496 / 24752 |
| stress | 300 | 16.798 / 18.021 / 18.863 | 0.721 / 1.216 / 1.364 | 0.781 | 0.313 / 0.323 / 0.327 (n=284) | 1.407 / 2.241 / 2.647 | 76000 / 172048 |

### Vulkan

| Workload | Frames | Frame interval | Render wall | Render CPU mean | GUI GPU (p50 / p95 / p99) | Extraction (p50 / p95 / p99) | Bytes render / extraction |
|---|---:|---:|---:|---:|---:|---:|---:|
| baseline | 299 | 16.742 / 18.029 / 18.585 | 0.585 / 0.982 / 1.411 | 0.418 | 0.039 / 0.040 / 0.040 (n=283) | 0.000 / 0.000 / 0.000 | 7632 / 0 |
| hud | 299 | 16.799 / 17.898 / 18.774 | 0.507 / 0.797 / 1.031 | 0.418 | 0.041 / 0.042 / 0.043 (n=283) | 0.264 / 0.523 / 0.696 | 11880 / 5952 |
| demo | 299 | 16.741 / 17.810 / 18.182 | 0.470 / 0.781 / 0.978 | 0.209 | 0.121 / 0.125 / 0.126 (n=283) | 0.220 / 0.459 / 0.578 | 31040 / 24752 |
| stress | 300 | 16.804 / 18.229 / 18.956 | 0.668 / 1.144 / 1.304 | 0.625 | 0.236 / 0.243 / 0.250 (n=284) | 1.241 / 2.006 / 2.611 | 73784 / 172048 |

The menu cap masks throughput differences in this run. Windows thread CPU samples were coarse, often 0 or 15.625 ms, so short workload means can vary substantially. Render wall and extraction spans measure different parts of the frame. GPU timestamps include backend scheduling and baseline GUI work. The results describe one machine and a short, capped synthetic workload. They do not establish sustained gameplay throughput, uncapped performance or a general GPU memory footprint.

## Text and key light

TrueType text, the material key light and batched rectangles were added on November 27, 2026. The four-workload benchmark above predates them and was not re-run. FilaScope's `runInterfaceBenchmark` measures them in context: its open profiler draws all of its text, charts and frosted slab with them. Glyph pages are 1024² R8 textures, 1 MiB each, with at most four. One page was resident in all FilaScope runs, and `runRenderingTest` verifies idle eviction and release on reload.

## Lifecycle and rendering checks

- On both backends, the baseline and clear HUD allocated zero backdrop textures. The demo created one pair and stress reused it. The pair occupied an estimated 819,840 bytes at 854 × 480, 1,843,200 at 1280 × 720 and 4,147,200 at 1920 × 1080. Estimates exclude texture-view metadata and driver residency. Resize can briefly overlap a new pair with the previous one during replacement.
- Both runs opened and closed the demo 12 times, changed window size, switched to fullscreen, restored windowed mode with a different GUI scale and reloaded resources while the demo was open. Live backdrop bytes returned to zero on each close and at reload completion. The next visible glass frame recreated the pair. Zero of 13 retired demo screens were reachable through the probe's weak references after its final GC request on each backend. This is a bounded lifecycle check, with no long-duration heap or driver residency measurement.
- The Fabric client game test opened a local world, verified a live backdrop, closed the demo and asserted disposal. It reopened the same save and verified disposal when disconnecting with the demo still open. Inspected screenshots from OpenGL, Vulkan and the local world include the textured badge, custom font selection, translucent panels, clipped graph, and collapsed and expanded animation states. Benchmark screenshots are taken outside sample windows.
