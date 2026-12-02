# SkyTube বিজ্ঞাপন ইন্টিগ্রেশন — অডিট ও টেস্ট রিপোর্ট

**অডিট তারিখ:** ২ ডিসেম্বর ২০২৬  
**নেটওয়ার্ক:** Adsterra (ব্যবহারকারীর দেওয়া একমাত্র নেটওয়ার্ক)  
**ইন্টিগ্রেশন branch:** `manus/adsterra-integration-20261202`  
**সফল CI revision:** `52c34dc`
**সীমা:** এই কাজ feature branch-এ হয়েছে; `main`-এ merge/push করা হয়নি।

## সারাংশ

এই project-এ দেওয়া পাঁচটি `/22/` resource-কে website-format iframe/JavaScript banner tag হিসেবে চিহ্নিত করা হয়েছে—native Android SDK ad unit হিসেবে নয়। বর্তমানে app-এর Android সংস্করণে এগুলোর জন্য সীমিত, নির্দিষ্ট মাপের WebView slot যোগ হয়েছে। Smartlink URL-টি স্পষ্টভাবে “Sponsored” চিহ্নিত card-এ রাখা হয়েছে এবং কেবল card-এ user tap করলে খোলে। `/21/`, `/1/`, `/14/` এবং আলাদা URL script-গুলোকে যাচাইকৃত native Android integration বা নিরাপদ, অনুমোদিত in-app placement হিসেবে প্রমাণ করা যায়নি; তাই সেগুলো চালানো হয়নি।

## ব্যবহারকারীর দেওয়া resource inventory

| Resource | দেওয়া identifier / URL | Format ও integration যাচাই | বর্তমান অবস্থা |
|---|---|---|---|
| Banner | `ce38e63807d8f5921bc151a023db0e41` — `https://bellnewyork.org/22/ce38e63807d8f5921bc151a023db0e41` (160×300) | `/22/` script + `atOptions`; web iframe tag | সংজ্ঞায়িত, default বন্ধ; app-এ উপযুক্ত sidebar/rail slot নেই |
| Banner | `7f5602a2a2c0bb62422bab56c67a0072` — `https://bellnewyork.org/22/7f5602a2a2c0bb62422bab56c67a0072` (160×600) | web iframe tag | সংজ্ঞায়িত, default বন্ধ; সরু 160dp rail নেই এবং অতিরিক্ত ad density এড়ানো হয়েছে |
| Banner | `9a0a1098a7a698d96e4d6b1d8b5161ca` — `https://bellnewyork.org/22/9a0a1098a7a698d96e4d6b1d8b5161ca` (300×250) | web iframe tag | চালু; Home-এর content feed-এ সীমিত inline card |
| Banner | `739830531103bebd55e64c2eaec82f63` — `https://bellnewyork.org/22/739830531103bebd55e64c2eaec82f63` (320×50) | web iframe tag | চালু; Home screen shortcut row-এর নিচে mobile banner |
| Banner | `d43b48340b099bc3d79076de4985bc01` — `https://bellnewyork.org/22/d43b48340b099bc3d79076de4985bc01` (728×90) | web iframe tag | চালু; Home screen-এ উপলব্ধ width কমপক্ষে 728dp হলে leaderboard; switch বন্ধ/অযোগ্য হলে 320×50 fallback |
| Script/container | `https://bellnewyork.org/21/8e21fe02bc87e2d3937d33a622271473` এবং container `container-8e21fe02bc87e2d3937d33a622271473` | browser script/container; account-এর নির্দিষ্ট format ও Android SDK provenance যাচাই হয়নি | disabled/ব্যবহৃত নয়; in-app native ad হিসেবে চালানো হয়নি |
| Script | `https://accountut.com/1/196674749ad2c20e6d447dfa9cb2d5ff` | URL path দেখে popunder-like হতে পারে, কিন্তু exact product/publisher authorization ও Android WebView compatibility যাচাই হয়নি | disabled; auto-open, hidden tab/window বা redirect এড়াতে চালানো হয়নি |
| Script | `https://bellnewyork.org/14/42f716b2e9217c5bf22c55465399bf89` | opaque web script; returned behavior, supported placement ও app compatibility যাচাই হয়নি | disabled; arbitrary native screen-এ inject করা হয়নি |
| Direct URL | `https://ardance.org/4/d5c883ee8a827c8bf1fc099b732d2a29` | user-tapped Smartlink/direct-link landing URL; visual banner বা native SDK নয় | চালু; “Sponsored” card-এ tap করলে `openUrl` callback দিয়ে খোলে |

