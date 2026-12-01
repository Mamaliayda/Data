# بررسی پیش از پیاده‌سازی

## unrpyc
بررسی سورس CensoredUsername/unrpyc در commit 3ae8334 (نسخه 2.0.3): مجوز MIT، سازندگان Yuri K. Schlesner، CensoredUsername و Jackmcbarn. طبق README اجرای خط فرمان Python >=3.9 و Ren’Py 6.18.0 تا 8.x را پشتیبانی می‌کند. نسخه‌های قبل از 6.99.10 به no-init-offset نیاز دارند. فایل‌های Python 2 / Ren’Py 7 ممکن است هشدار یا شکست جزئی بدهند؛ تضمین همه نسخه‌ها نداریم. ابزار injector با ابزار خط فرمان متفاوت است و تنها نسخه 8 را هدف می‌گیرد.

Chaquopy 17.2.0 با Python 3.10 و minSdk 26 سازگار است. unrpyc وابستگی native ندارد و Ren’Py را با safe unpickler و کلاس‌های جایگزین بازسازی می‌کند. برنامه از API کتابخانه استفاده می‌کند، نه اجرای بازی. فایل ناشناس همچنان باید غیرقابل اعتماد فرض شود؛ محدودیت اندازه و پردازش سریال اعمال می‌شود.

