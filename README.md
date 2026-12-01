# مبدل آفلاین Ren’Py برای اندروید

> تصحیح اعتبارسنجی تاریخی: مرحلهٔ SDK در runهای قدیمی به‌علت نبود pipefail می‌توانست خطا را پنهان کند؛ سبزبودن آن به‌تنهایی اثبات اجرای موفق SDK نیست. اصلاح fail-fast و رفع خطای `renpy.exports.parser` اکنون در [run 46414345204](https://github.com/Mamaliayda/Data/actions/runs/46414345204) تأیید شده است؛ فایل `sdk-verified.json` پس از همهٔ assertها ایجاد شده است. این نتیجه جایگزین ادعاهای SDK قدیمی است.


### بررسی بستهٔ نصب روی Android 16 — نتیجهٔ جدید

[APK بررسی‌شده](https://github.com/Mamaliayda/Data/actions/runs/46731344209/artifacts/15533691316) · [run سبز](https://github.com/Mamaliayda/Data/actions/runs/46731344209).

همان APK آپلودشده، پس از download-artifact و تطبیق SHA256، روی امولاتور API36 (Android16) و API30 نصب و باز شد؛ برخلاف تست‌های قدیمی، فایل نصب اولیه در job امولاتور دوباره ساخته نشده است. امضای v2 با apksigner، صحت ZIP، badging/ABIهای ARM64 و x86_64 و هم‌ترازی ZIP برای صفحهٔ 16KB تأیید شد. بررسی ZIP alignment به معنی تأیید همهٔ ELFها یا اجرای ARM64/16KB واقعی نیست. آزمون‌های پل روی API30 جداگانه بعد از ثبت نصب artifact اجرا شدند.

SHA256 APK داخل ZIP:
`4997eeb70fb5f10b80875200ad90fa1c2ea87e5cd23427ba98366cf07ef2cb69`

artifact APK اکنون فایل `.sha256` هم دارد. گزارش کامل شامل `apk-signature.txt`، `apk-alignment.txt`، `apk-badging.txt` و `apk-receipt.json` در build-test-reports است. گزارش نصب و نسخه/ABI/page size امولاتور در emulator-test-reports-api-36 و api-30 قرار دارد.

این بررسی خطای نصب Xiaomi 11T Pro کاربر را بازتولید نکرد. ادعای «مشکل گوشی/دانلود» یا «ایراد نصب روی گوشی رفع شد» نداریم؛ برای تشخیص باقی‌مانده، خود APK دریافتی یا کد دقیق PackageInstaller/ADB نیاز است. سازگاری با ROM خاص Xiaomi و سخت‌افزار ARM64 روی دستگاه واقعی هنوز تأیید نشده است. نسخهٔ برنامه همچنان 0.2.0-parser2 است؛ در این تغییر فقط مسیر اعتبارسنجی بسته گسترش یافته است.

### نسخهٔ قابل تشخیص برای گزارش تکراری parser

**[دانلود APK نسخهٔ 0.2.0-parser2](https://github.com/Mamaliayda/Data/actions/runs/46723758660/artifacts/15528381085)** — [run تأییدشده](https://github.com/Mamaliayda/Data/actions/runs/46723758660).

نام نسخه باید بالای صفحهٔ خانه `0.2.0-parser2` باشد؛ همهٔ نسخه‌های قبلی 0.1.0 بودند. خطای بدون پیشوند `parser2-exports-fix` از bridge این نسخه صادر نمی‌شود. در این نسخه exports.parser علاوه بر bootstrap در هر ورود به کامپایل متصل می‌شود و traceback کامل در گزارش ثبت می‌شود. ۱۴ تست Python، دو تست JVM، آزمون SDK سخت‌گیرانه و پنج instrumentation موفق بودند.

از روی پیام کوتاه تکراری نمی‌توان نصب APK قدیمی را قطعی دانست. ابتدا برنامه را کامل ببندید و APK جدید را نصب کنید، نسخهٔ خانه را بررسی کنید؛ اگر نصب با تداخل امضا شکست خورد، پس از حفظ خروجی‌ها نسخهٔ قبلی را حذف کنید (مجوزهای SAF و تنظیمات اپ پاک می‌شود). اگر همین خطا روی نسخهٔ مشخص‌شده ماند، traceback گزارش شامل `parser2-exports-fix` و خود فایل/قطعهٔ مربوط به call/show screen برای بازتولید لازم است. فایل کامل کاربر هنوز دریافت نشده است.

پروژه Kotlin / Compose Material 3، minSdk 26 و targetSdk 34. رابط فارسی RTL با فونت Vazirmatn. تبدیل واقعی توسط unrpyc v2.0.3، کپی‌شده در `app/src/main/assets/python/unrpyc` از commit `3ae8334` انجام می‌شود. مجوز اصلی بدون تغییر نگه داشته شده است. برنامه مجوز اینترنت ندارد.

**وضعیت جدید: دیکامپایل و کامپایل آزمایشی Ren’Py 8.3.7، آزمون اجرای خروجی با SDK اصلی و تست Chaquopy روی امولاتور سبز هستند. تست کامل مسیرهای SAF و رابط کاربری هنوز انجام نشده است.**

**آخرین APK با رفع خطای `renpy.exports.parser`:** [دانلود app-debug](https://github.com/Mamaliayda/Data/actions/runs/46414345204/artifacts/15375654223) · [run سبز با اعتبارسنجی سخت‌گیرانهٔ SDK و امولاتور](https://github.com/Mamaliayda/Data/actions/runs/46414345204). لینک‌های قدیمی پایین صفحه تاریخچهٔ نسخه‌های پیشین‌اند.

## ساخت

پیش‌نیازها: JDK 17، Android SDK Platform 34 و build tools، Python 3.10 روی سیستم ساخت، دسترسی اینترنت به Google Maven / Maven Central / Gradle برای ساخت اولیه.

```sh
# local.properties (مسیر SDK خودتان): sdk.dir=/path/to/Android/Sdk
chmod +x gradlew
./gradlew assembleDebug
# app/build/outputs/apk/debug/app-debug.apk
./gradlew connectedDebugAndroidTest
```

Chaquopy 17.2.0، Python 3.10، AGP 8.7.3 و Gradle 8.9 تنظیم شده‌اند. در صورت پیدا نشدن Python هم‌نسخه، Python 3.10 را روی PATH نصب یا `buildPython("/path/to/python3.10")` را در `chaquopy.defaultConfig` تنظیم کنید. ABIهای arm64-v8a و x86_64 در این نسخه تنظیم شده‌اند؛ ARM 32-bit عرضه نمی‌شود.

ساخت محلی sandbox با نبود Java متوقف می‌شود؛ ساخت به GitHub Actions منتقل شده است. اولین ساخت سبز: [run 46396712917](https://github.com/Mamaliayda/Data/actions/runs/46396712917). این run پیش از اصلاح fallback اندرویدی بود؛ برای دانلود نسخهٔ اصلاح‌شده از run تأییدشدهٔ زیر استفاده کنید.

## استفاده

۱. در خانه، چند فایل rpyc، ZIP یا یک پوشه را انتخاب کنید. پوشه‌ها بازگشتی پیمایش می‌شوند.
۲. پوشهٔ خروجی مجزا انتخاب کنید. مسیرهای نسبی پوشه / ZIP حفظ می‌شوند. برای فایل‌های تکی، نام اصلی استفاده می‌شود. نام‌های تکراری تابع گزینهٔ بازنویسی هستند.
۳. تنظیمات شامل بازنویسی، try-harder، گنجاندن tl و init-offset است. try-harder حالت بازیابی فایل‌های غیرمعمول است، نه تضمین موفقیت.
۴. شروع کنید؛ سرویس foreground به صورت سریال روی IO کار می‌کند. صفحهٔ پردازش شمارنده‌ها، خطاها و خروجی‌های موفق را نشان می‌دهد. دسترسی اعلان در Android 13+ پیشنهاد می‌شود؛ رد کردن آن مانع اجرای foreground service نیست.
۵. پیش‌نمایش با هایلایت ساده، اشتراک و ذخیرهٔ مجدد در دسترس است. پیش‌نمایش حداکثر ۱۰۰هزار نویسه دارد؛ فایل ذخیره‌شده کامل است.

## دامنه و محدودیت‌ها

- دیکامپایل Ren’Py 6.18–8.x طبق پشتیبانی upstream؛ فقط نمونه‌های 8.2 در این پروژه آزمایش شده‌اند. پیش از 6.99.10 گزینه init-offset را خاموش کنید. Ren’Py 7/Python 2 ممکن است هشدار یا خطا بدهد.
- کامپایل اکنون به‌صورت **آزمایشی و محدود به Ren’Py 8.3.7** فعال است؛ جزئیات و موارد ردشده در بخش کامپایل پایین آمده است. تاریخچهٔ امکان‌سنجی در [NOTES.md](NOTES.md) است.
- ساختار MVVM: ViewModel انتخاب‌ها و StateFlow گزارش را به Compose می‌دهد؛ سرویس مالک کار طولانی است؛ پل JSON تنها API تبدیل است. مجوزهای URI برای دسترسی ماندگار درخواست می‌شوند.
- صف کار و گزارش فقط در حافظه هستند؛ پس از kill شدن پردازش یا ریبوت، ادامهٔ خودکار ندارند. فایل‌های ذخیره‌شده باقی می‌مانند. گزارش حداکثر ۴۰۰ ورودی دارد. پیش‌نمایش‌ها در cache هستند و با شروع کار بعدی پاک می‌شوند.
- حداکثر هر ورودی ۳۲ MiB، مجموع staging تا ۲۵۶ MiB، ۳۰۰۰ فایل، ۱۰۰۰۰ ورودی ZIP و عمق ۶۴ پوشه. مسیر traversal رد می‌شود. این محدودیت‌ها sandbox کامل برای فایل خصمانه نیستند؛ pickle فشرده یا ZIP بسیار بدخواهانه همچنان می‌تواند منابع زیادی مصرف کند. فقط فایل‌های قابل اعتماد استفاده کنید. لغو فوری یا محدودیت سخت حافظه برای موتور Python پیاده نشده است.
- خطاهای فایل در مرحلهٔ تبدیل شمارندهٔ شکست را افزایش می‌دهند؛ خطاهای پیمایش/استخراج در گزارش ورودی ثبت می‌شوند و جزو شمارندهٔ فایل‌های تبدیل‌شده نیستند.
- اجرای اولیه و پل Chaquopy روی امولاتور API 30 تأیید شده؛ تست تعاملی SAF، اعلان Android 14، کار طولانی پس‌زمینه، RTL و اشتراک و همچنین گوشی فیزیکی هنوز تأیید نشده‌اند.

## تست‌های اجراشده

```sh
python3 -m unittest discover -s tests -v
```

مجموع تست‌های Python با رگرسیون screen و call/show screen اکنون ۱۳ است: چهار تست دیکامپایل و نه تست کامپایل/امنیت/نحو. تست‌های JVM و instrumentation جداگانه در CI اجرا می‌شوند؛ لینک نتیجهٔ هر نسخه پایین آمده است. این تست‌ها جای اجرای Chaquopy روی اندروید را نمی‌گیرند. تست instrumentation قرارداد JSON، ورودی خراب و دو نمونهٔ واقعی Ren’Py در `app/src/androidTest` قرار دارد. نتیجهٔ اجرای Android در بخش CI ثبت می‌شود.

## مشکلات رایج

- `JAVA_HOME` تنظیم نیست: JDK 17 نصب و مسیر را تنظیم کنید.
- resolve نشدن plugin یا dependency: اتصال به مخازن Gradle، Google و Maven Central لازم است (فقط هنگام ساخت، نه اجرای برنامه).
- Permission denied: پوشه را دوباره با SAF انتخاب کنید؛ کارت حافظه یا provider ممکن است نوشتن را نپذیرد.
- خطای header/pickle یا کلاس ناشناخته: فایل خراب، مبهم‌سازی‌شده یا نسخه ناسازگار است؛ try-harder را امتحان کنید. بازیابی سورس کامل، کامنت‌ها و قالب‌بندی اولیه تضمین نمی‌شود.

## مجوزها

unrpyc: MIT، © 2012–2024 Yuri K. Schlesner، CensoredUsername، Jackmcbarn. نمونه‌های تست: © Tom Rothamel، مجوز در `tests/fixtures/LICENSE`. فونت Vazirmatn: SIL OFL، متن مجوز در assets. متن MIT و سازندگان در صفحهٔ درباره نمایش داده می‌شود.

«فقط برای بازی‌های خودت یا پروژه‌هایی که اجازه‌ی تغییرشان را داری (مود، ترجمه، بازیابی سورس) استفاده کن.»

## GitHub Actions و دریافت APK

Workflow در `.github/workflows/build.yml` فقط با push همین برنچ و `workflow_dispatch` اجرا می‌شود. برنچ main تغییر نمی‌کند. runner اوبونتو، Temurin 17، Python 3.10 و Android SDK 34 را نصب می‌کند. ترتیب تست‌ها: pytest، `testDebugUnitTest` و `assembleDebug`.

در [صفحهٔ Actions](https://github.com/Mamaliayda/Data/actions/workflows/build.yml)، آخرین اجرای سبز همین برنچ را باز کنید. پایین صفحه در **Artifacts**:
- `app-debug`: ZIP حاوی `app-debug.apk` (پس از ورود به GitHub دانلود کنید).
- `build-test-reports`: JUnit XML پایتون، گزارش JVM و لاگ Gradle.
- `emulator-test-reports`: گزارش instrumentation، `launch.txt`، `pid.txt`، `logcat.txt` و `crash.txt`، فقط اگر job امولاتور اجرا شود.

برای امولاتور: Run workflow → برنچ `arena/ae3e68ff-data` → گزینهٔ `emulator` را فعال کنید. job جدا روی Android API 30 / x86_64 اپ را نصب می‌کند، `adb shell am start -W` می‌زند، زنده‌بودن پردازش را بررسی و سپس تست‌های Chaquopy را اجرا می‌کند. موفقیت آن به معنی تست کامل UI، SAF یا دستگاه فیزیکی نیست.

Wrapper کامل (از Gradle v8.9.0) شامل `gradlew`، `gradlew.bat`، JAR و properties داخل Git ثبت شده؛ نیازی به Gradle از پیش نصب‌شده نیست. روی ویندوز `gradlew.bat assembleDebug` اجرا کنید.

اصلاح سازگاری vendor: در `unrpyc.py`، fallback موجود multiprocessing علاوه بر ImportError، OSError را هم می‌گیرد؛ روی Android فقدان sem_open در زمان ساخت Lock رخ می‌دهد. این تغییر با تست رگرسیون پوشش داده شده است.

### نتیجهٔ تأییدشدهٔ CI — ۲۰۲۶/۱۱/۳۰

[اجرای سبز شامل build و emulator: 46399648125](https://github.com/Mamaliayda/Data/actions/runs/46399648125)، commit `dc50178`:

- pytest: چهار تست (دو fixture واقعی در یک تست پارامتری unittest، فایل خراب/مفقود، try-harder و رگرسیون sem_open).
- JVM: `testDebugUnitTest` موفق (دو تست Options/Progress).
- `assembleDebug` موفق.
- Android API 30 / x86_64: نصب و `am start`، بررسی PID، سپس سه تست instrumentation (قرارداد JSON، ورودی خراب، تبدیل question و tutorial با Chaquopy) موفق؛ بررسی crash buffer در اسکریپت خطای fatal پیدا نکرد.

دانلود مستقیم artifactهای همین اجرای سبز (ZIP):
- [APK debug](https://github.com/Mamaliayda/Data/actions/runs/46399648125/artifacts/15367839522)
- [گزارش build و تست‌ها](https://github.com/Mamaliayda/Data/actions/runs/46399648125/artifacts/15367859538)
- [گزارش امولاتور و logcat](https://github.com/Mamaliayda/Data/actions/runs/46399648125/artifacts/15368464541)

Artifactها دائمی نیستند و تابع retention مخزنند؛ اگر منقضی شدند workflow را روی همین برنچ دوباره اجرا کنید. APK دیباگ است و امضای انتشار ندارد. این اجرای قدیمی فقط دیکامپایل را آزمایش کرده بود؛ وضعیت کامپایل جدید در بخش بعد آمده است. سازگاری با همهٔ نسخه‌های Ren’Py ادعا نمی‌شود.

## کامپایل آزمایشی آفلاین — جدید

در خانه حالت «کامپایل» را انتخاب کنید، سپس فایل‌های `.rpy` یا پوشه (و در صورت نیاز ZIP سورس‌ها) و پوشهٔ خروجی را مشخص کنید. با «بررسی نحو و کامپایل»، syntax check قبل از نوشتن خروجی انجام می‌شود؛ خطاهای نحوی همراه فایل و شماره خط در گزارش می‌آیند. حفظ مسیر، بازنویسی اختیاری، ذخیره و اشتراک برای خروجی باینری `.rpyc` نیز اعمال می‌شوند. پیش‌نمایش متنی فایل باینری ارائه نمی‌شود.

- **تنها هدف: Ren’Py 8.3.7.25031702.** هدف ۷ یا سایر نسخه‌های ۸ عرضه نمی‌شود؛ عوض‌کردن pickle protocol برای سازگاری کافی نیست.
- parser/lexer/AST و translation restructuring واقعی از سورس MIT همین نسخه همراه برنامه هستند؛ رابط گرافیک/صدا با stubهای غیرقابل اجرا جایگزین شده‌اند. هیچ SDK یا دانلودی هنگام کار اپ لازم نیست. `future==1.0.0` هنگام ساخت در APK بسته‌بندی می‌شود.
- پشتیبانی فعلی: define/default، label/dialogue، menu، if/while، jump/call/return، Python معمولی، image/transform/ATL، scene/show/hide/with و دستورات استاندارد ثبت‌شدهٔ music/sound/window/pause/show-call-hide screen. تعریف screen استاندارد SL2 نیز اکنون فعال است: add/button/frame، متن، containerها، if/for/use، Python داخل screen، propertyها و prefixهای استاندارد سبک از parser اصلی ثبت می‌شوند.
- **پشتیبانی‌نشده:** تعریف style مستقل، layeredimage، testcase، python early و دستورهای سفارشی که نیاز به اجرای کد ثبت‌کنندهٔ بازی دارند. این‌ها یا نحو نامعتبر با خطای صریح رد می‌شوند؛ هیچ خروجی موفق ساختگی نوشته نمی‌شود.
- هدف بررسی نحوی Python، دستور زبان 3.9 سازگار با SDK 8.3.7 است؛ Python ورودی هیچ‌وقت در کامپایلر اجرا نمی‌شود. صحت منطقی، وجود فایل‌های صوتی/تصویری یا labelهای فایل‌های دیگر، lint کل بازی و اجرای نهایی بازی در اپ بررسی نمی‌شوند.
- حداکثر سورس هر فایل ۲ MiB؛ خروجی RPYC2 با slotهای ۱ و ۲، pickle protocol 2 و digest سورس نوشته می‌شود. در شکست کامپایل خروجی قبلی حذف نمی‌شود. منابع `.rpyc` را ابتدا در کپی پروژه و با SDK هدف امتحان کنید.
- کتابخانه‌های renpy جعلی unrpyc و parser واقعی هنگام فراخوانی سریال به‌صورت جداگانه فعال و سپس بازگردانده می‌شوند؛ تست رفت‌وبرگشت چندباره برای پیشگیری از تداخل نام‌ها وجود دارد.

### اعتبارسنجی کامپایل

تست‌های Python شامل تبدیل رفت‌وبرگشت، جابه‌جایی دو موتور، خطای نحو/شماره خط، label تکراری، Python جدیدتر از هدف، موارد پشتیبانی‌نشده، عدم اجرای Python ورودی و حفظ خروجی قبلی هستند.

CI علاوه بر این SDK اصلی 8.3.7 را دانلود می‌کند، با کامپایلر برنامه فایل می‌سازد، **سورس را حذف می‌کند** و SDK را زیر Xvfb اجرا می‌کند. اجرای label/call/if/while، Python و دیالوگ بدون تعامل و بارگذاری ATL باید موفق و marker ساخته شود؛ hash خروجی باید بدون بازنویسی توسط SDK ثابت بماند. گزارش در `sdk-execution.txt` و `sdk-validation.log` داخل artifact تست‌ها است. این یک سناریوی واقعی است، نه تضمین همهٔ اسکریپت‌ها.

تست instrumentation جدید نیز روی Chaquopy کامپایل، دیکامپایل و جابه‌جایی چندبارهٔ دو موتور را اجرا می‌کند.

### نتیجهٔ سبز نسخهٔ شامل کامپایل

[Run 46403060155](https://github.com/Mamaliayda/Data/actions/runs/46403060155)، commit `a3c165f`: هر سه job موفق. ۹ تست Python، دو تست JVM، آزمون اجرای خروجی بدون سورس توسط SDK اصلی، assembleDebug و چهار تست instrumentation روی API 30 / x86_64 موفق‌اند. تست جدید Android، کامپایل و دیکامپایل را دو بار در همان VM اجرا می‌کند و خطای نحو را نیز می‌آزماید.

- [APK جدید شامل کامپایل](https://github.com/Mamaliayda/Data/actions/runs/46403060155/artifacts/15370072943)
- [گزارش‌ها و اجرای SDK](https://github.com/Mamaliayda/Data/actions/runs/46403060155/artifacts/15371776268)
- [تست Android و logcat](https://github.com/Mamaliayda/Data/actions/runs/46403060155/artifacts/15370093273)

این نتیجه مربوط به زیرمجموعهٔ مستندشده است، نه پشتیبانی همهٔ دستورات یا نسخه‌ها. در آن اجرای قدیمی screen فعال نبود؛ اصلاح Screen Language در بخش جدید پایین ثبت شده است. layeredimage/python early و Ren’Py 7 همچنان فعال نیستند.

## اصلاح خطای Screen Language در x-menus.rpy

خطای `'add'/'button'/'frame' is not a ... valid child` و خطای `$ rows = ...` از parser ناقص نسخهٔ اولیه بود: آن نسخه تعریف screen را پشتیبانی نمی‌کرد، نه اینکه تصاویر یا این دستورها نادرست باشند. اکنون ماژول‌های اصلی `slproperties` و `sldisplayables` همراه `slparser.init()` ثبت می‌شوند. ارجاع displayableها با نام واقعی ماژول/تابع موتور pickle می‌شود؛ کلاس‌های موقت کامپایلر در خروجی قرار نمی‌گیرند.

فایل `tests/fixtures/screen-menus.rpy` نمونهٔ بازتولید قطعات گزارش‌شده است، **نه فایل کامل کاربر**. شامل add تصویر و EXTRAS_BG، button/frame، grid، for، use، propertyهای سبک و `$ rows = max(1, (len(items) + 6) // 7)` است.

[اجرای سبز اصلاح screen: 46407748906](https://github.com/Mamaliayda/Data/actions/runs/46407748906)، commit `c2f79f9`:
- ۱۱ تست Python، دو تست JVM و assembleDebug موفق.
- SDK اصلی، RPYC screen را بدون وجود سورس اجرا کرد؛ screen نمایش داده شد و timer از طریق Return مقدار rows=2 را برگرداند. hash فایل تغییری نکرد.
- پنج تست instrumentation API 30 / x86_64 موفق، از جمله کامپایل و دیکامپایل نمونهٔ screen با Chaquopy.
- [APK اصلاح‌شده](https://github.com/Mamaliayda/Data/actions/runs/46407748906/artifacts/15373392203)
- [گزارش build و اجرای SDK](https://github.com/Mamaliayda/Data/actions/runs/46407748906/artifacts/15373686597)
- [گزارش اندروید و logcat](https://github.com/Mamaliayda/Data/actions/runs/46407748906/artifacts/15372917719)

آزمایش کل x-menus.rpy بدون دریافت خود فایل ممکن نبوده است. وابستگی‌های بازی، تعریف style مستقل، SL سفارشی، layeredimage و هدف‌های غیر از 8.3.7 همچنان خارج از دامنه‌اند. نبود تصاویر در زمان اجرای بازی باید جداگانه رفع شود؛ کامپایل فایل‌های تصویر را بسته‌بندی نمی‌کند.

اگر نصب APK debug جدید با خطای تداخل امضا متوقف شد، نسخهٔ قبلی debug را حذف و دوباره نصب کنید؛ runnerهای مختلف ممکن است کلید debug متفاوت داشته باشند. حذف اپ تنظیمات و مجوزهای SAF را پاک می‌کند؛ خروجی‌های پوشهٔ انتخابی را پیش از حذف محفوظ نگه دارید.

## رفع خطای x-script.rpy: renpy.exports.parser

callback استاندارد show/call screen در `000statements` باید به `renpy.parser.parse_arguments` دسترسی داشته باشد. لایهٔ سازگاری این ارجاع را نداشت؛ اکنون `exports.parser` به parser واقعی متصل است. تست شروع سرد Python و show/call با positional/keyword arguments و فرم `expression ... pass (...)` اضافه شد. تست Android نیز همین دستورها را قبل از دیکامپایل بررسی می‌کند.

**نتیجهٔ معتبر جدید:** [run 46414345204](https://github.com/Mamaliayda/Data/actions/runs/46414345204)، commit `7b999e3`، هر سه job سبز: ۱۳ تست Python، دو JVM، پنج instrumentation، assembleDebug و آزمون SDK با pipefail و receipt اجباری. SDK از خروجی بدون سورس show/hide/call screen را اجرا کرد، screen مقدار ۲ را برگرداند و فایل RPYC تغییر نکرد. receipt تنها پس از این بررسی‌ها ساخته می‌شود.

- [APK رفع‌شده](https://github.com/Mamaliayda/Data/actions/runs/46414345204/artifacts/15375654223)
- [گزارش SDK و sdk-verified.json](https://github.com/Mamaliayda/Data/actions/runs/46414345204/artifacts/15374774963)
- [گزارش Android و logcat](https://github.com/Mamaliayda/Data/actions/runs/46414345204/artifacts/15376530935)

سورس کامل x-script.rpy ارائه نشده است؛ رفع خطای مشخص گزارش‌شده با نمونهٔ مستقل تأیید شده، نه صحت همهٔ محتوای فایل کاربر. هدف همچنان فقط Ren’Py 8.3.7 است.
