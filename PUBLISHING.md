# Publishing to Google Play

The app is set up for Google Play: it targets Android 16 (API 36), and the GitHub workflow builds a signed App Bundle (`.aab`) once you add your upload key as repository secrets.

## 1. Create your upload key (once, on your own computer)

The upload key proves that new versions come from you. **Keep the file and its passwords safe and backed up.** If you lose them you can ask Google to reset the key, but that takes time.

You need Java installed (it comes with Android Studio). In a terminal:

```bash
keytool -genkeypair -v \
  -keystore hisnulmuslim-upload.jks \
  -alias upload \
  -keyalg RSA -keysize 2048 -validity 10000
```

It asks for a password and your name and organisation. Use a strong password and keep it.

Never commit the `.jks` file. The repository's `.gitignore` already blocks it.

## 2. Add the key to GitHub as secrets

Turn the key file into text:

```bash
# macOS / Linux
base64 -i hisnulmuslim-upload.jks | tr -d '\n' > upload.txt
# Windows (PowerShell)
[Convert]::ToBase64String([IO.File]::ReadAllBytes("hisnulmuslim-upload.jks")) > upload.txt
```

On GitHub, open the repository's **Settings → Secrets and variables → Actions → New repository secret**, and add these four:

| Secret name | Value |
|---|---|
| `UPLOAD_KEYSTORE_BASE64` | the contents of `upload.txt` |
| `UPLOAD_KEYSTORE_PASSWORD` | the keystore password |
| `UPLOAD_KEY_ALIAS` | `upload` |
| `UPLOAD_KEY_PASSWORD` | the key password (the same as the keystore password unless you chose a different one) |

Delete `upload.txt` afterwards.

Then run the **Build APK and App Bundle** workflow from the Actions tab. Download the **Hisnulmuslim-play-bundle** artifact: the `.aab` inside is what you upload to Play. If the run shows a "Not signed for Google Play" warning, the secrets are missing or misnamed.

### Building on your own computer instead

Create `keystore.properties` in the project root (it is git-ignored):

```properties
storeFile=/full/path/to/hisnulmuslim-upload.jks
storePassword=...
keyAlias=upload
keyPassword=...
```

Then run `./gradlew bundleRelease`. The bundle is at `app/build/outputs/bundle/release/app-release.aab`.

## 3. Play Console checklist

1. Create the app in Play Console. Choose **App**, **Free**, and your default language.
2. Keep **Play App Signing** on (the default). Google holds the final signing key, and your key above is only the upload key.
3. **Privacy policy:** use the public link to `PRIVACY.md`, after you replace `[YOUR CONTACT EMAIL]` in it.
4. **Data safety:** answer that the app **does not collect or share user data**. Location is processed only on the device, which Google's Data safety definitions do not count as "collected" (data has to leave the device to count). Because nothing is collected, the follow-up questions (encryption, deletion requests) do not apply.
5. **Permissions declarations:** if Play Console asks about the exact-alarm permission, explain that the app's core reminders fire at each prayer time, which must be on the minute. Reminders still work, a few minutes less precisely, if the user does not allow it.
6. **Content rating:** complete the questionnaire (reference app, no violence, no user interaction).
7. **Target audience:** choose the age groups. The app is suitable for all ages.
8. **Store listing:** the text is in `store/listing/`. You also need a 512 × 512 icon, a 1024 × 500 feature graphic and at least 2 phone screenshots.
9. **New personal accounts:** run a **closed test** with at least 12 testers who stay opted in for 14 days in a row, then apply for production access.

## 4. Each new version

Increase `versionCode` (and usually `versionName`) in `app/build.gradle.kts`. Play rejects a bundle whose `versionCode` it has already seen.
