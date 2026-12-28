# Privacy policy

*Utility Trail for Android. Last updated December 28, 2026. Rows marked "from 0.5.0" describe that version and later.*

**We don't collect your data.** Utility Trail doesn't collect, upload, sell, share or forward anything about you or your
phone, to us or to anyone else. There are no accounts, ads, analytics or trackers. The edition on GitHub goes online only
to get its own updates, as described below. The Play Store edition has no internet permission at all.

## What is kept on your phone

These stay in the app's private storage, which other apps can't read:

- **Your settings:** how the sidebar looks, your shortcuts and your list of games.
- **Texts you save:** the clipboard is read only at the moment you tap "Save copied text". Text that the source app marks
  as sensitive, such as a password, isn't saved.
- **The Essential Key setup** (from 0.5.0): what each press does and, if you stop Essential Space, how Nothing's apps were
  set before, so they can be put back.

All of it is left out of cloud backups and device transfers, and is removed when you uninstall the app.

## What each access is for

| Access | Why | Required |
| --- | --- | --- |
| Display over other apps | Shows the sidebar on top of the app you are using. It doesn't read what that app shows | Yes |
| Usage access | Tells when a game is open. Only the names of the apps on screen are used, and nothing is stored | Only to show the sidebar in games |
| Your installed apps | Listed on your phone so you can pick shortcuts and games | Yes |
| Do Not Disturb access | Lets you turn Do Not Disturb on from the sidebar | No |
| Accessibility service (from 0.5.0) | Android passes it button presses so the Essential Key of a Nothing phone can open the sidebar or do what you chose for it, such as taking a screenshot, locking the screen or opening notifications. It reacts to that key alone, can't read the screen, and stores nothing. Android itself saves screenshots to your gallery. Not in the Play Store edition | No |
| Modify system settings | Only used to change the screen brightness from the sidebar | No |
| Wireless debugging (from 0.5.0), with `WRITE_SECURE_SETTINGS`, notifications and local network | Only if you pair to stop Essential Space. The app connects to this phone itself (127.0.0.1), never to another device, and only switches three of Nothing's Essential apps off and on. Wireless debugging is turned on for a moment and put back. The pairing code is used once and not stored. The key stays in Android's key store, and you can remove it in the app. Not in the Play Store edition | No |
| System reports (`DUMP`) or Shizuku | Reads which windows are drawing and when, to show a game's frame rate. From 0.5.0, Shizuku can also switch Nothing's own Essential apps off and on, only when you use that switch. Nothing is stored. You grant one of them yourself, from a computer or in the separate Shizuku app | No, only for game FPS and Essential Space |
| Internet, install unknown apps | Get and install this app's own updates, after you confirm. Only in the GitHub edition | No |
| Run in the foreground, start after reboot | Keeps the sidebar available while it is turned on | Yes |

## Updates from GitHub

Only the edition from GitHub has this. It asks GitHub for the latest release when you open the Updates screen, or once a
day if you turn on automatic checks, which are off by default. It downloads a release only when you tap "Update now".
If you choose "Never online" there, the app never connects to the internet and updates go through your browser.
GitHub sees your IP address, like any site you visit, under
[its own privacy statement](https://docs.github.com/en/site-policy/privacy-policies/github-general-privacy-statement).
The app sends nothing else about you or your phone, not even its model.

## Links

Links in the app, such as the one to GitHub, open in your browser. That site's own privacy policy applies there.

## Changes and questions

Any change to this policy is public in the [project's history](https://github.com/TrendySloth1001/utility-trail/commits/main/docs/privacy-policy.md).
The [terms and conditions](terms.md) cover using the app. For questions, open an [issue](https://github.com/TrendySloth1001/utility-trail/issues).
