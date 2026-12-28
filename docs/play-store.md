# Publishing on Google Play

Checklist for the Play Console. Check it against the current policies before submitting.

1. **Sign the release.** Create an upload key and a `keystore.properties` file in the project root (both are ignored by
   git), then run `./gradlew bundlePlayRelease`:

   ```properties
   storeFile=upload.jks
   storePassword=...
   keyAlias=upload
   keyPassword=...
   ```

2. **Privacy policy.** Host [privacy-policy.md](privacy-policy.md) at a public URL and link it.
3. **Data safety.** The app collects and shares no data.
4. **Foreground service declaration.** The type is `specialUse`. Suggested text: "The user turns on a sidebar that stays
   at the screen edge over games and other apps. It gives access to app shortcuts, live device stats and quick controls.
   It has to keep running while the user is in another app, and no other service type covers this." Google also asks for
   a short video of the feature.
5. **Modify system settings.** `WRITE_SETTINGS` is only for the optional brightness slider. The user allows it in system
   settings, and the app changes nothing but brightness and its automatic mode.
6. **Store listing.** Describe only what the app does. Don't promise higher FPS, freed memory or cooling: the app
   doesn't do these, and misleading claims are against policy.

## Optional game FPS

Reading another app's frame rate needs access that Android doesn't offer to normal apps. The user can grant it once from
a computer (the `DUMP` permission) or through the separate [Shizuku](https://shizuku.rikka.app/) app. If you publish with
it:

- Describe it as optional and say what it needs. Everything else works without it.
- Explain it in the review notes. The manifest lists `DUMP`, which the app cannot obtain by itself.
- Google decides whether it accepts this. To publish without it, remove `feature/sidebar/fps`, the `DUMP` permission and
  the `ShizukuProvider` entry in the manifest, and the two `shizuku` dependencies.

## Left out on purpose

- **Freeing memory.** Since Android 14 an app can only close its own processes, so a "boost" button would do nothing.
- **Updating itself.** The Play Store doesn't allow it, so the `play` edition leaves it out. Don't upload the `github` one.
- **Accessibility service, internet access and the full app list permission.** None is needed, and each one brings
  extra review.
