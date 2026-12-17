"""
Slims Google Sans Flex for the app (run with fontTools installed: pip install fonttools).

The full font has five variation axes (optical size, width, weight, roundness, slant), but the
app only varies weight (FontVariation.weight in ui/theme/Type.kt). Pinning the other four at
their defaults renders exactly as before and cuts the file from about 3.9 MB to about 0.28 MB.

    python tools/slim_fonts.py

Reads tools/originals/font/google_sans_flex_full.ttf, writes app/src/main/res/font/google_sans_flex.ttf.
"""
from pathlib import Path

from fontTools.ttLib import TTFont
from fontTools.varLib import instancer

ROOT = Path(__file__).resolve().parent.parent
SOURCE = ROOT / "tools" / "originals" / "font" / "google_sans_flex_full.ttf"
TARGET = ROOT / "app" / "src" / "main" / "res" / "font" / "google_sans_flex.ttf"

# Each axis pinned at the font's own default; only weight stays variable.
PINNED = {"opsz": 18.0, "wdth": 100.0, "ROND": 0.0, "slnt": 0.0}


def main() -> None:
    font = TTFont(SOURCE)
    slim = instancer.instantiateVariableFont(font, PINNED, updateFontNames=False)
    slim.save(TARGET)
    print(f"{SOURCE.stat().st_size:,} -> {TARGET.stat().st_size:,} bytes")


if __name__ == "__main__":
    main()
