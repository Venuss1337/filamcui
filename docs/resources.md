# Resources and lifecycle

You never create, resize or free GPU objects yourself. This page describes what FilaMCUI owns, when it is released, and what your code owns.

## Owned by FilaMCUI

| Resource | Created | Released |
|---|---|---|
| Backdrop textures (half-resolution scene and blur) | By the first frosted surface in a frame | One frame after no frosted surface is drawn, on window resize (replaced), on resource reload and at shutdown. |
| Glyph atlas pages (up to four 1024 × 1024 single-channel pages) | When text is first drawn | After 600 GUI frames without text, on resource reload, or at the next frame if they overflow. |
| Font faces | On first use of a typeface | On resource reload, so a resource pack can replace a font; they reload on next use. |

All GPU objects are created and released on the render thread. Allocation failures release partially created objects before the error propagates. `./gradlew runRenderingTest` checks these lifecycles across world joins, disconnects, idle eviction and resource reload.

## Owned by Minecraft

- **Textures** shown with `image(...)` and texture icons are loaded, reloaded and released by Minecraft's texture manager.
- **Items** are drawn by Minecraft's item renderer. In Minecraft 26.3, item stacks can only be created after a world's registries have bound item components, so `new ItemStack(...)` throws on the title screen. Check `ItemView.itemsAvailable()` before building item content in screens that can open outside a world.
- **Player skins** for `PlayerHead` are resolved and cached by Minecraft's skin manager, in the background.

## Owned by your code

- **Elements** belong to their screen or HUD. A screen's tree lives as long as the screen object; when the screen closes, its root is disposed and elements detach, closing their subscriptions and stopping their animations.
- **State** objects are plain Java objects. They hold listeners only while subscribed.
- **Themes, styles, materials and text styles** are immutable values; share them freely.

Don't keep references to elements of a closed screen, and don't add one element to two trees.

## Resource reload

On resource reload (F3+T, or a resource pack change), fonts and glyph pages are released and reload on next use, and the backdrop is released. Open interfaces keep working; text redraws with the reloaded fonts on the next frame.
