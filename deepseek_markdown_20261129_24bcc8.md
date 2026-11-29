# π Clock

A minimalist Android clock where **every interface element is derived from π**.

The 60-decimal ring around the dial *is* the second hand — `z.second` indexes
into `"1415926535…"`, so the highlighted digit both tells the time and drives
the ring's animation. There is no separate second hand.

Built with Jetpack Compose · Material 3 · Dynamic Color.

---

## Features

- **π digit ring** — the first 60 decimals of π wrap the dial face; the current
  second highlights its matching digit
- **π-Time readout** — the day expressed in multiples of π
  (midnight = `0.0000π`, noon = `1.0000π`, 18:00 = `1.5000π`)
- **Live radian readout** — the same value in radians, updated each second
- **π slice** — six consecutive π decimals starting at the current second
- **π watermark** — oversized serif π behind the hands
- **Material You** — palette follows the wallpaper on Android 12+, falls back
  to a fixed indigo scheme below
- **One UI–inspired layout** — large rounded stat tiles, generous padding
- **Ticker digits** — monospaced `tnum` figures so the time never shifts

---

## Screenshot
