# LockPlay invariant review

The baseline is commit `4f0b402`. The proofs cover individual functions under the assumptions below. The Android framework, Compose scheduling, media applications and document providers are outside those models.

| Invariant | Evidence or counterexample |
| --- | --- |
| An accepted ID3 frame fits in the allocated body | Run `z3 verification/id3-frame-bounds.smt2`. Given a complete ten-byte header in a body no larger than 16 MiB, the baseline signed addition can wrap. The replacement rejects exactly the lengths that would exceed the body. The generated regression puts the offending frame after valid metadata. |
| Known duration matches iff the absolute difference is at most 2,000 ms | Run `z3 verification/duration-match.smt2`. The quotient/remainder implementation agrees with unbounded arithmetic for positive requested milliseconds and every signed 64-bit provider duration. The baseline accepted a one-second track when the provider returned 2⁶¹ + 1 seconds. |
| Clearing the lyrics display prevents an older response from repopulating it | Counterexample by interleaving in `LyricsRepository.request`: the IO coroutine passes the current-key check, the UI calls `clear()`, then IO publishes its result. Cancellation is cooperative and there is no suspension between the check and publication. This remains open. |
| A cache key identifies a unique normalized title and artist | The pairs (“a”, “b\\0c”) and (“a\\0b”, “c”) produce the same key when `\\0` denotes a NUL character. Even without NULs, recordings with the same title and artist can differ in album and duration. This remains open. |
| Forward playback never jumps backward when duration is unknown | At position `Long.MAX_VALUE`, playing at 1×, one elapsed millisecond makes the signed sum in `NowPlaying.positionAt` wrap and clamp to zero. This remains open. |

## Historical regression coverage

| Fix in history | Current evidence |
| --- | --- |
| Missing MediaStore tags, 4f0b402 | Generated FLAC title, artist, lyrics, comment order and ignored blocks exercise the embedded reader. Provider query selection and fallback still need an integration test. |
| Live streams accepting seeks, 61719b2 | Generated taps, widths and durations exercise the callback used by Card, Glass and Editorial. |
| Cassette overlay rotation, d44b9d0 | The existing skin catalogue tests exercise orientation and quarter turns. Overlay rendering still needs device verification. |
| Stale progress after changing tracks, 3fb33a2 and 61719b2 | Compose scope replacement needs a rendering test. Range tests on the progress value alone would miss this defect. |
| Per-frame Turntable recomposition, 57de9e5 | Needs a recomposition-count test across animation frames. |
| Bar height, volume icon mirroring, contrast, accessibility semantics, gesture insets, tonearm and panel layout, preview status bar, 3fb33a2 through b3ef552 | Geometry, semantics and window behavior remain unverified. |
| Volume setter identity, d87caa9 | The device-volume control was subsequently removed in 5746f59. |

## Benchmark scope

`FlacBenchmark.kt` scans an in-memory FLAC metadata fixture with a 2 MiB ignored picture block. Each sample checks the returned tags and stream position. It warms four batches and takes the median of seven batches of 256 scans, using a 256 MiB heap. Real document-provider latency, fetching lyrics from the network, rendering frames and application startup are separate workloads.

A second run opened a temporary local file on each iteration, with the OS cache warm. On this host the baseline took 488 µs per scan and the optimized reader took 2.23 µs. The equivalent memory-stream run took 224 µs and 0.36 µs respectively. These figures describe the seekable-stream path.
