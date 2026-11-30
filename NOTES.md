# بررسی پیش از پیاده‌سازی

## unrpyc
بررسی سورس CensoredUsername/unrpyc در commit 3ae8334 (نسخه 2.0.3): مجوز MIT، سازندگان Yuri K. Schlesner، CensoredUsername و Jackmcbarn. طبق README اجرای خط فرمان Python >=3.9 و Ren’Py 6.18.0 تا 8.x را پشتیبانی می‌کند. نسخه‌های قبل از 6.99.10 به no-init-offset نیاز دارند. فایل‌های Python 2 / Ren’Py 7 ممکن است هشدار یا شکست جزئی بدهند؛ تضمین همه نسخه‌ها نداریم. ابزار injector با ابزار خط فرمان متفاوت است و تنها نسخه 8 را هدف می‌گیرد.

Chaquopy 17.2.0 با Python 3.10 و minSdk 26 سازگار است. unrpyc وابستگی native ندارد و Ren’Py را با safe unpickler و کلاس‌های جایگزین بازسازی می‌کند. برنامه از API کتابخانه استفاده می‌کند، نه اجرای بازی. فایل ناشناس همچنان باید غیرقابل اعتماد فرض شود؛ محدودیت اندازه و پردازش سریال اعمال می‌شود.

## امکان‌سنجی کامپایل
الف: parser واقعی Ren’Py 8.3.7.25031702 بررسی و خارج از پروژه آزمایش شد. lexer/parser/ast با جایگزین pure-Python برای lexersupport و stubهای display قابل import هستند. با این حال screen language و دستورهای window/music/call screen و layeredimage در common/*.rpy هنگام راه‌اندازی موتور ثبت می‌شوند. بوت‌استرپ آزمایشی هنوز خطا دارد (از جمله وابستگی reset در زمان بارگذاری common). import موفق به معنی کامپایل معتبر نیست. round-trip یا اجرا در موتور اثبات نشده؛ از اجرای python early ورودی کاربر نباید برای حل آن استفاده کرد.

ب: RPYC2 شامل magic ده‌بایتی RENPY RPC2، جدول slotهای III، pickle فشرده zlib و digest سورس است. نوشتن container ساده است اما ساخت AST سازگار، نام‌گذاری، translation restructuring، screen language و تفاوت Python 2/3 با parser اختصاصی پروژه‌ای بزرگ و شکننده است. یک pickle با هدر درست را خروجی معتبر نمی‌نامیم.

ج (تصمیم انتشار فعلی): کامپایل به فاز ۲ منتقل می‌شود، با برچسب «به‌زودی» و دلیل روشن. مسیر الف نامزد ادامه تحقیق است، نه قابلیت تأییدشده. انتخاب هدف 7/8 و syntax check کامپایل تا اثبات اعتبار خروجی عرضه نمی‌شود.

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
