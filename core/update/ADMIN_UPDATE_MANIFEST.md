# Admin update manifest

SkyTube can read either the existing GitHub Releases API response or a small JSON manifest hosted by an admin-controlled HTTPS endpoint. Set the endpoint at build time with the Gradle property `updateApiUrl`:

```bash
./gradlew :app:assembleRelease -PupdateApiUrl=https://updates.example.com/skytube/latest.json
```

The manifest must contain a newer `versionCode` and an HTTPS APK URL. Example:

```json
{
  "versionCode": 18,
  "versionName": "2.0.18",
  "changelog": "Improved playback and stability.",
  "apkUrl": "https://updates.example.com/skytube/SkyTube-2.0.18.apk",
  "apkSize": 73400320,
  "sha256Url": "https://updates.example.com/skytube/SkyTube-2.0.18.apk.sha256",
  "pageUrl": "https://updates.example.com/skytube/releases/18",
  "mandatory": false
}
```

`versionCode`, `versionName`, `changelog`, `apkUrl`, `apkSize`, `sha256Url`, and `pageUrl` are supported. `versionName` and `pageUrl` may be omitted; `mandatory` defaults to `false`. When `mandatory` is `true`, the update sheet does not offer Later or Skip and cannot be dismissed before starting the update.

The APK is still checked before installation: its SHA-256 is verified when `sha256Url` is provided, its package name must match SkyTube, its version must be newer, and its signing certificate must match the installed app. The endpoint and APK must use HTTPS in production, and the admin must never publish an APK signed with a different key.

The app does not upload APKs or provide an admin panel. The admin panel/backend only needs to upload the signed APK, publish the JSON file, and update the manifest atomically so users never receive a half-written response.
