# مبدل آفلاین Ren’Py برای اندروید

پروژه Kotlin / Compose Material 3، minSdk 26 و targetSdk 34. رابط فارسی RTL با فونت Vazirmatn. تبدیل واقعی توسط unrpyc v2.0.3، کپی‌شده در `app/src/main/assets/python/unrpyc` از commit `3ae8334` انجام می‌شود. مجوز اصلی بدون تغییر نگه داشته شده است. برنامه مجوز اینترنت ندارد.

**وضعیت: ساخت APK و تست‌های Python/JVM در GitHub Actions موفق شده‌اند. تست کامل مسیرهای SAF و رابط کاربری هنوز انجام نشده است.**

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
- کامپایل با برچسب **به‌زودی** غیرفعال است. هیچ خروجی rpyc ساختگی تولید نمی‌شود. بررسی سه روش و دلیل تصمیم در [NOTES.md](NOTES.md) است.
- ساختار MVVM: ViewModel انتخاب‌ها و StateFlow گزارش را به Compose می‌دهد؛ سرویس مالک کار طولانی است؛ پل JSON تنها API تبدیل است. مجوزهای URI برای دسترسی ماندگار درخواست می‌شوند.
- صف کار و گزارش فقط در حافظه هستند؛ پس از kill شدن پردازش یا ریبوت، ادامهٔ خودکار ندارند. فایل‌های ذخیره‌شده باقی می‌مانند. گزارش حداکثر ۴۰۰ ورودی دارد. پیش‌نمایش‌ها در cache هستند و با شروع کار بعدی پاک می‌شوند.
- حداکثر هر ورودی ۳۲ MiB، مجموع staging تا ۲۵۶ MiB، ۳۰۰۰ فایل، ۱۰۰۰۰ ورودی ZIP و عمق ۶۴ پوشه. مسیر traversal رد می‌شود. این محدودیت‌ها sandbox کامل برای فایل خصمانه نیستند؛ pickle فشرده یا ZIP بسیار بدخواهانه همچنان می‌تواند منابع زیادی مصرف کند. فقط فایل‌های قابل اعتماد استفاده کنید. لغو فوری یا محدودیت سخت حافظه برای موتور Python پیاده نشده است.
- خطاهای فایل در مرحلهٔ تبدیل شمارندهٔ شکست را افزایش می‌دهند؛ خطاهای پیمایش/استخراج در گزارش ورودی ثبت می‌شوند و جزو شمارندهٔ فایل‌های تبدیل‌شده نیستند.
- اجرای اولیه و پل Chaquopy روی امولاتور API 30 تأیید شده؛ تست تعاملی SAF، اعلان Android 14، کار طولانی پس‌زمینه، RTL و اشتراک و همچنین گوشی فیزیکی هنوز تأیید نشده‌اند.

## تست‌های اجراشده

```sh
python3 -m unittest discover -s tests -v
```

چهار تست موفق روی CPython 3.11.2 (شامل رگرسیون نبود sem_open): تبدیل دو نمونه واقعی question و tutorial از Ren’Py 8.2، فایل خراب/مفقود و try-harder با فایل خراب. این تست‌ها جای اجرای Chaquopy روی اندروید را نمی‌گیرند. تست instrumentation قرارداد JSON، ورودی خراب و دو نمونهٔ واقعی Ren’Py در `app/src/androidTest` قرار دارد. نتیجهٔ اجرای Android در بخش CI ثبت می‌شود.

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

Artifactها دائمی نیستند و تابع retention مخزنند؛ اگر منقضی شدند workflow را روی همین برنچ دوباره اجرا کنید. APK دیباگ است و امضای انتشار ندارد. هیچ ادعایی دربارهٔ موفقیت کامپایل `.rpy → .rpyc` یا همهٔ نسخه‌های Ren’Py نداریم.