## امکان‌سنجی کامپایل
الف: parser واقعی Ren’Py 8.3.7.25031702 بررسی و خارج از پروژه آزمایش شد. lexer/parser/ast با جایگزین pure-Python برای lexersupport و stubهای display قابل import هستند. با این حال screen language و دستورهای window/music/call screen و layeredimage در common/*.rpy هنگام راه‌اندازی موتور ثبت می‌شوند. بوت‌استرپ آزمایشی هنوز خطا دارد (از جمله وابستگی reset در زمان بارگذاری common). import موفق به معنی کامپایل معتبر نیست. round-trip یا اجرا در موتور اثبات نشده؛ از اجرای python early ورودی کاربر نباید برای حل آن استفاده کرد.

ب: RPYC2 شامل magic ده‌بایتی RENPY RPC2، جدول slotهای III، pickle فشرده zlib و digest سورس است. نوشتن container ساده است اما ساخت AST سازگار، نام‌گذاری، translation restructuring، screen language و تفاوت Python 2/3 با parser اختصاصی پروژه‌ای بزرگ و شکننده است. یک pickle با هدر درست را خروجی معتبر نمی‌نامیم.

ج (تصمیم تاریخی نسخهٔ اولیه): کامپایل به فاز ۲ منتقل می‌شود، با برچسب «به‌زودی» و دلیل روشن. مسیر الف نامزد ادامه تحقیق است، نه قابلیت تأییدشده. انتخاب هدف 7/8 و syntax check کامپایل تا اثبات اعتبار خروجی عرضه نمی‌شود.

## محیط ساخت
محیط sandbox فاقد Java، Android SDK و Gradle است. دسترسی به Google Maven، Maven Central، Gradle distributions و chaquo.com مسدود است؛ تنها دامنه‌های مجاز GitHub، npm و PyPI هستند. بنابراین ساخت APK یا تست دستگاه را بدون اجرای واقعی گزارش نخواهیم کرد. ساخت استاندارد نیازمند JDK 17، SDK 34، Python 3.10 و دسترسی به مخازن Gradle است.

## مراجع
- https://github.com/CensoredUsername/unrpyc
- https://github.com/chaquo/chaquopy (Common.java و مستندات نسخه 17.2.0)
- https://github.com/renpy/renpy/tree/8.3.7.25031702 (script.py، parser.py، ast.py، common)

این فایل پیش از ایجاد کد برنامه نوشته شد. برنچ اختصاصی Arena حفظ می‌شود؛ main تغییر داده نمی‌شود.

## نتیجه اجرای پیاده‌سازی
- npm و PyPI قابل دسترس بودند، اما جایگزین مخازن Android/Gradle نیستند.
- پل Python روی CPython 3.11.2: سه تست با دو fixture واقعی Ren’Py 8.2، ورودی خراب، مفقود و try-harder موفق بود.
- `./gradlew assembleDebug` اجرا شد: قبل از Gradle با نبود JAVA_HOME/java شکست خورد؛ APK تولید نشد و هیچ تست Android اجرا نشده است.
- موتور کامپایل آزمایشی وارد محصول نشده؛ کد بازی یا python early اجرا نمی‌شود.


## انتقال ساخت به GitHub Actions — وضعیت جدید ۲۰۲۶/۱۱/۳۰

محدودیت ساخت محلی همچنان برقرار است، اما نتیجهٔ قدیمی «APK تولید نشد» فقط مربوط به sandbox است و دیگر وضعیت کل پروژه نیست.

- workflow روی همین برنچ `arena/ae3e68ff-data` ایجاد شد؛ هیچ تغییری روی main انجام نشد. Wrapper کامل Gradle 8.9 (Unix/Windows/JAR/properties) commit شد.
- runner: ubuntu-latest، Temurin 17، Python 3.10، Android SDK 34. job اختیاری API 30 / x86_64 با emulator-runner، am start، بررسی PID، instrumentation و ذخیره logcat/crash.
- خطای اول از لاگ: `Failed to find package 'tools'` در setup-android. بستهٔ حذف‌شده با `platform-tools platforms;android-34 build-tools;34.0.0` جایگزین شد.
- یک اجرای resolve پلاگین Chaquopy 17.2.0 شکست خورد؛ نسخه‌ها بدون شواهد تغییر نکردند. اجراهای بعدی با همان نسخه‌ها سبز شدند؛ علت شبکه‌ای دقیق آن شکست اثبات نشده است.
- خطای واقعی Android از لاگ instrumentation: `OSError: This platform lacks a functioning sem_open implementation`. unrpyc در import برای multiprocessing، Lock می‌ساخت و فقط ImportError را می‌گرفت. وصلهٔ کوچک vendor، OSError را نیز به fallback تک‌ریسمانی موجود هدایت می‌کند. مجوز/نام سازندگان حفظ و تست رگرسیون این مسیر اضافه شد.
- دسترسی sandbox به log storage redirectها ممکن نبود؛ job diagnostics لاگ خطا را روی runner خوانده و در annotationهای قابل دسترسی GitHub API قرار می‌دهد.

### نتیجه نهایی اثبات‌شده
Run سبز: https://github.com/Mamaliayda/Data/actions/runs/46399648125 (commit dc50178).
هر دو job build و emulator موفق: چهار تست pytest، دو تست JVM، assembleDebug و سه تست instrumentation. تست Android شامل بارگذاری واقعی Chaquopy/unrpyc، ورودی خراب و تبدیل دو fixture واقعی question/tutorial نسخه 8.2 است. نصب و بازشدن Activity و وجود PID نیز قبل از instrumentation بررسی شد؛ بررسی fatal crash اسکریپت موفق بود.

APK: https://github.com/Mamaliayda/Data/actions/runs/46399648125/artifacts/15367839522
گزارش امولاتور/logcat: https://github.com/Mamaliayda/Data/actions/runs/46399648125/artifacts/15368464541

API 34، ARM64 روی دستگاه فیزیکی، مسیر تعاملی SAF/ZIP، اعلان و سرویس طولانی، RTL و اشتراک هنوز با تست end-to-end تأیید نشده‌اند. کامپایل همچنان به‌زودی است؛ تصمیم امکان‌سنجی تغییر نکرده است.

## بررسی rpycdec برای درخواست کامپایل

مخزن `cnfatal/rpycdec` در commit `3be3068c4ff1c321027a90763bf3b2a7b2a738ac` بررسی شد:
- README و `src/rpycdec/cli.py` ابزار را برای دیکامپایل/بازرسی rpyc معرفی می‌کنند؛ دستور کامپایل سورس rpy ندارد.
- `tests/test_roundtrip.py` برای compile و recompile به `tests/renpy_sdk.py::compile_game` متکی است. این تابع با subprocess، مفسر SDK و `renpy.py <game> compile` را اجرا می‌کند، نه کامپایلر داخلی rpycdec.
- وجود pack برای RPA معادل کامپایل سورس به AST/RPYC نیست. پکیج‌های جایگزین renpy/store برای بازسازی اشیای pickle هستند، نه parser کامپایل.

بنابراین استفاده از این پروژه به‌تنهایی مشکل کامپایل آفلاین در Chaquopy را حل نمی‌کند؛ قابلیت آماده یا خروجی ساختگی اضافه نشد. اگر مقصود کاربر پروژهٔ دیگری با همین نام است باید لینک دقیق دریافت شود. ادامهٔ کامپایل آفلاین همچنان نیازمند مسیر parser اصلی Ren’Py و اعتبارسنجی واقعی خروجی است.

مراجع:
- https://github.com/cnfatal/rpycdec/blob/3be3068c4ff1c321027a90763bf3b2a7b2a738ac/README.md
- https://github.com/cnfatal/rpycdec/blob/3be3068c4ff1c321027a90763bf3b2a7b2a738ac/tests/renpy_sdk.py

## ادامه تحقیق کامپایل: تصمیم پیاده‌سازی محدود
PoC جدید، parser واقعی 8.3.7 را همراه ثبت دقیق دستورهای استاندارد از بلوک‌های **مورد اعتماد bundled** `000statements.rpy` و `000window.rpy` بالا آورد. نمونهٔ شامل define/dialogue/menu/Python/window/music به RPYC2 دو slot تبدیل و با unrpyc بازخوانی شد. این هنوز جای اعتبارسنجی SDK را نمی‌گیرد.

مسیر الف انتخاب می‌شود: کامپایل آزمایشی تنها برای Ren’Py 8.3.7، بدون ادعای سازگاری Ren’Py 7 یا همه نسخه‌های 8. screen language، layeredimage، testcase و python early/دستور سفارشی فعلاً با خطای صریح رد می‌شوند. هیچ Python ورودی کاربر اجرا نمی‌شود؛ فقط syntax آن بررسی می‌شود. ثبت دستورهای common از منابع ثابت و دارای مجوز Ren’Py است. namespace موتور واقعی از renpy جعلی unrpyc هنگام تبدیل سریال جدا/بازگردانی می‌شود. اعتبارسنجی خروجی با SDK در CI و اجرای کامپایل روی Chaquopy جزو شرط پذیرش است.


## نتیجهٔ نهایی پیاده‌سازی کامپایل محدود
برخلاف نسخهٔ اولیه، مسیر الف اکنون برای زیرمجموعهٔ مستندشده عملی و آزمایش شده است. parser نسخه 8.3.7 vendored، جدول اسامی ATL و ثبت دو common module مورد اعتماد اضافه شد. screen/style/layeredimage/testcase/python early و دستورهای سفارشی رد می‌شوند. هدف ۷ عرضه نشده است. Python فقط با grammar 3.9 بررسی و هرگز توسط کامپایلر اجرا نمی‌شود. SyntaxError با شماره خط، label تکراری و خطاهای deferred رد می‌شوند. خطا خروجی قبلی را حذف نمی‌کند. هر دو موتور یک قفل سریال و namespace جداشونده دارند.

Run سبز نهاییِ کد کامپایل: https://github.com/Mamaliayda/Data/actions/runs/46403060155 (commit a3c165f).
- ۹ تست Python، دو تست JVM و assembleDebug موفق.
- SDK رسمی 8.3.7 فایل تولیدی برنامه را پس از حذف سورس اجرا کرد: call/if/while/Python و دیالوگ بدون تعامل، بارگذاری ATL و ساخت marker موفق؛ hash فایل توسط SDK تغییر نکرد. این صرفاً تست container یا بازخوانی با decompiler نیست.
- چهار تست instrumentation روی API 30 / x86_64 موفق، از جمله کامپایل→دیکامپایل دو بار در یک VM، صحت خروجی و پاسخ خطای نحو. نصب/بازشدن اپ، PID و بررسی fatal crash نیز موفق.

APK شامل کامپایل: https://github.com/Mamaliayda/Data/actions/runs/46403060155/artifacts/15370072943
گزارش build/SDK: https://github.com/Mamaliayda/Data/actions/runs/46403060155/artifacts/15371776268
گزارش امولاتور: https://github.com/Mamaliayda/Data/actions/runs/46403060155/artifacts/15370093273

محدودیت‌های تأییدنشده همچنان پابرجاست: گوشی ARM64 واقعی، API 34، آزمون تعاملی SAF/ZIP و همهٔ ترکیب‌های دستورهای Ren’Py. کامپایل آزمایشی است و lint/اجرای کل بازی یا صحت وابستگی‌ها را تضمین نمی‌کند. rpycdec در این مسیر کامپایل استفاده نشده است.

## اشکال گزارش‌شدهٔ x-menus.rpy و برنامهٔ اصلاح
پیام‌های add/button/frame و `$ rows` به ثبت‌نشدن Screen Language مربوط‌اند، نه به نبود تصاویر. در نسخهٔ قبلی تعریف screen عمداً پشتیبانی نمی‌شد، ولی قبل از بررسی node به parser ناقص می‌رسید و پیام نامفهوم می‌داد. سورس کامل فایل کاربر در دسترس نیست؛ فقط قطعات گزارش‌شده قابل بازتولیدند.

برای گسترش واقعی، ماژول‌های اصلی `sl2/sldisplayables.py` و `sl2/slproperties.py` نسخه 8.3.7 و فراخوانی `slparser.init()` لازم‌اند. callableهای نمایش در AST باید با نام canonical موتور pickle شوند (نه کلاس _Dummy محلی کامپایلر). پذیرش اصلاح: نمونهٔ رگرسیون add/button/frame/inline Python همراه for/use، SDK واقعی که screen را از RPYC بدون سورس نمایش/اجرا کند، و تست Chaquopy. صرف رفع خطای parse کافی نیست.


### نتیجهٔ رفع اشکال screen
اصلاح در commit c2f79f9 پیاده شد؛ run https://github.com/Mamaliayda/Data/actions/runs/46407748906 کاملاً سبز است (build/emulator/diagnostics).
۱۱ تست Python و دو JVM موفق؛ screen نمونه با SDK واقعی و بدون سورس اجرا/رندر شد و Return(rows) مقدار ۲ را برگرداند، بدون تغییر RPYC توسط SDK. پنج تست instrumentation روی API 30 / x86_64 از جمله کامپایل/بازخوانی screen موفق بودند. تست‌ها ثابت می‌کنند هیچ reference به renpy_compile/_Dummy در pickle screen نیست و Python داخل screen هنگام کامپایل اجرا نمی‌شود؛ خطای نحو و child ناشناخته همچنان رد می‌شوند.

APK جدید: https://github.com/Mamaliayda/Data/actions/runs/46407748906/artifacts/15373392203
گزارش SDK/build: https://github.com/Mamaliayda/Data/actions/runs/46407748906/artifacts/15373686597
گزارش emulator: https://github.com/Mamaliayda/Data/actions/runs/46407748906/artifacts/15372917719

محدودیت تاریخی «تعریف screen پشتیبانی نمی‌شود» در نسخهٔ قبلی اکنون برای SL2 استاندارد برطرف شده؛ style مستقل و ثبت SL سفارشی/دستورهای بازی هنوز اضافه نشده‌اند. فایل کامل x-menus.rpy ارائه نشده و تأیید کل آن فایل ادعا نمی‌شود؛ fixture فقط بازتولید قطعات گزارش‌شده است.


## اصلاح خطای renpy.exports.parser و تصحیح اعتبارسنجی قبلی
خطای گزارش‌شدهٔ x-script.rpy با سورس کوچک `call screen test(1)` در شروع سرد Python بازتولید شد. callback رسمی `parse_show_call_screen` در common از `renpy.parser.parse_arguments` استفاده می‌کند؛ globals این callback به exports محدود ما وصل است و exports.parser جا افتاده بود. ارجاع صریح به parser واقعی اضافه شد (بدون fallback عمومی یا ساخت AST جعلی). تست show/call با پارامتر و expression، شروع سرد، رفت‌وبرگشت و instrumentation گسترش یافت.

**تصحیح مهم شواهد تاریخی:** سبزبودن step آزمون SDK در runهای قبلی اثبات اجرای موفق SDK نبود: shell پیش‌فرض نامشخص GitHub در pipeline به `tee` بدون pipefail می‌توانست شکست Python را پنهان کند. ادعای اجرای screen توسط SDK در یادداشت‌های قبلی معتبر محسوب نمی‌شود تا اجرای جدیدِ fail-fast انجام شود. تست‌های مستقیم pytest/instrumentation مستقل از این مشکل‌اند. workflow اکنون shell bash با pipefail و تنظیم صریح `set -euo pipefail` دارد، و receipt `sdk-verified.json` فقط پس از همهٔ assertهای اجرای واقعی ایجاد و در workflow الزامی می‌شود.


### نتیجهٔ جدید و معتبر پس از سخت‌گیری pipeline
Run https://github.com/Mamaliayda/Data/actions/runs/46414345204 (commit 7b999e3) کاملاً سبز شد. ۱۳ تست Python، دو JVM، پنج instrumentation روی API 30 و assembleDebug موفق‌اند. شروع سرد و رفت‌وبرگشت show/call با آرگومان و expression پوشش داده شد.

این بار step SDK صریحاً `set -euo pipefail` دارد و receipt اجباری است. پس از حذف سورس، SDK اصلی 8.3.7 show/hide/call screen را با آرگومان اجرا کرد، screen مقدار rows=2 را برگرداند، marker نوشته شد و SHA خروجی ثابت ماند؛ فقط بعد از همهٔ assertها `sdk-verified.json` تولید شد. بنابراین این اجرای جدید مبنای ادعای اعتبار SDK است، نه صرفاً سبزی runهای قبلی که ممکن بود شکست pipeline را پنهان کنند.

APK: https://github.com/Mamaliayda/Data/actions/runs/46414345204/artifacts/15375654223
گزارش SDK و receipt: https://github.com/Mamaliayda/Data/actions/runs/46414345204/artifacts/15374774963
گزارش emulator: https://github.com/Mamaliayda/Data/actions/runs/46414345204/artifacts/15376530935

فایل کامل x-script.rpy در اختیار نبوده و موفقیت همهٔ محتوای آن ادعا نشده است. اصلاح مشخصاً ارجاع جاافتادهٔ parser در exports است؛ هیچ اجرای Python ورودی یا import موتور کامل به این منظور اضافه نشد.

## تکرار گزارش exports.parser و تشخیص نسخهٔ نصب‌شده
گزارش مجدد بدون سورس یا traceback نمی‌تواند ثابت کند که APK اصلاح‌شده نصب بوده است؛ تمام APKهای قبلی versionName=0.1.0 و versionCode=1 داشتند، پس تشخیص برای کاربر دشوار بود. نسخهٔ جدید 0.2.0-parser2 / code 2 روی خانه نمایش داده می‌شود. شناسهٔ parser2-exports-fix روی موفقیت و شکست bridge ثبت و traceback کامل خطا به گزارش اضافه شد. exports.parser در هر ورود سریال به compile_source نیز صریحاً به parser واقعی متصل می‌شود. ادعای تأیید فایل کامل x-script.rpy نداریم؛ call/show screen با رگرسیون سرد و گرم پوشش داده شده است.


نتیجهٔ نسخهٔ قابل تشخیص: https://github.com/Mamaliayda/Data/actions/runs/46723758660 (4f2715a) سبز شد؛ ۱۴ تست Python، دو JVM، آزمون SDK با receipt و پنج instrumentation موفق. شماره نسخه 0.2.0-parser2 و code=2، شناسهٔ موتور parser2-exports-fix است. پس از نصب dependency اعلام‌شدهٔ future==1.0.0 در sandbox، ۱۴ تست محلی نیز موفق شد (تلاش نخست محلی به نبود همین dependency شکست خورده بود، نه خطای parser).
APK: https://github.com/Mamaliayda/Data/actions/runs/46723758660/artifacts/15528381085
گزارش‌ها: build-test-reports artifact 15529010841 و emulator-test-reports artifact 15529882491 در همان run. علت تکرار خطای روی دستگاه کاربر بدون نسخه/traceback/فایل مشخص نشده؛ احتمال نصب APK قبلی به‌عنوان واقعیت گزارش نمی‌شود.

## بررسی ادعای فایل APK نامعتبر روی Android 16
گزارش کاربر مبنی بر درست‌بودن فایل پذیرفته شد؛ علت نصب‌نشدن روی Xiaomi هنوز از پیام عمومی مشخص نیست و به کاربر/دانلود نسبت داده نمی‌شود. CI گسترش یافت: apksigner verify، تست ZIP، zipalign با صفحهٔ 16KB، badging و بررسی ARM64؛ checksum و receipt برای APK. job نصب از artifact واقعی download می‌کند، نه APK بازسازی‌شدهٔ Gradle، و API 36 (Android 16) در کنار API30 تست می‌شود. تست x86_64 جای تأیید ARM64 فیزیکی/Xiaomi را نمی‌گیرد.


### نتیجهٔ واقعی audit نصب
Run https://github.com/Mamaliayda/Data/actions/runs/46731344209 با commit 3a9be8c سبز: build، emulator(30)، emulator(36) و diagnostics. apksigner امضای v2 را تأیید کرد؛ ZIP، badging و وجود ARM64/x86_64 و zipalign -c -P16 موفق بود. verifier اولیه build-tools34 گزینه -P نداشت؛ از لاگ خوانده و فقط ابزار بررسی به build-tools35 ارتقا یافت. بسته همچنان با compile/target34 ساخته می‌شود.

APK واقعی دانلودشده از artifact در API36 و API30 با adb install --no-streaming نصب، Activity باز و PID بررسی شد. SHA256 فایل نصب‌شده: 4997eeb70fb5f10b80875200ad90fa1c2ea87e5cd23427ba98366cf07ef2cb69. تست instrumentation API30 پس از ثبت شواهد نصب artifact جداگانه اجرا شد و موفق بود. API36 فقط نصب/بازشدن همان بسته را تأیید می‌کند، نه اجرای همهٔ قابلیت‌های Python.

APK: https://github.com/Mamaliayda/Data/actions/runs/46731344209/artifacts/15533691316
گزارش Android16: https://github.com/Mamaliayda/Data/actions/runs/46731344209/artifacts/15534845688
گزارش audit/signature: https://github.com/Mamaliayda/Data/actions/runs/46731344209/artifacts/15531594219

هیچ ایراد ساخت/امضای عمومی در این audit پیدا نشد و خطای Xiaomi بازتولید نشد؛ علت دستگاه کاربر همچنان نامشخص است. ZIP alignment 16KB تأیید شده، ولی ELF alignment/اجرای ARM64 فیزیکی یا دستگاه با صفحه 16KB از این تست نتیجه نمی‌شود. «رفع مشکل نصب کاربر» ادعا نمی‌شود.
