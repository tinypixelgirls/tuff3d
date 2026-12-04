# 🍺 Beer Me!

A dumb, loud party app for Android. Tilt your phone to chug a virtual beer, scare your friends,
play drinking games, and fart on command.

**Download:** [`BeerMe.apk`](BeerMe.apk) (about 150 KB, Android 6.0 or newer)

To install it, open the APK on your phone and allow "Install unknown apps" for your browser or file manager
when Android asks. Play Protect may warn that it doesn't know the developer: tap *More details → Install anyway*.

![Screenshots](screenshots/showcase.png)

## What's in it

**🍺 Drink a Beer**: the classic. The beer stays level as you tilt the phone. It sloshes, bubbles and
has a foamy head. Tip it to your mouth and it glugs down, then you burp. Shake the phone for a refill.
Shake a full beer and the foam explodes over the rim. Pick from Lager, Stout, IPA, Red Ale, Wheat, Root Beer,
Radioactive and Rosé. It counts how many you've "drunk" and gives you a rank (Lightweight → Beer God).
There is no accelerometer on an emulator, so there you drag sideways to tilt the glass.

**😱 Jumpscare**
- The big red DO NOT PRESS button: a screaming, glitching horror face with a flashlight strobe and vibration.
- Sneaky pranks to hand to a friend:
  - *Cute Puppy Pics*: a "loading puppies" screen, then BOO.
  - *Zen Relaxation*: a calm breathing exercise that turns into a scare after 8 to 14 seconds.
  - *The Impossible Maze*: a steady-hand maze. Levels 1 and 2 play straight. Level 3 doesn't.
- Settings: crank the volume to max during the scare (it's put back afterwards), vibration, flashlight.

**🎉 Party games**: Spin the Bottle (fling it with your finger), Finger Roulette (everyone holds a finger on
the screen and it picks a victim), Hot Potato Bomb (it ticks faster and goes off at a random moment),
King's Cup (full deck with rules), Never Have I Ever, Truth or Dare, Would You Rather, Most Likely To.

**🤪 Silly crap**: Fart-o-Board (21 sounds: farts, burps, air horn, ba-dum-tss, sad trombone, crickets, whip...,
plus a shake-to-play mode), Magic 8-Beer, Joke Machine (dad jokes, bar jokes, pickup lines), Roasts & Toasts,
Drunk-o-Meter (a fake thumbprint "breathalyzer"), Fake Call (escape an awkward conversation),
Disco Mode (lights, a beat and an optional flashlight strobe), and the Cracked Screen prank.

All the text lives in [`src/com/beerme/app/Content.java`](src/com/beerme/app/Content.java). Add your own dares and jokes there.

Every sound is synthesized in code ([`Synth.java`](src/com/beerme/app/Synth.java)), so the APK ships no audio files.
The only permission it asks for is vibration. The flashlight works without the camera permission.

## Building

No Gradle or Android Studio needed: just a JDK and the Android packages from Debian/Ubuntu.

```bash
sudo apt-get install aapt apksigner zipalign dalvik-exchange android-sdk-platform-23
```

```bash
./build.sh
```

That compiles the Java code, converts it to dex, packages and signs `BeerMe.apk`. The signing key is
`debug.keystore` (password `android`). Keep using the same one, or Android won't let a new build install
over the old one.

To redraw the launcher icon: `python3 tools/make_icons.py` (needs Pillow).

Drink responsibly. Never drink and drive. This app contains 0.0% alcohol.