## সক্রিয় format ও screen-by-screen placement

| SkyTube screen / flow | Ad format | Placement / user interaction | Cap বা শর্ত |
|---|---|---|---|
| Home (সাইট shortcut row-এর নিচে) | 320×50 banner | ছোট mobile-width slot; `Ad` label-সহ | `mobileBanner320x50Enabled` এবং network master switch চালু হতে হবে |
| Home (একই slot, wide layout) | 728×90 leaderboard | slot width ≥728dp হলে preferred | আলাদা switch; disabled হলে 320×50-এ fallback |
| Home YouTube content feed | 300×250 inline banner | feed grid-এ পূর্ণ-প্রস্থ ad card | প্রতি ৮টি content item-এর পরে, সর্বোচ্চ ৫টি slot (সর্বোচ্চ ৪০ items পর্যন্ত) |
| Search results | Smartlink Sponsored card | list-এ label-সহ card; কেবল card tap-এ link খোলে | প্রতি ১০টি result-এর পর, সর্বোচ্চ ৩টি card |
| Shorts/Reels feed | Smartlink Sponsored card | content item-এর মাঝখানে স্পষ্ট card; swipe বা scroll-এ link auto-open নয় | প্রতি ১০টি item-এর পর, সর্বোচ্চ ৩টি card |
| অন্য screens—video detail, download, download start/complete, app launch, back/exit | কোনো ad যোগ করা হয়নি | এই code change-এ এসব screen-এ ad placement নেই | unsupported SDK/format, disruption ও user-control ঝুঁকি এড়ানো হয়েছে |

Search/Shorts card-এর “tap” হলো ইচ্ছাকৃত user action; feed impression, app launch, back navigation বা download event নিজে থেকে URL খোলে না।

## Central AdManager, caps ও WebView isolation

`AdManagerConfig`-এ Adsterra master switch, পাঁচটি banner-size switch, Smartlink এবং unsupported format-গুলোর পৃথক switch রয়েছে। `AdManager`-এর format gate সব placement-এ একই config প্রয়োগ করে। Default-এ 320×50, 300×250, 728×90 এবং Smartlink on; 160×300 ও 160×600 এবং native/native advanced/interstitial/rewarded/app-open/video/popunder/social-bar/in-page-push/push notification off। App-config reset বা per-format off হলে placement দেখানো হয় না।

Banner-এর supplied JavaScript শুধু banner slot-এর নিজস্ব Android `WebView`-এ চলে। WebView-এ multiple window ও JavaScript-initiated window নিষ্ক্রিয়; file/content access ও mixed content বন্ধ; JavaScript bridge প্রকাশ করা হয়নি। Main-frame external navigation-এ platform gesture এবং শেষ user-touch থেকে ৩ সেকেন্ডের মধ্যে touch না থাকলে তা আটকানো হয়। Ad link app-এর ভিতরে hijack না করে Android `ACTION_VIEW`-এ পাঠানো হয়। Desktop actual renderer no-op।

**Caching/error/fallback সীমাবদ্ধতা:** ad network-ээс native SDK, preload/cache API, retry/error callback, house-ad fallback বা দ্বিতীয় network দেওয়া হয়নি। അതിനാല് app-level ad cache/retry/fallback নেই; WebView/network-এর স্বাভাবিক loading/cache behavior-কে verified caching ধরে নেওয়া যাবে না। Offline/failed script-এ app content/ভিডিও চালু থাকা উচিত, তবে slot ফাঁকা বা না-লোড হওয়া device test দিয়ে যাচাই হয়নি। Screen capture/device-level responsive যাচাইও হয়নি।

## বাকি format কেন চালু হয়নি

