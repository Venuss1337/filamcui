# Third-party notices

FilaMCUI's own code and shaders are licensed under the [MIT License](LICENSE). The release JAR also contains the
following third-party material.

## Inter

`assets/filamcui/font/*.ttf` are subsets of [Inter](https://github.com/rsms/inter) 4.1 (Regular, Medium, SemiBold,
Display Light and Display Regular), Copyright (c) 2016 The Inter Project Authors. They are licensed under the SIL
Open Font License, Version 1.1. The full license is in
[`src/main/resources/META-INF/licenses/inter-ofl.txt`](src/main/resources/META-INF/licenses/inter-ofl.txt) and is
included in the JAR at `META-INF/licenses/inter-ofl.txt`.

The subsets are the same files FilaScope ships, produced by FilaScope's `tools/subset_fonts.py`: Latin, Latin
Extended-A, Greek and common symbols, with tabular figures and kerning baked into tables FreeType reads directly.
The script keeps the original font names, which the license permits because the fonts declare no Reserved Font
Name. Characters outside the subsets are drawn with Minecraft's own font.

## Development source set

`src/dev/resources/assets/filamcui_demo/font/inter.ttf` is another Inter 4.1 subset used only by the low-level
rendering demo, under the same license. It is not included in release artifacts.

## Runtime dependencies

FilaMCUI runs with Minecraft, Fabric Loader and Fabric API, which players install separately under their own
licenses. FreeType and LWJGL are used through the copies bundled with Minecraft.
