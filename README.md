<p align="center">
  <img src="ScreenHUD.png" width="120" alt="ScreenHUD logo" />
</p>

<h1 align="center">ScreenHUD</h1>

<p align="center"><i>Flip your screen. Stick it to your windshield. See it right-side up.</i></p>

---

## Why this exists

I wanted a heads-up display for my car without buying one of those overpriced HUD gadgets or being stuck with an app that only mirrors notifications. The idea is simple: take whatever's on your screen, flip it horizontally, prop the phone screen-up against the windshield, and the reflection reads normally to the driver.

There are apps that do this for maps specifically, but I wanted something that just flips *whatever app I have open*, Maps, Waze, a speedometer app, whatever, without being locked into one use case. So I built this.

It's a personal project. Not on the Play Store, not trying to be a polished product. Just a tool that does one thing.

## What it actually does

ScreenHUD sits as a small floating bubble on your screen. Tap it once to arm it, tap it again, and it mirrors your entire screen, flipped, into a fullscreen overlay. That's it. Whatever app you had open underneath is now showing flipped, ready to be reflected off glass.

## How to use it

1. Open the app you want on your windshield **first** (Maps, Waze, whatever) and get it set up the way you want, enter your destination, start navigation, etc.
2. Open ScreenHUD. A small circular bubble appears, dim and out of the way.
3. Tap the bubble once, it lights up (fully opaque), meaning it's armed.
4. Tap it again, Android will ask for screen-capture permission once. Accept it.
5. The screen flips. Prop your phone up against the windshield, screen facing the glass.
6. To stop, pull down your notification shade and tap **Stop HUD**.

**A tip that matters:** use this per-app, not as a "cast my whole desktop" tool. Get your navigation app (or whatever you're using) fully set up and running *before* you arm the HUD. Once the mirror starts, you're looking at a flipped reflection, trying to interact with buttons, search boxes, or menus in that state is awkward and honestly a bit disorienting while driving. Set it, then flip it, then don't touch it again until you're ready to stop.

## Known limitations

- No touch interaction once the HUD is running, you're looking at a mirror, not touching the actual app. If you need to change something, stop the HUD, adjust the app, start it again.
- It mirrors your *entire* screen, status bar and all, there's no cropping to just the map or just the content you care about.
- Capture resolution is capped a bit to keep the mirror smooth and responsive, so don't expect razor-sharp text at a glance.
- Built and tested on my own phone. Your mileage may vary on other devices, especially around how aggressively your phone's battery/background app management behaves.

## One last thing

This was built to solve a problem I personally had, not to be a general-purpose product. If it's useful to you too, great, just know it's a personal tool, kept intentionally simple.