| Requested format | সিদ্ধান্ত | Technical/policy reason |
|---|---|---|
| Native / Native Advanced | Disabled | সরবরাহ করা resource-এ Android native ad SDK, native rendering API, asset schema বা click/impression lifecycle নেই; web script-কে native ad হিসেবে রূপান্তর করা হয়নি। |
| Interstitial / App Open / Exit / Back / download-start full-screen | Disabled | এই network-এর যাচাইকৃত Android SDK/unit ও frequency/lifecycle callbacks নেই; অনাকাঙ্ক্ষিত বা পুনরাবৃত্ত full-screen interruption এড়ানো হয়েছে। |
| Rewarded video | Disabled | reward callback, completion validation এবং supplied rewarded SDK/unit নেই। |
| Video / native video / VAST | Disabled | VAST tag বা app-compatible player/SDK/resource দেওয়া হয়নি; supplied banner HTML-কে video ad হিসেবে ব্যবহার করা যায় না। |
| Pop-up / Pop-under / On-click | Disabled | `/1/` ও `/14/` script-এর সঠিক product ও compatible app experience যাচাই করা হয়নি। Background window, unexpected redirect, deceptive/ad-click risk থাকায় auto-trigger করা হবে না। |
| Social Bar | Disabled | website script হিসেবে সম্ভাব্য format; Android native SDK বা user-controlled, app-contained placement যাচাই হয়নি। |
| In-page Push | Disabled | browser in-page format-কে Android push notification নয়; app-ready SDK/unit ও consent flow নেই। |
| Push notification ad | Disabled | explicit supported SDK, permission/consent flow, frequency control ও notification content governance নেই। |
| 160×300 / 160×600 tall banner | Disabled | mobile layout-এ side rail নেই; narrow tall units content ঢেকে দিতে পারে; উপলব্ধ suitable placement নেই। |
| Smartlink auto-open | Disabled | URL কেবল explicit sponsored-card tap-এ খোলে; forced click/automatic redirect করা হয় না। |

এই সিদ্ধান্তগুলো Google Play ও network policy compliance-এর চূড়ান্ত নিশ্চয়তা নয়। Public source-এ script/key রাখার অনুমোদন, সংশ্লিষ্ট publisher account-এর ownership, privacy/consent duties এবং network terms release-এর আগে মালিককে যাচাই করতে হবে।

## Central switches ও tests

`AdManagerTest.kt`-এ default allow/deny, per-format switch, master switch, feed cadence/cap এবং Smartlink cadence/cap পরীক্ষা যুক্ত আছে। CI run [46856789581](https://github.com/akashplaypoint-dot/skytube/actions/runs/46856789581)-এ `:feature:home:desktopTest` **pass** করেছে; একই run-এ debug APK/AAB build ও upload-ও pass। আলাদা aggregate suite run [46853908255](https://github.com/akashplaypoint-dot/skytube/actions/runs/46853908255)-এ test step **fail** করেছিল unrelated `:core:data:desktopTest`-এর `PromoGamesParseTest.parsesEnabledGamesAndDefaultsTheStoreUrl` test-এ: `expected:[arrow] but was:[]` (`PromoGamesParseTest.kt:18`)। শেষ সফল run-এ aggregate suite চালানো হয়নি; তাই ঐ বিদ্যমান `core:data` failure-কে fixed বলা হচ্ছে না।

সফল CI run-এ তিনটি debug APK variant তৈরি হয়েছে: arm64-v8a, armeabi-v7a, universal; এবং একটি debug AAB তৈরি/upload হয়েছে। এগুলো **debug build**, Play Store release-ready নয়। Build/test pass হওয়া মানে live ad serve/click, actual Android-device display, offline fallback, video playback বা download regression end-to-end যাচাই হয়েছে—এমন নয়; এসব device/network test করা হয়নি।

## তথ্যসূত্র

- Adsterra app monetization: https://adsterra.com/blog/app-monetization/
- Adsterra Smartlink: https://adsterra.com/smartlink-ads/
- Adsterra banner tag guide: https://adsterra.com/blog/how-to-add-ads-to-wix-website-with-ad-codes/
- Adsterra native format overview: https://adsterra.com/native-advertising/
- Adsterra Popunder overview: https://adsterra.com/popunder-ads/
- Adsterra Social Bar publisher guide: https://adsterra.com/blog/publishers-guide-to-social-bar/
- Adsterra VAST overview: https://adsterra.com/blog/monetize-website-with-vast-video-ads/
- Android WebView: https://developer.android.com/develop/ui/views/layout/webapps/webview
- Google Play Ads policy: https://support.google.com/googleplay/android-developer/answer/9857753?hl=en
- Google Play unexpected full-screen ads: https://support.google.com/googleplay/android-developer/answer/12271244?hl=en
