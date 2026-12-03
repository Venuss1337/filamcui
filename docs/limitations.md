# Limitations

Known gaps in FilaMCUI 2.0. Contributions are welcome; see [CONTRIBUTING.md](../CONTRIBUTING.md).

## Components

- **Multiple selection** in lists, tables and trees is not implemented. Lists select one item; use checkboxes in rows for multi-select.
- **Multi-line text editing** is not implemented; `TextField` is single-line.
- **Tables** treat automatic column tracks as flexible, because measuring every row would defeat virtualization.
- **Drag and drop** between elements and **resizable panes** are not provided as components.

## Text

- The bundled Inter subsets cover Basic Latin, Latin-1, Latin Extended-A, Greek and common symbols. Cyrillic, CJK and other scripts are drawn with Minecraft's font as a fallback, at a matching cap height but in a different design.
- No complex text shaping: OpenType features such as ligatures aren't applied, and right-to-left scripts are laid out left to right.
- Text selection and caret movement follow grapheme clusters; bidirectional caret movement is not supported.

## Accessibility

- Narration reports the focused element: label, role, value and state. Interface text other than the focused element is not narrated, and narration strings of built-in components are English (labels you supply can be translated).
- There is no high-contrast theme yet; the built-in themes meet 4.5:1 contrast for body text.

## Rendering

- Frosted glass samples the scene behind the whole interface, not other interface elements, so overlapping glass doesn't show the glass beneath.
- Items and player heads, which Minecraft draws, don't support partial opacity; they are hidden below half opacity during fades.

## Platform

- Minecraft 26.3 with Fabric only. Other loaders and versions are not supported.
- In 26.3, item stacks can't be created on the title screen; `ItemView.itemsAvailable()` reports when they can.

## Verification

- The framework layer (layout, state, component painting) has not yet been benchmarked with the rendering benchmark harness; [PERFORMANCE.md](../PERFORMANCE.md) measures the drawing layer.
- Automated in-game checks cover every showcase section and example in all four themes, GUI scales 2 to 4, a small window, overlays and in-world HUD scenes on OpenGL and Vulkan; repeated opening and closing, resource reload with the showcase open, and opt-in screen replacement; and the world, disconnect, idle and reload lifecycles of the drawing layer. Fullscreen switching with the framework is not automated, because client game tests render into a fixed-size framebuffer.
