# Google Play store assets

| File | Use in Play Console | Size |
| --- | --- | --- |
| `turtlenook_play_icon_512.png` | App icon | 512 x 512 |
| `feature_graphic_1024x500.png` | Feature graphic | 1024 x 500 |
| `screenshots/phone_1.png` … `phone_7.png` | Phone screenshots, upload in this order | 1080 x 1920 |

The screenshots are mock-ups drawn from the app's real layouts, colours and wording
(sample child "Mia"). Replace the phone screens with real captures before the
production release, because Google requires screenshots to show the actual app.

## Regenerating

Sources are in `graphics-src/`. `gen.py` writes the HTML frames and `render.js`
turns them into PNGs with Playwright:

```sh
python3 store/graphics-src/gen.py /tmp/tn-src store/graphics-src/logo.svg
node store/graphics-src/render.js /tmp/tn-src store
```

The privacy policy page for the store listing is `docs/privacy/index.html`.
