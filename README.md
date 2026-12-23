# مساعد التلميذ

تطبيق أندرويد مجاني لتلاميذ التعليم المتوسط في الجزائر، من السنة الأولى إلى الرابعة: دروس مختصرة، تمارين مصححة، حساب المعدل، تنظيم المراجعة، ومساعد ذكي يشرح التمرين من صورته.

**[الموقع والتحميل](https://hbouzourdaz.github.io/mosaid-talmidh/)**

<p><img src="docs/img/home.jpg" width="200" alt="الشاشة الرئيسية"> <img src="docs/img/lesson.jpg" width="200" alt="درس"> <img src="docs/img/ask.jpg" width="200" alt="المساعد"> <img src="docs/img/grades.jpg" width="200" alt="النقاط"></p>

## المجلدات
| المجلد | المحتوى |
|---|---|
| `web-src` | واجهة التطبيق (HTML وCSS وJavaScript دون مكتبات)، والدروس في `web-src/data` |
| `app/src/main/web` | الجسر بين الواجهة وأندرويد، وشاشة التحديث |
| `app/src/main/java` | `Ai` (المزودون والتنقل بينهم)، `Conf` (الإعدادات والتحميل)، `MainActivity` (التشغيل والكاميرا والتثبيت) |
| `supabase` | قاعدة بيانات التحكم: المزودون والإصدارات |
| `docs` | الموقع |

## البناء
يحتاج Android SDK 35 وJava 17 أو أحدث وPython 3 وGradle 8.14.

```sh
cp secrets.example.properties secrets.properties   # ثم ضع قيمك
gradle assembleRelease
gradle testReleaseUnitTest
```

دون `secrets.properties` يُبنى التطبيق ويعمل كل شيء عدا المساعد والتحديثات. ودون `mosaid.jks` يُوقَّع بمفتاح التجربة.

## تصحيح الدروس
كل درس بضعة أسطر في `web-src/data`: ‏`#` العنوان، `-` فكرة، `=` قاعدة، `>` مثال، `?` سؤال يليه الجواب الصحيح ثم ثلاثة خاطئة. الدروس ملخصات للمراجعة ولم يراجعها بعد أساتذة كل مادة، فملاحظاتكم مرحب بها.
