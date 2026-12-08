package com.example.mykeyboard

import android.Manifest
import android.content.ClipData
import android.content.ClipDescription
import android.content.ContentUris
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.widget.ImageView
import androidx.core.content.FileProvider
import androidx.core.view.inputmethod.EditorInfoCompat
import androidx.core.view.inputmethod.InputConnectionCompat
import androidx.core.view.inputmethod.InputContentInfoCompat
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.ByteBuffer
import org.json.JSONObject
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.content.ClipboardManager
import android.content.Context
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.ColorFilter
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.os.Build
import android.os.SystemClock
import android.net.Uri
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.text.InputType
import android.text.SpannableStringBuilder
import android.text.StaticLayout
import android.text.Spanned
import android.text.TextUtils
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.ReplacementSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.ExtractedTextRequest
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.ScrollView
import android.widget.TextView
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

class MyKeyboardService : InputMethodService() {

    private enum class Mode { LETTERS, NUMPAD, SYM1, SYM2, EMOJI, CALC, CLIP, SETTINGS, PAGE, GIF }

    // ===== أيقونات مرسومة =====
    private val icGear = 1
    private val icCalc = 2
    private val icGif = 3
    private val icSmile = 4
    private val icClip = 5
    private val icMic = 6
    private val icEnter = 7
    private val icBack = 8
    private val icShift = 9
    private val icSearch = 10
    private val icCheck = 11
    private val icSpace = 12
    private val icReturn = 13
    private val icTab = 14
    private val icBackFill = 15
    private val icKeyboard = 16
    private val icTrash = 17
    private val icLock = 18
    private val icUnlock = 19
    private val icPlus = 20
    private val icPin = 21
    private val icPinOff = 22
    private val icDots = 23
    private val icClock = 24
    private val icClose = 25
    private val icArrowLeft = 26
    private val icTrActive = 27
    private val icShiftOn = 28
    private val icBall = 29
    private val icFlag = 30
    private val icBulb = 31
    private val icBurger = 32
    private val icFlower = 33
    private val icHeart = 34
    private val icFace = 35
    private val icBubble = 36
    private val icRecent = 37
    private val icCloseFill = 38
    private val icSmileOutline = 39
    private val icSparkFace = 40
    private val icClockFill = 41
    private val icMagnify = 42
    private val icSwap = 43
    private val icExpand = 44
    private val icArrowUp = 45
    private val icArrowDown = 46
    private val icArrowRight = 47
    private val icEmoOn = 48
    private val icTabEmo = 49        // 49..53 = وجوه، وجوه نصية، تهنئة، تركيبات، ترحيب
    private val icTabKao = 50
    private val icTabGreet = 51
    private val icTabCombo = 52
    private val icTabHello = 53
    private val icEmoOff = 54
    private val icTrans = 55         // a→أ في شريط الأدوات
    private val icAi = 56            // شرارة الذكاء الاصطناعي
    private val icStop = 57          // إيقاف الرد الجاري
    private val icGrowUp = 58        // تكبير اللوحة
    private val icGrowDown = 59      // تصغير اللوحة

    // ===== أنواع الأزرار =====
    private val kLetter = 0   // زر مربع
    private val kFn = 1       // زر دائري بنص فيروزي
    private val kEnter = 2    // زر الإدخال
    private val kPill = 3     // زر دائري بنص رمادي
    private val kBar = 4      // أيقونة الشريط العلوي
    private val kPlain = 5    // بدون خلفية
    private val kRound = 6    // زر دائري بأيقونة فيروزية
    private val kLine = 7     // نص مع خط سفلي
    private val kCalc = 8     // زر الحاسبة
    private val kOutline = 9  // زر اختيار اللغة
    private val kTab = 10     // تبويب الحافظة
    private val kGray = 11    // زر رمادي
    private val kCat = 12     // تصنيف الوجوه
    private val kEmoTab = 13  // تبويب الإيموجي العلوي
    private val kCard = 14    // بطاقة جملة

    // ===== الألوان (تأتي من السمة الحالية) =====
    private val cBg get() = Pal.bg
    private val cBar get() = Pal.bar
    private val cBarEdge get() = Pal.barEdge
    private val cKeyTop get() = Pal.keyTop
    private val cKeyBot get() = Pal.keyBot
    private val cKeyDown get() = Pal.keyDown
    private val cEnterTop get() = Pal.enterTop
    private val cEnterBot get() = Pal.enterBot
    private val cEdge get() = Pal.edge
    private val cShine get() = Pal.shine
    private val cText get() = Pal.text
    private val cCalcText get() = Pal.calcText
    private val cHint get() = Pal.hint
    private val cHintTeal get() = Pal.hintTeal
    private val cAccent get() = Pal.accent
    private val cAccentBg get() = Pal.accentBg
    private val cTeal get() = Pal.teal
    private val cTealIcon get() = Pal.tealIcon
    private val cDivider get() = Pal.divider
    private val cLine get() = Pal.line
    private val cPanel get() = Pal.panel
    private val cOutline get() = Pal.outline
    private val cGrayBtn get() = Pal.grayBtn
    private val cCatBar get() = Pal.catBar
    private val cCatSel get() = Pal.catSel
    private val cCatIcon get() = Pal.catIcon
    private val cRowLine get() = Pal.rowLine
    private val cEmoBg get() = Pal.emoBg

    // ===== الحروف =====
    private val arRows = listOf("ضصثقفغعهخحج", "شسيبلاتنمكط", "ذءؤرىةوزظد")
    private val arAlts = mapOf(
        'ض' to listOf("1"), 'ص' to listOf("2"), 'ث' to listOf("3"), 'ق' to listOf("4"),
        'ف' to listOf("5"), 'غ' to listOf("6"), 'ع' to listOf("7"), 'ه' to listOf("8"),
        'خ' to listOf("9"), 'ح' to listOf("0"), 'ج' to listOf("@"),
        'ل' to listOf("لا"), 'ا' to listOf("أ", "إ", "آ", "ٱ"), 'ك' to listOf("گ"),
        'ى' to listOf("ئ"), 'ي' to listOf("ئ", "ى"), 'و' to listOf("ؤ"), 'ة' to listOf("ء")
    )
    private val enRows = listOf("qwertyuiop", "asdfghjkl", "zxcvbnm")
    private val arDigits = "٠١٢٣٤٥٦٧٨٩"

    // ===== اللغات للترجمة =====
    private val langs = listOf(
        "ar" to "العربية", "en" to "الإنجليزية", "fr" to "الفرنسية", "es" to "الإسبانية",
        "de" to "الألمانية", "tr" to "التركية", "ur" to "الأردية", "hi" to "الهندية",
        "fa" to "الفارسية", "id" to "الإندونيسية", "ru" to "الروسية", "zh" to "الصينية",
        "ja" to "اليابانية", "ko" to "الكورية", "it" to "الإيطالية"
    )

    // ===== جمل جاهزة =====
    private val decorated = listOf(
        "صَبَاحُ الخَيْر ☀️", "مَسَاءُ الوَرْد 🌹", "🌸 تُصْبِحُ عَلَى خَيْر 🌸",
        "✨ الحَمْدُ لِلّٰه ✨", "❀ اللّٰهُمَّ صَلِّ عَلَى مُحَمَّد ❀", "꧁ مَبْرُوك ꧂",
        "♡ شُكْراً لَك ♡", "🔥 أَبْشِر 🔥", "★ جَزَاكَ اللّٰهُ خَيْراً ★", "☾ جُمُعَة مُبَارَكَة ☽"
    )
    private val love = listOf(
        "أحبك ❤️", "اشتقت لك 💕", "قلبي لك 💖", "أنت أجمل ما في حياتي 🌹",
        "💞 روحي 💞", "تصبح على خير يا قلبي 🌙", "صباحك سكر ☕", "لا تغيب 🥺"
    )

    // ===== القاموس المدمج =====
    private val arWords = ("في من على إلى عن مع هذا هذه ذلك تلك التي الذي الذين أن إن كان كانت يكون " +
        "لا ما لم لن هل كيف متى أين لماذا نعم شكرا شكراً السلام عليكم ورحمة الله وبركاته مرحبا أهلا " +
        "وسهلا صباح الخير مساء النور الحمد لله إن شاء ما تبارك جزاك خيرا اللهم يارب أنا أنت أنتي " +
        "أنتم نحن هو هي هم كل بعد قبل الآن اليوم بكرة غدا أمس الليلة يوم وقت شيء كثير قليل جدا جميل " +
        "حلو زين طيب تمام أبغى أبي أريد ممكن لوسمحت عفوا آسف حبيبي أخوي أخي أختي صديقي البيت الدوام " +
        "العمل الشغل المدرسة الجامعة السيارة الجوال الرسالة الصورة الموضوع المشكلة الطريق مكة جدة " +
        "الرياض المدينة السعودية المملكة رمضان العيد مبارك كريم وش ليش وين كذا عشان بس خلاص يالله " +
        "يعطيك العافية يسلمك أبشر تم موافق انتظر لحظة دقيقة ساعة الصلاة المسجد الأهل الوالدين أمي " +
        "أبوي الولد البنت الأولاد الناس الحين بعدين مرة شوي أكيد طبعا والله صح غلط يمكن احتمال " +
        "اتصل اتصلت أرسل أرسلت وصلت وصل راح رحت جيت تعال روح نروح نشوف شفت أشوف عندي عندك عنده " +
        "معي معك فيه مافي أحبك أحبكم اشتقت مشتاق سامحني الله يحفظك الله يرحمه بالتوفيق مبروك " +
        "ألف عساك بخير الحمدلله كيفك كيف حالك وأنت تصبح على خير وانت من أهله جيد ممتاز " +
        "التطبيق البرنامج لوحة المفاتيح الإنترنت الرقم الاسم العنوان الموقع السعر الفلوس الريال").split(" ")

    private val enWords = ("the be to of and a in that have it for not on with he as you do at this " +
        "but his by from they we say her she or an will my one all would there their what so up out " +
        "if about who get which go me when make can like time no just him know take people into year " +
        "your good some could them see other than then now look only come its over think also back " +
        "after use two how our work first well way even new want because any these give day most us " +
        "thanks thank please hello hi hey okay sorry yes yeah love today tomorrow tonight morning night " +
        "home friend family phone message call send sent meeting working happy birthday great nice " +
        "really very much more help need where why going doing done here maybe sure later soon " +
        "right left free busy weekend week month money car food water coffee school university office " +
        "keyboard translate english arabic picture photo video welcome congratulations what's " +
        "don't can't I'm it's that's let's miss beautiful amazing awesome perfect problem " +
        "question answer number address price best wishes regards dear brother sister mother father").split(" ")

    // ===== رموز الوجوه حسب التصنيف =====
    private val emoSmileys = ("😀 😃 😄 😁 😆 😅 😂 🤣 🥲 😊 😇 🙂 🙃 😉 😌 😍 🥰 😘 😗 😙 😚 😋 😛 😝 😜 🤪 🤨 🧐 🤓 😎 🥸 🤩 🥳 " +
        "😏 😒 😞 😔 😟 😕 🙁 ☹️ 😣 😖 😫 😩 🥺 😢 😭 😮‍💨 😤 😠 😡 🤬 🤯 😳 🥵 🥶 😱 😨 😰 😥 😓 🤗 🤔 🫣 🤭 🫢 🤫 🤥 😶 " +
        "😐 😑 😬 🙄 😯 😦 😧 😮 😲 🥱 😴 🤤 😪 😵 🤐 🥴 🤢 🤮 🤧 😷 🤒 🤕 🤑 🤠 😈 👿 🤡 💩 👻 💀 👽 🤖 🎃 " +
        "😺 😸 😹 😻 😼 😽 🙀 😿 😾 👋 🤚 ✋ 👌 🤌 🤏 ✌️ 🤞 🫰 🤟 🤘 🤙 👈 👉 👆 👇 ☝️ 👍 👎 ✊ 👊 🤛 🤜 👏 🙌 🫶 " +
        "👐 🤲 🤝 🙏 ✍️ 💅 💪 🦾 🧠 👀 👁️ 👄 💋 🧑 👨 👩 🧔 👴 👵 👶 👦 👧 🧕 👳 👮 👷 💂 🕵️ 👩‍⚕️ 👨‍⚕️ 👩‍🎓 👨‍🎓 " +
        "🙋 🙆 🙅 🤷 🤦 🙇 💁 🧏 🚶 🏃 💃 🕺 👨‍👩‍👧 👪").split(" ")
    private val emoHearts = ("❤️ 🧡 💛 💚 💙 💜 🖤 🤍 🤎 💔 ❤️‍🔥 ❤️‍🩹 ❣️ 💕 💞 💓 💗 💖 💘 💝 💟 ♥️ 😍 🥰 😘 😻 💑 💏 " +
        "👩‍❤️‍👨 💌 💋 🌹 🥀 💐 🫶 🤟 🔥 ✨ ⭐ 🌟 💫 🎀 🎁 💍 💎").split(" ")
    private val emoNature = ("🐶 🐱 🐭 🐹 🐰 🦊 🐻 🐼 🐨 🐯 🦁 🐮 🐷 🐸 🐵 🙈 🙉 🙊 🐔 🐧 🐦 🐤 🦆 🦅 🦉 🦇 🐺 🐗 🐴 " +
        "🦄 🐝 🐛 🦋 🐌 🐞 🐜 🕷️ 🦂 🐢 🐍 🦎 🐙 🦑 🦐 🦀 🐡 🐠 🐟 🐬 🐳 🐋 🦈 🐊 🐅 🐆 🦓 🦍 🐘 🦛 🦏 🐪 🐫 🦒 " +
        "🦘 🐃 🐂 🐄 🐎 🐖 🐏 🐑 🐐 🦌 🐕 🐩 🐈 🐓 🦃 🦚 🦜 🦢 🕊️ 🐇 🐁 🐿️ 🦔 🐾 🐉 🌵 🎄 🌲 🌳 🌴 🌱 🌿 ☘️ 🍀 " +
        "🍃 🍂 🍁 🍄 🌾 💐 🌷 🌹 🥀 🌺 🌸 🌼 🌻 🌞 🌝 🌛 🌙 🌎 🪐 ⭐ 🌟 ✨ ⚡ 🔥 🌈 ☀️ ⛅ ☁️ 🌧️ ⛈️ ❄️ ☃️ 💨 💧 🌊").split(" ")
    private val emoFood = ("🍏 🍎 🍐 🍊 🍋 🍌 🍉 🍇 🍓 🫐 🍈 🍒 🍑 🥭 🍍 🥥 🥝 🍅 🥑 🍆 🥔 🥕 🌽 🌶️ 🥒 🥬 🥦 🧄 🧅 " +
        "🥜 🌰 🍞 🥐 🥖 🫓 🥨 🥯 🥞 🧇 🧀 🍖 🍗 🥩 🥓 🍔 🍟 🍕 🌭 🥪 🌮 🌯 🥙 🧆 🥚 🍳 🥘 🍲 🥗 🍿 🧂 🥫 " +
        "🍱 🍘 🍙 🍚 🍛 🍜 🍝 🍠 🍢 🍣 🍤 🍥 🥮 🍡 🥟 🦪 🍦 🍧 🍨 🍩 🍪 🎂 🍰 🧁 🥧 🍫 🍬 🍭 🍮 🍯 🍼 🥛 ☕ " +
        "🫖 🍵 🧃 🥤 🧋 🍶 🧉 🧊 🥄 🍴 🍽️").split(" ")
    private val emoActivity = ("⚽ 🏀 🏈 ⚾ 🥎 🎾 🏐 🏉 🥏 🎱 🏓 🏸 🏒 🏑 🥍 🏏 🥅 ⛳ 🏹 🎣 🤿 🥊 🥋 🎽 🛹 🛼 ⛸️ 🥌 " +
        "🎿 ⛷️ 🏂 🏋️ 🤸 ⛹️ 🤺 🤾 🏌️ 🏇 🧘 🏄 🏊 🤽 🚣 🧗 🚵 🚴 🏆 🥇 🥈 🥉 🏅 🎖️ 🎗️ 🎫 🎟️ 🎪 🎭 🎨 🎬 " +
        "🎤 🎧 🎼 🎹 🥁 🎷 🎺 🎸 🪕 🎻 🎲 ♟️ 🎯 🎳 🎮 🎰 🧩 🎉 🎊 🎈 🎂").split(" ")
    private val emoObjects = ("⌚ 📱 💻 ⌨️ 🖥️ 🖨️ 🖱️ 💽 💾 💿 📀 📷 📸 📹 🎥 📞 ☎️ 📺 📻 🎙️ ⏰ ⌛ ⏳ 📡 🔋 🔌 " +
        "💡 🔦 🕯️ 💸 💵 💰 💳 💎 ⚖️ 🔧 🔨 🛠️ ⚙️ 🔮 💈 💊 💉 🩺 🧬 🦠 🧹 🧺 🧻 🚽 🚿 🛁 🧼 " +
        "🔑 🗝️ 🚪 🛋️ 🛏️ 🧸 🖼️ 🛍️ 🛒 🎁 🎈 ✉️ 📩 📦 📝 📅 📌 📍 ✂️ 🖊️ ✏️ 🔍 🔒 🔓 🚗 🚕 🚙 🚌 🏎️ 🚓 " +
        "🚑 🚒 🚚 🏍️ 🚲 ✈️ 🚀 🛸 🚁 ⛵ 🚢 ⚓ 🏠 🏡 🏢 🏥 🏦 🏨 🏫 🕌 🕋 🗼 🗽 🏰 ⛺ 🌃 🌆 🌉").split(" ")
    private val emoFlags = ("🇸🇦 🇦🇪 🇰🇼 🇶🇦 🇧🇭 🇴🇲 🇾🇪 🇮🇶 🇸🇾 🇯🇴 🇱🇧 🇵🇸 🇪🇬 🇸🇩 🇱🇾 🇹🇳 🇩🇿 🇲🇦 🇲🇷 🇸🇴 " +
        "🇩🇯 🇰🇲 🇹🇷 🇮🇷 🇵🇰 🇮🇳 🇧🇩 🇮🇩 🇲🇾 🇺🇸 🇬🇧 🇫🇷 🇩🇪 🇮🇹 🇪🇸 🇵🇹 🇳🇱 🇧🇪 🇨🇭 🇸🇪 🇳🇴 🇷🇺 " +
        "🇺🇦 🇨🇳 🇯🇵 🇰🇷 🇨🇦 🇲🇽 🇧🇷 🇦🇷 🇦🇺 🇿🇦 🇳🇬 🏳️ 🏴 🏁 🚩").split(" ")
    private val emoSymbols = ("💯 ✅ ☑️ ✔️ ❌ ❎ ➕ ➖ ✖️ ➗ ♾️ ‼️ ⁉️ ❓ ❔ ❕ ❗ 〰️ ⚠️ 🚫 ⛔ 📛 💢 ♨️ 💤 💬 💭 🗯️ " +
        "🔔 🔕 🎵 🎶 ☪️ ☮️ ♻️ ⚜️ 🔱 🔰 ⭕ 🛑 🔴 🟠 🟡 🟢 🔵 🟣 ⚫ ⚪ 🟤 🔺 🔻 🔸 🔹 🔶 🔷 ▶️ ⏸️ ⏹️ " +
        "⏺️ ⏭️ ⏮️ 🔀 🔁 🔂 ◀️ 🔼 🔽 ➡️ ⬅️ ⬆️ ⬇️ ↗️ ↘️ ↙️ ↖️ ↕️ ↔️ 🔄 🆗 🆕 🆓 🆒 🆙 🆘 ℹ️ 🔟 #️⃣ *️⃣").split(" ")

    private val emojiMap = mapOf(
        "هه" to "😂", "ههه" to "😂", "هههه" to "😂", "ضحك" to "😂", "كذا" to "😂", "بس" to "😅",
        "حب" to "❤️", "أحبك" to "❤️", "احبك" to "❤️", "قلبي" to "❤️", "حبيبي" to "😍", "حبيبتي" to "😍",
        "شكرا" to "🙏", "شكراً" to "🙏", "يعطيك" to "🙏", "تمام" to "👍", "اوكي" to "👌", "أبشر" to "👍",
        "ورد" to "🌹", "وردة" to "🌹", "زعلان" to "😢", "حزين" to "😢", "قهر" to "😤", "نار" to "🔥",
        "قهوة" to "☕", "مبروك" to "🎉", "عيد" to "🎉", "صباح" to "☀️", "مساء" to "🌙", "نوم" to "😴",
        "تصبح" to "😴", "رمضان" to "🌙", "الله" to "🤲", "سلام" to "👋", "مرحبا" to "👋", "هلا" to "👋",
        "love" to "❤️", "haha" to "😂", "lol" to "😂", "thanks" to "🙏", "ok" to "👌", "okay" to "👌",
        "happy" to "😊", "sad" to "😢", "fire" to "🔥", "coffee" to "☕", "hi" to "👋", "hello" to "👋",
        "yes" to "👍", "cool" to "😎", "party" to "🎉", "sleep" to "😴", "wow" to "😮"
    )

    // ===== بيانات إضافية =====

    private val kaomoji = listOf(
        "(✪‿✪)", "(◕‿◕)", "(づ｡◕‿‿◕｡)づ", "ʕ•ᴥ•ʔ", "(ᵔᴥᵔ)", "¯\\_(ツ)_/¯", "(╯°□°）╯︵ ┻━┻", "┬─┬ ノ( ゜-゜ノ)",
        "(ಥ﹏ಥ)", "(≧▽≦)", "(¬‿¬)", "(｡♥‿♥｡)", "( ͡° ͜ʖ ͡°)", "ಠ_ಠ", "(•_•)", "(⌐■_■)", "٩(◕‿◕)۶",
        "(☞ﾟヮﾟ)☞", "(ノ◕ヮ◕)ノ*:･ﾟ✧", "(•̀ᴗ•́)و", "(＾▽＾)", "(*^‿^*)", "(ᗒᗣᗕ)", "◉‿◉", "(✿◠‿◠)", "(•‿•)",
        "(。•́︿•̀。)", "(╥﹏╥)", "(≖‿≖)", "(つ✪‿✪)つ", "(ʘ‿ʘ)", "(҂◡_◡)", "(ง'̀-'́)ง", "(눈_눈)", "(°ロ°)☝",
        "(◍•ᴗ•◍)", "(´･ω･`)", "(•ө•)♡", "(๑˃ᴗ˂)ﻭ", "(⁎˃ᴗ˂⁎)", "(ᵕ—ᴗ—)", "(˘▾˘)", "(＾• ω •＾)"
    )

    private val greetCards = listOf(
        "صباح الخير ☀️", "مساء الخير 🌙", "كل عام وأنتم بخير 🌙", "جمعة مباركة 🕌", "تصبح على خير 😴",
        "أحبك ❤️", "مبروك 🎉", "شكراً لك 🌹", "الله يعطيك العافية 💪", "ما شاء الله 🤲", "عيدكم مبارك 🎊",
        "يا هلا والله 👋", "بالتوفيق ✨", "الحمد لله ❤️", "اشتقت لك 🥺", "لا تتأخر ⏰"
    )
    private val comboCards = listOf(
        "😎🔥", "😂😂😂", "🥺👉👈", "❤️‍🔥", "🙏✨", "👏👏👏", "😍😍", "🤣🤣", "💪😎", "🔥🔥🔥", "😭😭", "🤔💭",
        "✌️😄", "🫶❤️", "🎉🎊", "👑✨", "💯🔥", "😴💤"
    )
    private val helloCards = listOf(
        "اهلاً", "أهلاً وسهلاً", "يا هلا", "مرحباً", "حياك الله", "هلا والله", "نورت", "منوّر",
        "السلام عليكم", "وعليكم السلام", "كيف الحال؟", "الله يسلمك", "تشرفنا", "يا هلا بك", "ضيّفتنا", "نور المكان"
    )

    private val emoKw = mapOf(
        "قلب" to "❤️ 💕 💖 💗 💙 💚 💛 🧡 💜 🖤 🤍", "حب" to "❤️ 😍 🥰 😘 💕", "love" to "❤️ 😍 🥰 😘 💕",
        "heart" to "❤️ 💕 💖 💗 💙 💚", "ضحك" to "😂 🤣 😆 😄 😹", "laugh" to "😂 🤣 😆 😄", "حزن" to "😢 😭 😞 💔 🥺",
        "sad" to "😢 😭 😞 💔", "نار" to "🔥", "fire" to "🔥", "ورد" to "🌹 🌸 🌺 🌷 🌻 💐", "flower" to "🌹 🌸 🌺 🌷 🌻 💐",
        "قهوة" to "☕ 🍵", "coffee" to "☕ 🍵", "طعام" to "🍔 🍕 🍟 🍗 🥗", "food" to "🍔 🍕 🍟 🍗 🥗",
        "قطة" to "🐱 😺 😸 😻", "cat" to "🐱 😺 😸 😻", "كلب" to "🐶 🐕", "dog" to "🐶 🐕", "سيارة" to "🚗 🚕 🚙 🏎️",
        "car" to "🚗 🚕 🚙 🏎️", "علم" to "🏳️ 🏴 🏁 🚩 🇸🇦", "flag" to "🏳️ 🏴 🏁 🚩", "سعودية" to "🇸🇦", "شمس" to "☀️ 🌞",
        "sun" to "☀️ 🌞", "قمر" to "🌙 🌛 🌜", "moon" to "🌙 🌛 🌜", "نجمة" to "⭐ 🌟 ✨", "star" to "⭐ 🌟 ✨",
        "مبروك" to "🎉 🎊 🥳 👏", "congrats" to "🎉 🎊 🥳 👏", "عيد" to "🌙 🎉 🎁 🕌", "رمضان" to "🌙 🕌 🤲 ⭐",
        "دعاء" to "🤲 🙏", "pray" to "🤲 🙏", "شكرا" to "🙏 💐 ❤️", "thanks" to "🙏 💐 ❤️", "نوم" to "😴 💤 🌙",
        "sleep" to "😴 💤 🌙", "غضب" to "😡 😠 🤬 😤", "angry" to "😡 😠 🤬 😤", "خوف" to "😱 😨 😰", "fear" to "😱 😨 😰",
        "تفكير" to "🤔 💭", "think" to "🤔 💭", "مال" to "💰 💵 💸 🤑", "money" to "💰 💵 💸 🤑", "هاتف" to "📱 ☎️ 📞",
        "phone" to "📱 ☎️ 📞", "كتاب" to "📚 📖", "book" to "📚 📖", "ساعة" to "⏰ ⌚ 🕐", "clock" to "⏰ ⌚ 🕐",
        "بحر" to "🌊 🏖️ 🐬", "sea" to "🌊 🏖️ 🐬", "مطر" to "🌧️ ☔", "rain" to "🌧️ ☔", "ثلج" to "❄️ ☃️", "snow" to "❄️ ☃️",
        "رياضة" to "⚽ 🏀 🏈 🎾", "sport" to "⚽ 🏀 🏈 🎾", "كرة" to "⚽ 🏀", "ball" to "⚽ 🏀", "موسيقى" to "🎵 🎶 🎧 🎤",
        "music" to "🎵 🎶 🎧 🎤", "هدية" to "🎁 🎀", "gift" to "🎁 🎀", "ابتسامة" to "😀 😃 😊 🙂 😁", "smile" to "😀 😃 😊 🙂 😁",
        "غمزة" to "😉 😜", "wink" to "😉 😜", "بكاء" to "😭 😢", "cry" to "😭 😢", "قبلة" to "😘 😗 💋", "kiss" to "😘 😗 💋",
        "يد" to "👍 👏 🙌 🤝 ✌️ 👋", "hand" to "👍 👏 🙌 🤝 ✌️ 👋", "اعجاب" to "👍 👏 🔥", "like" to "👍 ❤️ 👏",
        "طائرة" to "✈️ 🛫", "plane" to "✈️ 🛫", "بيت" to "🏠 🏡", "home" to "🏠 🏡", "تحية" to "👋 🤚", "hi" to "👋 🤚"
    )

    // ===== الخطوط =====
    private val fonts = Fonts.list
    private val assetSet: Set<String> by lazy { try { assets.list("")?.toSet() ?: emptySet() } catch (e: Throwable) { emptySet() } }
    private val faceCache = HashMap<Int, Typeface>()

    private fun makeTypeface(i: Int): Typeface {
        val fam = fonts[i].second
        if (fam.startsWith("asset:")) {
            faceCache[i]?.let { return it }
            val f = try { Typeface.createFromAsset(assets, fam.removePrefix("asset:")) } catch (e: Throwable) { Typeface.DEFAULT }
            faceCache[i] = f
            return f
        }
        return if (fam.isEmpty()) Typeface.DEFAULT else Typeface.create(fam, Typeface.NORMAL)
    }

    // ===== الأدوات (بترتيب القراءة) =====
    private class Tool(val id: String, val label: String)

    private val tools = listOf(
        Tool("shape", "شكل لوحة\nالمفاتيح"),
        Tool("clip", "الحافظة"), Tool("font", "الخط"),
        Tool("calc", "حاسبة"), Tool("float", "كيبورد متحرك"),
        Tool("langs", "اللغات ولوحة\nالمفاتيح"), Tool("sound", "صوت لوحة\nالمفاتيح"),
        Tool("light", "إضاءة لوحة\nالمفاتيح"), Tool("size", "حجم لوحة\nالمفاتيح"),
        Tool("numrow", "صف الارقام\nالعلوية"), Tool("cursor", "مؤشر الكتابة"),
        Tool("custom", "تخصيص شريط\nالادوات"), Tool("toolbar", "شريط الأدوات"),
        Tool("correct", "التصحيح و\nالترشيح"), Tool("onehand", "طريقة اليد\nالواحدة"),
        Tool("copytr", "انسخ للترجمة"),
        Tool("swipe", "الكتابة بالتمرير"), Tool("cursortool", "أداة المؤشر"),
        Tool("translate", "ترجمة"), Tool("decor", "زخرفة"),
        Tool("fontsize", "حجم الخط"), Tool("switchime", "تبديل لوحة\nالمفاتيح")
    )

    // أدوات انتقلت إلى التطبيق: لا تظهر في لوحة المفاتيح
    private val shownTools = tools.filter { it.id !in setOf("sound", "numrow", "cursor", "correct", "swipe", "cursortool") }

    // ===== الحالة =====
    private var mode = Mode.LETTERS
    private var page = ""
    private var emojiCat = 7
    private var emojiTab = 0
    private var emojiScrollX = -1
    private val recentEmojis = mutableListOf<String>()
    private val bigrams = HashMap<String, Int>()
    private var closedKey: String? = null
    private var isAr = true
    private var shift = 0
    private var numAr = false
    private var scale = 1f
    private var translating = false

    // ===== الذكاء الاصطناعي: محادثة أصلية داخل الكيبورد =====
    private var aiOn = false
    private var aiBox: LinearLayout? = null
    private var aiTop: LinearLayout? = null
    private var aiScroll: ScrollView? = null
    private var aiList: LinearLayout? = null
    private var aiIn: LinearLayout? = null
    private var aiInput: TextView? = null
    private var aiCur: TextView? = null
    private val aiBuf = StringBuilder()
    private val aiMsgs = ArrayList<AiChat.Msg>()
    private var aiBusy = false
    private var aiErr: String? = null
    private var aiCall: AiChat.Call? = null
    private var aiSig = 0
    private var aiStick = true
    @Volatile private var aiFlushing = false
    @Volatile private var aiReq = 0
    @Volatile private var aiLive = ""
    private val aiFlush = Runnable {
        aiFlushing = false
        aiShow(aiLive)
    }
    private val trBuf = StringBuilder()
    private var trCur = 0
    private var trScroll: HorizontalScrollView? = null
    private var trTapX = 0f
    private var trTapY = 0f
    private var trScrollPending = false
    private var trSrc = "ar"
    private var trTgt = "en"
    private var langPick = 0
    private var trView: TextView? = null
    private var trPreview = ""
    private var trPreviewFor = ""
    private var clipTab = 0
    private var clipLock = false
    private var trashArmed = 0L
    private var emoSearch = false
    private val emoBuf = StringBuilder()
    private var selMode = false
    private var wordMode = false
    private var swipeAlts: List<String> = emptyList()
    private var swipeLast = ""
    private var swipePre = ""
    private var pendingCopy = ""
    private var pendingCopyAt = 0L
    private var ownClip = 0L
    private var settingsScroll = 0
    private var pageScroll = 0
    private var settingsSv: ScrollView? = null
    private var pageSv: ScrollView? = null
    private lateinit var frame: FrameLayout
    private lateinit var rootView: BgLayout
    private lateinit var grip: GripView
    private var sidePanel: LinearLayout? = null
    private lateinit var topBox: LinearLayout
    private lateinit var toolbarBox: LinearLayout
    private lateinit var content: LinearLayout
    private lateinit var status: TextView
    private var calcDisplay: CalcDisplay? = null
    private var calcExpr = ""
    private var popup: PopupWindow? = null
    private val clips = mutableListOf<String>()
    private val pins = mutableSetOf<String>()
    private val phrases = mutableListOf<String>()
    private val learned = HashMap<String, Int>()
    private var sugg: List<String> = emptyList()
    private var bgBitmap: Bitmap? = null
    private val hasBg get() = bgBitmap != null || Pal.backdrop
    // لون شريط/لوحة: شفاف جدًا في السمة الزجاجية، نصف شفاف فوق صورة أو خلفية تصميم، وإلا كما هو
    private fun seeThru(c: Int, a: Int) = when {
        Pal.glass -> withA(Color.WHITE, 0x26)
        hasBg -> withA(c, a * Pal.seeP / 100)
        else -> c
    }
    private val translators = HashMap<String, Translator>()
    private val calCache = HashMap<String, Float>()

    // ===== الإعدادات (تُقرأ من التفضيلات عند كل رسم) =====
    private var themeIdx = 0
    private var fontIdx = -1
    private var tf: Typeface = Typeface.DEFAULT
    private var fontScale = 1f
    private var soundOn = false
    private var soundVol = 60
    private var vibOn = true
    private var lightLevel = 1f
    private var glowOn = false
    private var longMs = 330L
    private var edgeGlow = false
    private var numRow = false
    private var numRowAr = false
    private var handMode = 0
    private var handW = 80
    private var floating = false
    private var floatW = 80
    private var floatX = 50f
    private var sugOn = true
    private var emojiSugOn = true
    private var learnOn = true
    private var toolbarOn = true
    private var barSize = 1
    private var toolHidden: Set<String> = emptySet()
    private var swipeOn = false
    private var trailOn = true
    private var autoTr = false
    private var lastClipSeen = ""
    private var keyShape = 0
    private var bottomPad = 0
    private var incognito = false
    private var appLangOn = true
    private var smartField = true
    private var snipOn = true
    private var snipRaw = "\u0000"
    private var snipMap: Map<String, String> = emptyMap()
    private var snipHit: Pair<String, String>? = null

    private val prefs by lazy { getSharedPreferences("kb", Context.MODE_PRIVATE) }
    private val cm by lazy { getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager }
    private val am by lazy { getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener { onClipChanged() }
    private val hideStatus = Runnable { status.visibility = View.GONE }
    // التطبيق (الشاشة الرئيسية) يغيّر تصميمًا أو إعدادًا فيوقظ اللوحة لتعيد الرسم فورًا
    private val extListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == "appTick") mainH.post { onExternalPrefs() }
    }
    private val trRun = Runnable { liveTranslate() }

    private fun loadPrefs() {
        scale = prefs.getInt("scale", 100) / 100f
        // التلفاز: التصميم والخط الأصليان فقط (بلا خلفيات زجاجية ثقيلة ولا خطوط إضافية)
        themeIdx = if (isTv) 0 else prefs.getInt("theme", 0).coerceIn(0, KeyboardTheme.themes.size - 1)
        val f = if (isTv) 0 else prefs.getInt("font", 0).coerceIn(0, fonts.size - 1)
        if (f != fontIdx) {
            fontIdx = f
            tf = makeTypeface(f)
            calCache.clear()
        }
        fontScale = prefs.getInt("fontScale", 100) / 100f
        soundOn = prefs.getBoolean("sound", false)
        soundVol = prefs.getInt("soundVol", 60)
        vibOn = prefs.getBoolean("vib", true)
        lightLevel = prefs.getInt("light", 100) / 100f
        glowOn = prefs.getBoolean("glow", true)
        longMs = prefs.getInt("longMs", 330).toLong().coerceIn(150L, 600L)
        edgeGlow = prefs.getBoolean("edgeGlow", false)
        numRow = prefs.getBoolean("numRow", false)
        numRowAr = prefs.getBoolean("numRowAr", false)
        numAr = prefs.getBoolean("numAr", false)
        handMode = prefs.getInt("handMode", 0)
        handW = prefs.getInt("handW", 80)
        floating = prefs.getBoolean("floating", false)
        floatW = prefs.getInt("floatW", 80)
        floatX = prefs.getFloat("floatXf", 50f)
        sugOn = prefs.getBoolean("sugOn", true)
        emojiSugOn = prefs.getBoolean("emojiSugOn", true)
        learnOn = prefs.getBoolean("learnOn", true)
        toolbarOn = prefs.getBoolean("toolbarOn", true)
        barSize = prefs.getInt("barSize", 1)
        toolHidden = (prefs.getString("toolHidden", "") ?: "").split(",").filter { it.isNotEmpty() }.toSet()
        swipeOn = prefs.getBoolean("swipeOn", false) && !isTv
        trailOn = prefs.getBoolean("trailOn", true)
        autoTr = prefs.getBoolean("autoTr", false)
        keyShape = prefs.getInt("keyShape", 0)
        bottomPad = prefs.getInt("bottomPad", 0)
        incognito = prefs.getBoolean("incognito", false)
        appLangOn = prefs.getBoolean("appLang", true)
        smartField = prefs.getBoolean("smartField", true)
        snipOn = prefs.getBoolean("snipOn", true)
        val sr = Snips.rawOf(prefs)
        if (sr != snipRaw) {
            snipRaw = sr
            snipMap = Snips.load(prefs).toMap()
        }
        if (isTv) {
            // التلفاز: ثلاث أدوات فقط (الحافظة والترجمة والذكاء الاصطناعي)، فلا رموز تعبيرية ولا اختصارات ولا يد واحدة
            emojiSugOn = false
            snipOn = false
            toolbarOn = true
            handMode = 0
            floating = false
            // المنسوخ يُحفظ تلقائيًا في سجل الحافظة فقط، ولا يستبدل شريط الأدوات بشريط «لصق / ترجمة» ولا تظهر فقاعة عائمة
            autoTr = false
        }
        autoCorrect = false
        Pal.glassStyle = prefs.getInt("glassStyle", 0)
        Pal.apply(KeyboardTheme.themes[themeIdx], lightLevel)
    }

    // يحسب حجم النص (بكسل) الذي يعطي نفس حجم الحبر المقيس في صور المرجع بغض النظر عن خط الجهاز
    private fun calib(sample: String, tw: Float, th: Float): Float {
        val key = sample + "|" + fontIdx
        val hit = calCache[key]
        if (hit != null) return hit * base() / 1080f
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.typeface = tf
        p.textSize = 100f
        val r = Rect()
        p.getTextBounds(sample, 0, sample.length, r)
        val a = if (r.width() > 0 && tw > 0f) tw / r.width() else 0f
        val h = if (r.height() > 0 && th > 0f) th / r.height() else 0f
        val k = if (a > 0f && h > 0f) (a + h) / 2f else max(a, h)
        val v = if (k > 0f) 100f * k else 60f
        calCache[key] = v
        return v * base() / 1080f
    }

    private fun calSize(cal: Int): Float = when (cal) {
        1 -> calib("ض", 73f, 0f)   // تكبير أيقونة الحرف العربي
        2 -> calib("q", 34f, 50f)   // تكبير أيقونة الحرف اللاتيني
        3 -> calib("5", 33f, 47f)
        4 -> calib("0", 32f, 45f)
        6 -> calib("Termux", 137f, 31f)
        else -> 0f
    }

    // حجم خط أسماء الأدوات (يطابق عرض الحبر المقيس لعدة كلمات، بالخط الافتراضي دائمًا)
    private fun labelPx(): Float {
        val hit = calCache["lbl"]
        if (hit != null) return hit * base() / 1080f
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.textSize = 100f
        val samples = listOf(
            "ترجمة" to 94f, "زخرفة" to 87f, "الحافظة" to 121f, "حاسبة" to 97f, "الخط" to 76f,
            "كيبورد متحرك" to 207f, "مؤشر الكتابة" to 187f, "انسخ للترجمة" to 206f,
            "أداة المؤشر" to 178f, "حجم الخط" to 167f
        )
        var t = 0f
        var m = 0f
        val r = Rect()
        for ((s, w) in samples) {
            p.getTextBounds(s, 0, s.length, r)
            if (r.width() > 0) {
                t += w
                m += r.width()
            }
        }
        val v = if (m > 0f) 100f * t / m else 38f
        calCache["lbl"] = v
        return v * base() / 1080f
    }

    // ================= دورة الحياة =================

    override fun onCreate() {
        super.onCreate()
        TvLog.install(this)   // يسجّل آخر انهيار ليظهر في الشاشة الرئيسية
        // كل خطوة محمية وحدها: بيانات محفوظة تالفة لا يجوز أن تمنع اللوحة من العمل أصلًا
        step("ar") { isAr = prefs.getBoolean("ar", true) }
        step("clipLock") { clipLock = prefs.getBoolean("clipLock", false) }
        step("clips") { loadList("clips", clips) }
        step("pins") {
            val p = mutableListOf<String>()
            loadList("pins", p)
            pins.addAll(p)
        }
        step("phrases") {
            if (prefs.contains("phrases")) loadList("phrases", phrases)
            else phrases.addAll(listOf("السلام عليكم ورحمة الله وبركاته", "تم ✅", "أبشر", "الله يعطيك العافية"))
        }
        step("words") { loadWords() }
        step("emojis") {
            loadList("recentEmojis", recentEmojis)
            if (recentEmojis.isNotEmpty()) emojiCat = 0
        }
        step("clipSeen") { lastClipSeen = clipText() }
        step("clipListener") { cm.addPrimaryClipChangedListener(clipListener) }
        step("codeReceiver") {
            val f = IntentFilter("com.example.axoncallm92.OTP_CODE")
            if (Build.VERSION.SDK_INT >= 33) registerReceiver(codeReceiver, f, Context.RECEIVER_EXPORTED)
            else registerReceiver(codeReceiver, f)
        }
        step("prefsListener") { prefs.registerOnSharedPreferenceChangeListener(extListener) }
        step("bigDicts") { loadBigDicts() }
        step("watchShots") { watchShots() }
    }

    /** ينفّذ خطوة تهيئة ويسجّل خطأها بدل أن يُسقط الخدمة */
    private inline fun step(name: String, body: () -> Unit) {
        try { body() } catch (t: Throwable) { TvLog.note(this, "تهيئة: $name", t) }
    }

    private fun onExternalPrefs() {
        if (!::content.isInitialized || !isInputViewShown) return
        render()
    }

    override fun onDestroy() {
        step("aiCancel") { aiCall?.cancel() }
        step("removeAiFlush") { mainH.removeCallbacks(aiFlush) }
        step("hideTrBubble") { hideTrBubble() }
        step("hidePill") { hidePill() }
        step("unregisterShots") {
            shotObserver?.let { contentResolver.unregisterContentObserver(it) }
            shotObserver = null
        }
        step("removeClipListener") { cm.removePrimaryClipChangedListener(clipListener) }
        step("removeCodeReceiver") { runCatching { unregisterReceiver(codeReceiver) } }
        step("removePrefsListener") { prefs.unregisterOnSharedPreferenceChangeListener(extListener) }
        step("closeTranslators") { for (t in translators.values) t.close() }
        // بدون هذا تتسرّب ٥ خيوط في كل مرة تُعاد تهيئة اللوحة (تبديل لوحة أو تغيير إعداد)
        step("shutdownPools") {
            shotExec.shutdownNow()
            gifPool.shutdownNow()
        }
        step("trimCaches") { trimCaches(hard = true) }
        super.onDestroy()
    }

    /**
     * يفرّغ كاشات الذاكرة.
     * hard = اللوحة تُغلق أو النظام يطلب ذاكرة بإلحاح → نُفرّغ كل شيء.
     * غير ذلك = الحقل أُغلق → نُصغّر فقط، حتى لا يُعاد تنزيل GIF في كل مرة.
     */
    private fun trimCaches(hard: Boolean) {
        try {
            gifWaiting.clear()
            gifLoading.clear()
            if (hard) {
                gifBytes.clear()
                thumbs.clear()
                bgBitmap = null
            } else {
                // الأقدم استخدامًا أولًا (كلا الكاشين accessOrder = true)
                var g = 0
                while (gifCacheBytes > 4L * 1024 * 1024 && gifBytes.isNotEmpty() && g++ < 512) {
                    val k = gifBytes.keys.firstOrNull() ?: break
                    gifBytes.remove(k)
                }
                var n = 0
                while (thumbs.size > 8 && n++ < 512) {
                    val k = thumbs.keys.firstOrNull() ?: break
                    thumbs.remove(k)
                }
            }
        } catch (t: Throwable) { }
    }

    // النظام يطلب ذاكرة: نُفرّغ الكاشات قبل أن يقتل عملية اللوحة
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        trimCaches(hard = level >= android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW)
    }

    override fun onLowMemory() {
        super.onLowMemory()
        trimCaches(hard = true)
    }

    override fun onEvaluateFullscreenMode(): Boolean = false

    // التلفاز: تظهر اللوحة دائمًا، حتى لو كان الريموت أو لوحة مفاتيح متصلة تُبلّغ النظام بوجود لوحة فعلية
    // (الافتراضي في أندرويد يخفي لوحة الشاشة حينها فيبدو أن الكيبورد لا يعمل)
    override fun onEvaluateInputViewShown(): Boolean = if (isTv) true else super.onEvaluateInputViewShown()

    override fun onShowInputRequested(flags: Int, configChange: Boolean): Boolean {
        val shown = super.onShowInputRequested(flags, configChange)
        return if (isTv) true else shown
    }

    // التلفاز: اللوحة تطفو فوق التطبيق بدل أن تُصغّر محتواه، فيظهر التطبيق نفسه على جانبيها
    // بدل الفراغ الأسود (والتطبيق يرفع الحقل تلقائيًا إن كان خلف اللوحة). الجوال يبقى على الافتراضي.
    override fun onComputeInsets(outInsets: InputMethodService.Insets) {
        super.onComputeInsets(outInsets)
        if (isTv) {
            val h = window?.window?.decorView?.height ?: 0
            if (h > 0) outInsets.contentTopInsets = h
        }
    }

    override fun onCreateInputView(): View {
        step("loadPrefs") { loadPrefs() }
        step("loadBg") { if (bgBitmap == null) bgBitmap = loadBg() }
        val root = BgLayout().apply {
            bmp = bgBitmap
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
        }
        rootView = root
        grip = GripView(this, base(), { dx -> dragFloat(dx) }, { saveFloat() })
        topBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        toolbarBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        status = TextView(this).apply {
            setOnClickListener { undoAction?.let { u -> undoAction = null; visibility = View.GONE; u() } }
            setTextColor(cHint)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(2), dp(8), dp(2))
            maxLines = 3
            ellipsize = TextUtils.TruncateAt.END
            visibility = View.GONE
        }
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
        }
        val aBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            visibility = View.GONE
        }
        val aTop = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val aList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            setPadding(dp(8), dp(6), dp(8), dp(6))
        }
        val aScroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            isFillViewport = true
            addView(aList, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        val aIn = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        // يلتصق العرض بآخر رسالة أثناء وصول الرد، إلا إن صعد المستخدم ليقرأ ما سبق
        aList.addOnLayoutChangeListener { _, _, t, _, b, _, ot, _, ob ->
            if (aiStick && (b - t) != (ob - ot)) aScroll.scrollTo(0, b - t)
        }
        aScroll.setOnScrollChangeListener { v, _, y, _, _ ->
            aiStick = y + v.height >= aList.height - dp(24)
        }
        aBox.addView(aTop, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        aBox.addView(aScroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(100)))
        aBox.addView(aIn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        aiBox = aBox
        aiTop = aTop
        aiScroll = aScroll
        aiList = aList
        aiIn = aIn
        aiInput = null
        aiCur = null
        aiSig = 0
        root.addView(grip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(18)))
        root.addView(aBox, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(topBox)
        root.addView(toolbarBox)
        root.addView(status)
        root.addView(content)
        frame = FrameLayout(this)
        frame.addView(root, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.START))
        render()
        return frame
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        try {
            startInputInner(info, restarting)
        } catch (t: Throwable) {
            TvLog.note(this, "خطأ فتح الحقل", t)
            // نرجع لحالة نظيفة ونرسم لوحة الحروف بدل أن تبقى اللوحة فارغة أو تنهار
            try {
                mode = Mode.LETTERS
                translating = false
                emoSearch = false
                gifSearch = false
                page = ""
                if (::content.isInitialized) render()
            } catch (t2: Throwable) { }
        }
    }

    private fun startInputInner(info: EditorInfo?, restarting: Boolean) {
        watchShots()
        hidePill()
        loadPrefs()
        if (!restarting) pickLang(info)
        shift = 0
        langPick = 0
        translating = false
        trBuf.setLength(0)
        trCur = 0
        emoSearch = false
        emoBuf.setLength(0)
        gifSearch = false
        if (!restarting) aiClose(false)
        swipeAlts = emptyList()
        page = ""
        val cls = (info?.inputType ?: 0) and InputType.TYPE_MASK_CLASS
        mode = if (cls == InputType.TYPE_CLASS_NUMBER || cls == InputType.TYPE_CLASS_PHONE) Mode.NUMPAD else Mode.LETTERS
        // احتياط: بعض الأجهزة لا تُبلغ لوحة المفاتيح بالنسخ وهي مخفية، فنقارن الحافظة عند فتح الحقل
        run {
            val now = try { clipText() } catch (e: Throwable) { "" }
            if (now.isNotBlank() && now != lastClipSeen) {
                lastClipSeen = now
                addClip(now)
                clipChip = ""
            }
        }
        if (::content.isInitialized) render()
        if (translating && trBuf.isNotEmpty()) scheduleTrPreview(200)
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        try {
            popup?.dismiss()
            mode = Mode.LETTERS
            shift = 0
            translating = false
            langPick = 0
            emoSearch = false
            page = ""
            aiClose(false)
            if (::status.isInitialized) status.removeCallbacks(trRun)
            // الحقل أُغلق: نُفرغ ما لا يُحتاج حتى لا تكبر ذاكرة اللوحة بين الاستخدامات
            trimCaches(hard = false)
        } catch (t: Throwable) {
            TvLog.note(this, "خطأ إغلاق الحقل", t)
        }
        super.onFinishInputView(finishingInput)
    }

    override fun onUpdateSelection(
        oldSelStart: Int, oldSelEnd: Int, newSelStart: Int, newSelEnd: Int,
        candidatesStart: Int, candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        if (mode == Mode.LETTERS && !translating && !aiActive()) {
            refreshTop()   // محمي داخليًا
        }
    }

    // ================= الإطار (عرض اللوحة، اليد الواحدة، المتحرك) =================

    private fun kbW(): Float = when {
        isTv -> 0.58f   // التلفزيون: لوحة متوسطة في المنتصف مثل Gboard
        floating -> floatW / 100f
        handMode != 0 -> handW / 100f
        else -> 1f
    }

    private fun applyFrame() {
        val sw = resources.displayMetrics.widthPixels
        val w = (sw * kbW()).toInt()
        val lp = rootView.layoutParams as FrameLayout.LayoutParams
        lp.width = w
        lp.gravity = Gravity.BOTTOM or Gravity.START
        lp.leftMargin = when {
            isTv -> (sw - w) / 2
            floating -> ((sw - w) * floatX / 100f).toInt()
            handMode == 1 -> sw - w
            else -> 0
        }
        rootView.layoutParams = lp
        val b = base()
        var sd = (b * KeyboardTheme.PAD_SIDE).toInt()
        var top = (b * KeyboardTheme.PAD_TOP).toInt()
        var bot = (b * KeyboardTheme.PAD_BOTTOM).toInt() + dp(bottomPad)
        var ctop = (b * KeyboardTheme.CONTENT_TOP).toInt()
        when (mode) {
            Mode.EMOJI -> { sd = 0; top = 0; bot = 0; ctop = 0 }
            Mode.CLIP -> { sd = 0; bot = 0; ctop = 0 }
            Mode.CALC -> { sd = 0; top = 0; ctop = 0; bot = (b * 0.0059f).toInt() + dp(bottomPad) }
            else -> {}
        }
        rootView.setPadding(sd, top, sd, bot)
        rootView.clipToPadding = false
        rootView.clipChildren = false
        val tlp = toolbarBox.layoutParams as LinearLayout.LayoutParams
        tlp.setMargins(-sd, 0, -sd, 0)
        toolbarBox.layoutParams = tlp
        rootView.setBackgroundColor(if (Pal.glass) Color.TRANSPARENT else cBg)
        content.setPadding(0, ctop, 0, 0)
        status.setTextColor(cHint)
        grip.visibility = if (floating) View.VISIBLE else View.GONE
        frame.setBackgroundColor(if ((floating || handMode != 0) && !Pal.glass) cBg else Color.TRANSPARENT)

        sidePanel?.let { frame.removeView(it) }
        sidePanel = null
        if (handMode != 0 && !floating && !isTv) {
            val sideW = sw - w
            val btn = min(sideW * 0.74f, b * 0.17f).toInt()
            val panel = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                layoutDirection = View.LAYOUT_DIRECTION_LTR
            }
            panel.addView(Key(kind = kRound, icon = icExpand) {
                prefs.edit().putInt("handMode", 0).apply()
                render()
            }, LinearLayout.LayoutParams(btn, btn))
            panel.addView(Key(kind = kRound, icon = icSwap) {
                prefs.edit().putInt("handMode", if (handMode == 1) 2 else 1).apply()
                render()
            }, LinearLayout.LayoutParams(btn, btn).apply { topMargin = btn / 3 })
            frame.addView(panel, FrameLayout.LayoutParams(sideW, ViewGroup.LayoutParams.MATCH_PARENT,
                if (handMode == 1) Gravity.START else Gravity.END))
            sidePanel = panel
        }
    }

    private fun dragFloat(dx: Float) {
        val sw = resources.displayMetrics.widthPixels
        val free = sw - (sw * kbW()).toInt()
        if (free <= 0) return
        floatX = (floatX + dx * 100f / free).coerceIn(0f, 100f)
        val lp = rootView.layoutParams as FrameLayout.LayoutParams
        lp.leftMargin = (free * floatX / 100f).toInt()
        rootView.layoutParams = lp
    }

    private fun saveFloat() {
        prefs.edit().putFloat("floatXf", floatX).apply()
    }

    // ================= الرسم العام =================

    private fun render() {
        try {
            renderInner()
            tvRestore()
        } catch (t: Throwable) {
            TvLog.note(this, "خطأ رسم اللوحة", t)
            mode = Mode.LETTERS
            page = ""
            translating = false
            emoSearch = false
            aiOn = false
            try {
                renderInner()
            } catch (t2: Throwable) {
                TvLog.note(this, "خطأ رسم ثانٍ", t2)
                // لا شيء: نترك الشاشة كما هي بدل أن ينهار التطبيق
            }
            try {
                showStatus("تعذّر رسم الصفحة (" + t.javaClass.simpleName + ")")
            } catch (t3: Throwable) {
            }
        }
    }

    private fun renderInner() {
        popup?.dismiss()
        loadPrefs()
        applyFrame()
        aiApply()
        calcDisplay = null
        settingsSv = null
        pageSv = null
        topBox.removeAllViews()
        toolbarBox.removeAllViews()
        content.removeAllViews()
        trView = null
        val trOk = translating && mode != Mode.CALC && mode != Mode.CLIP &&
            mode != Mode.SETTINGS && mode != Mode.PAGE
        if (trOk) topBox.addView(trPanel())
        when (mode) {
            Mode.CALC -> buildCalc()
            Mode.CLIP -> buildClip()
            else -> {
                refreshTop()
                if (trOk && langPick != 0) {
                    buildLangGrid()
                } else when (mode) {
                    Mode.LETTERS -> if (isAr) buildArabic() else buildEnglish()
                    Mode.NUMPAD -> buildNumpad()
                    Mode.SYM1 -> buildSym1()
                    Mode.SYM2 -> buildSym2()
                    Mode.EMOJI -> buildEmoji()
                    Mode.GIF -> buildGif()
                    Mode.SETTINGS -> buildSettings()
                    Mode.PAGE -> buildPage(page)
                    else -> {}
                }
            }
        }
    }

    private fun go(m: Mode) {
        // التلفاز: لا حاسبة ولا رموز تعبيرية ولا GIF ولا إعدادات (الحافظة والترجمة والذكاء الاصطناعي فقط)
        val to = if (isTv && (m == Mode.CALC || m == Mode.EMOJI || m == Mode.GIF ||
                m == Mode.SETTINGS || m == Mode.PAGE)) Mode.LETTERS else m
        mode = to
        if (to != Mode.LETTERS) emoSearch = false
        render()
    }

    // يُستدعى مع كل ضغطة زر وكل حركة مؤشّر: خطأ واحد هنا كان يُسقط اللوحة أثناء الكتابة
    private fun refreshTop() {
        try {
            refreshTopInner()
        } catch (t: Throwable) {
            TvLog.note(this, "خطأ الشريط العلوي", t)
            // نعود لشريط آمن بلا اقتراحات بدل أن تنهار اللوحة
            try {
                sugg = emptyList()
                snipHit = null
                if (::toolbarBox.isInitialized) {
                    toolbarBox.removeAllViews()
                    toolbarBox.addView(if (!toolbarOn) miniBar() else toolbar())
                }
            } catch (t2: Throwable) { }
        }
    }

    private fun refreshTopInner() {
        if (!::toolbarBox.isInitialized) return
        if (mode == Mode.CALC || mode == Mode.CLIP) return
        sugg = if (mode == Mode.LETTERS && !translating && !emoSearch && !aiActive() && sugOn && !isPassword()) candidates() else emptyList()
        snipHit = null
        if (snipOn && snipMap.isNotEmpty() && mode == Mode.LETTERS && !translating && !emoSearch && !gifSearch && !aiActive() && !isPassword()) {
            val tk = lastToken()
            val sv = snippetFor(tk)
            if (sv != null) snipHit = tk to sv
        }
        toolbarBox.removeAllViews()
        val hasSel = mode == Mode.LETTERS && !translating && !aiActive() && !emoSearch && !gifSearch &&
            !isPassword() && !(currentInputConnection?.getSelectedText(0)).isNullOrEmpty()
        when {
            hasSel -> toolbarBox.addView(selectionBar())
            mode == Mode.EMOJI || (!isTv && (mode == Mode.SYM1 || mode == Mode.SYM2 || mode == Mode.NUMPAD)) -> {}
            mode == Mode.GIF -> {}
            gifSearch && mode == Mode.LETTERS -> toolbarBox.addView(gifSearchBar())
            emoSearch && mode == Mode.LETTERS -> toolbarBox.addView(emojiSearchBar())
            codeChipActive() && mode == Mode.LETTERS && !translating && !aiActive() && !emoSearch && !gifSearch ->
                toolbarBox.addView(codeBar())
            sugg.isNotEmpty() || snipHit != null -> toolbarBox.addView(suggestionBar())
            mode == Mode.LETTERS && !translating && !aiActive() && clipChipActive() -> toolbarBox.addView(clipBar())
            !toolbarOn -> toolbarBox.addView(miniBar())
            else -> toolbarBox.addView(toolbar())
        }
    }

    // ================= الشريط العلوي =================

    private fun pillDrawable(): GradientDrawable = GradientDrawable().apply {
        cornerRadius = barPx() / 2f
        setColor(seeThru(cBar, 0xD8))
        setStroke(max(1, (base() * 0.0042f).toInt()), cBarEdge)
    }

    // الشريط الدائري: الأزرار تمتد على عرض الشاشة كله (120 بكسل لكل خانة عند 1080) والخلفية الدائرية مُنزاحة من الجانبين
    // خلفية الأشرطة في السمة الزجاجية: كبسولة زجاج مصنفر
    private inner class GlassBar(private val inset: Int, private val bottomInset: Int) : Drawable() {
        private val rect = RectF()
        private val a = IntArray(2)
        private val b = IntArray(2)

        override fun draw(c: Canvas) {
            val v = callback as? View ?: return
            rect.set(bounds.left + inset.toFloat(), bounds.top.toFloat(),
                bounds.right - inset.toFloat(), bounds.bottom - bottomInset.toFloat())
            v.getLocationInWindow(a)
            rootView.getLocationInWindow(b)
            Glass.ensure(bgBitmap)
            Glass.drawFrost(c, rect, rect.height() / 2f, base() / 1080f, (a[0] - b[0]).toFloat(), (a[1] - b[1]).toFloat(),
                rootView.width, rootView.height, false, cAccent, false)
        }

        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(colorFilter: ColorFilter?) {}
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    private fun barBase(): LinearLayout = newRow(barPx()).apply {
        val inset = (base() * KeyboardTheme.PAD_SIDE).toInt()
        background = if (Pal.glass) GlassBar(inset, 0) else InsetDrawable(pillDrawable(), inset, 0, inset, 0)
    }

    private fun settingsOpen() = mode == Mode.SETTINGS || mode == Mode.PAGE

    // شريط التلفاز: الحافظة والترجمة والذكاء الاصطناعي فقط في منتصف الشريط، ومفتاحا اللغة في طرفه
    // (فراغ اليسار = فراغ اليمين + عرض مفتاحي اللغة، فتقع الأدوات الثلاث في المنتصف تمامًا)
    private fun tvToolbar(): LinearLayout {
        val bar = barBase()
        bar.addView(View(this), lp(2.5f))
        bar.addView(Key(kind = kBar, icon = icClip) { go(Mode.CLIP) }, lp(1f))
        bar.addView(if (translating) Key(kind = kBar, icon = icTrActive) { closeTranslate() }
        else Key(kind = kBar, icon = icTrans) { openTranslate() }, lp(1f))
        bar.addView(Key(kind = kBar, icon = icAi, active = aiOn) { if (aiOn) aiClose() else openAi() }, lp(1f))
        bar.addView(View(this), lp(0.5f))
        bar.addView(Key("En", kind = kBar, ts = 0.044f, active = !isAr) { setLang(false) }, lp(1f))
        bar.addView(Key("ع", kind = kBar, ts = 0.054f, active = isAr) { setLang(true) }, lp(1f))
        return bar
    }

    private fun toolbar(): LinearLayout {
        if (isTv) return tvToolbar()
        val bar = barBase()
        bar.addView(Key(kind = kBar, icon = icGear, active = settingsOpen()) { toggleSettings() }, lp(1f))
        var hidden = 0
        fun add(id: String, k: Key) {
            if (id in toolHidden) hidden++ else bar.addView(k, lp(1f))
        }
        add("calc", Key(kind = kBar, icon = icCalc) { go(Mode.CALC) })
        if (!isTv) add("gif", Key(kind = kBar, icon = icGif) { openGif() })
        // إخفاء زر الإيموجي أثناء الكتابة (عند وجود نص قبل المؤشر)
        val hasTyping = currentInputConnection?.getTextBeforeCursor(1, 0)?.isNotEmpty() == true
        if (!hasTyping) add("emoji", Key(kind = kBar, icon = icSmile) { go(if (mode == Mode.EMOJI) Mode.LETTERS else Mode.EMOJI) })
        add("trans", if (translating) Key(kind = kBar, icon = icTrActive) { closeTranslate() }
        else Key(kind = kBar, icon = icTrans) { openTranslate() })
        add("clip", Key(kind = kBar, icon = icClip) { go(Mode.CLIP) })
        if (!isTv) add("ai", Key(kind = kBar, icon = icAi, active = aiOn) { if (aiOn) aiClose() else openAi() })
        bar.addView(View(this), lp((if (isTv) 1f else 0f) + hidden))
        bar.addView(Key("En", kind = kBar, ts = 0.044f, active = !isAr && !settingsOpen()) { setLang(false) }, lp(1f))
        bar.addView(Key("ع", kind = kBar, ts = 0.054f, active = isAr && !settingsOpen()) { setLang(true) }, lp(1f))
        return bar
    }

    private fun miniBar(): LinearLayout {
        val bar = newRow((barPx() * 0.62f).toInt())
        if (!isTv) bar.addView(Key(kind = kBar, icon = icGear, active = settingsOpen()) { toggleSettings() }, lp(1f))
        bar.addView(View(this), lp(if (isTv) 7f else 6f))
        bar.addView(Key("En", kind = kBar, ts = 0.040f, active = !isAr && !settingsOpen()) { setLang(false) }, lp(1f))
        bar.addView(Key("ع", kind = kBar, ts = 0.048f, active = isAr && !settingsOpen()) { setLang(true) }, lp(1f))
        return bar
    }

    private fun selectionBar(): LinearLayout {
        val bar = barBase()
        val items = listOf("لصق" to android.R.id.paste, "نسخ" to android.R.id.copy,
            "قص" to android.R.id.cut, "تحديد الكل" to android.R.id.selectAll)
        bar.addView(View(this), lp(0.2f))
        for ((name, id) in items) {   // ترتيب: لصق، نسخ، قص، تحديد الكل
            bar.addView(Key(name, kind = kPlain, ts = 0.048f, tint = cAccent) {
                contextAction(id)
                if (id == android.R.id.copy) showStatus("تم النسخ ✓")
                refreshTop()
            }, lp(1f))
        }
        bar.addView(View(this), lp(0.2f))
        return bar
    }

    private fun suggestionBar(): LinearLayout {
        val bar = barBase()
        val emo = suggEmoji
        if (emo != null) {
            bar.addView(Key(emo, kind = kPlain, ts = 0.058f) {
                commitRaw(emo)
                addRecentEmoji(emo)
            }, lp(0.9f))
        } else if (isTv) {
            bar.addView(View(this), lp(0.9f))
        } else {
            bar.addView(View(this), lp(0.5f))
        }
        val list = if (isAr) sugg.reversed() else sugg
        val sn = snipHit
        fun addSnip() {
            if (sn == null) return
            bar.addView(View(this).apply { setBackgroundColor(withA(cAccent, 120)) },
                LinearLayout.LayoutParams(dp(1), (barPx() * 0.5f).toInt()).apply { gravity = Gravity.CENTER_VERTICAL })
            val shown = Snips.clip(Snips.expand(sn.second).replace('\n', ' '), 16)
            bar.addView(Key(shown, kind = kPlain, ts = 0.046f, tint = cAccent) { expandSnippet(sn.first, sn.second, true) }, lp(2.3f))
        }
        if (!isAr) addSnip()
        for (w in list) {
            bar.addView(View(this).apply { setBackgroundColor(withA(cAccent, 120)) },
                LinearLayout.LayoutParams(dp(1), (barPx() * 0.5f).toInt()).apply { gravity = Gravity.CENTER_VERTICAL })
            val emo = !isWordText(w)
            bar.addView(Key(w, kind = kPlain, ts = if (emo) 0.056f else 0.050f, tint = cAccent) { applySuggestion(w) },
                lp(if (emo) 0.85f else 1f + min(w.length, 8) * 0.06f))
        }
        if (isAr) addSnip()
        bar.addView(View(this), lp(0.25f))
        return bar
    }

    private fun setLang(ar: Boolean) {
        isAr = ar
        shift = 0
        emoSearch = false
        // لا نحفظ اللغة إن كان الحقل بريدًا أو كلمة مرور (يُفرض فيه الإنجليزي مؤقتًا)
        if (!(smartField && forcesEnglish(currentInputEditorInfo))) {
            val e = prefs.edit()
            e.putBoolean("ar", ar)
            val pkg = currentInputEditorInfo?.packageName ?: ""
            if (appLangOn && pkg.isNotEmpty()) e.putBoolean("lang:" + pkg, ar)
            e.apply()
        }
        go(Mode.LETTERS)
    }

    // البريد وكلمات المرور تُكتب بالإنجليزية غالبًا
    private fun forcesEnglish(info: EditorInfo?): Boolean {
        val t = info?.inputType ?: return false
        if ((t and InputType.TYPE_MASK_CLASS) != InputType.TYPE_CLASS_TEXT) return false
        val v = t and InputType.TYPE_MASK_VARIATION
        return v == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
            v == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS ||
            v == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
            v == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
            v == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
    }

    // يختار لغة الفتح: آخر لغة استعملتها في هذا التطبيق، وإنجليزي للبريد وكلمة المرور
    private fun pickLang(info: EditorInfo?) {
        var ar = prefs.getBoolean("ar", true)
        val pkg = info?.packageName ?: ""
        if (appLangOn && pkg.isNotEmpty() && prefs.contains("lang:" + pkg)) {
            ar = prefs.getBoolean("lang:" + pkg, ar)
        }
        // كشف اللغة تلقائيًا من النص الموجود في الحقل (بلا تحديد لغة معينة)
        try {
            val before = currentInputConnection?.getTextBeforeCursor(40, 0)?.toString() ?: ""
            val ch = before.lastOrNull { it.isLetter() }
            if (ch != null) ar = ch in '\u0600'..'\u06FF' || ch in '\u0750'..'\u077F'
        } catch (e: Throwable) {}
        if (smartField && forcesEnglish(info)) ar = false
        isAr = ar
    }

    // آخر كلمة قبل المؤشر بلا فراغات (للاختصارات النصية، تقبل أرقامًا ورموزًا)
    private fun lastToken(): String {
        val ic = currentInputConnection ?: return ""
        if (!ic.getSelectedText(0).isNullOrEmpty()) return ""
        val before = ic.getTextBeforeCursor(32, 0)?.toString() ?: return ""
        var i = before.length
        while (i > 0 && !before[i - 1].isWhitespace()) i--
        return before.substring(i)
    }

    private fun snippetFor(w: String): String? {
        if (w.isEmpty() || snipMap.isEmpty()) return null
        return snipMap[w] ?: snipMap[w.lowercase()]
    }

    private fun expandSnippet(abbr: String, text: String, addSpace: Boolean) {
        val ic = currentInputConnection ?: return
        val out = Snips.expand(text)
        ic.beginBatchEdit()
        ic.deleteSurroundingText(abbr.length, 0)
        ic.commitText(if (addSpace) out + " " else out, 1)
        ic.endBatchEdit()
        swipeAlts = emptyList()
    }

    private fun toggleSettings() {
        go(if (settingsOpen()) Mode.LETTERS else Mode.SETTINGS)
    }

    private fun openSettings() {
        go(Mode.SETTINGS)
    }

    // ================= لوحة الترجمة =================

    private fun openTranslate() {
        aiClose(false)
        translating = true
        langPick = 0
        trBuf.setLength(0)
        trCur = 0
        trPreview = ""
        trPreviewFor = ""
        mode = Mode.LETTERS
        render()
    }

    private fun openTranslateWith(t: String) {
        aiClose(false)
        translating = true
        langPick = 0
        trBuf.setLength(0)
        trBuf.append(t)
        trCur = trBuf.length
        trPreview = ""
        trPreviewFor = ""
        if (mode == Mode.CALC || mode == Mode.CLIP || mode == Mode.SETTINGS || mode == Mode.PAGE) mode = Mode.LETTERS
        smartLang(t)
        render()
        scheduleTrPreview(200)
    }

    private fun closeTranslate() {
        currentInputConnection?.finishComposingText()
        translating = false
        langPick = 0
        trBuf.setLength(0)
        trCur = 0
        trPreview = ""
        trPreviewFor = ""
        status.removeCallbacks(trRun)
        status.visibility = View.GONE
        render()
    }

    private fun langName(code: String) = langs.firstOrNull { it.first == code }?.second ?: code

    private fun trPanel(): LinearLayout {
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(seeThru(cPanel, 0xE0))
        }
        val row1 = newRow((barPx() * 0.93f).toInt())
        row1.addView(Key(kind = kPlain, icon = icClose) { closeTranslate() }, lp(0.9f))
        row1.addView(View(this), lp(1.6f))
        row1.addView(Key(langName(trTgt), kind = kOutline, ts = 0.040f, active = langPick == 2) {
            langPick = if (langPick == 2) 0 else 2
            render()
        }, lp(2.6f))
        row1.addView(Key(kind = kPlain, icon = icArrowLeft) {
            val t = trSrc
            trSrc = trTgt
            trTgt = t
            trPreviewFor = ""
            render()
            scheduleTrPreview(150)
        }, lp(1.1f))
        row1.addView(Key(langName(trSrc), kind = kOutline, ts = 0.040f, active = langPick == 1) {
            langPick = if (langPick == 1) 0 else 1
            render()
        }, lp(2.6f))
        panel.addView(row1)
        panel.addView(View(this).apply { setBackgroundColor(cDivider) },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1))

        val row2 = newRow((barPx() * 1.2f).toInt())
        // بلا زر «نسخ» ولا سهمي ‹ › (تلفاز وجوال)
        row2.addView(Key(kind = kGray, icon = icCheck) { doTranslate() }, lp(1.6f))
        val tv = TextView(this).apply {
            setTextColor(cText)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, fs(0.046f))
            gravity = Gravity.RIGHT or Gravity.CENTER_VERTICAL
            setPadding(dp(8), 0, dp(10), 0)
            maxLines = 1
            setHorizontallyScrolling(true)
            // اللمس على النص ينقل المؤشر إلى ذلك الموضع لتعديل كلمة في الوسط
            setOnTouchListener { _, e ->
                if (e.actionMasked == MotionEvent.ACTION_DOWN) {
                    trTapX = e.x
                    trTapY = e.y
                }
                false
            }
            // التلفاز: لا لمس على النص (المؤشر يتحرك بالسهمين ‹ ›)، فلا نجعله هدفًا للريموت
            if (!isTv) setOnClickListener { trTap(trTapX, trTapY) }
        }
        val hs = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            isFillViewport = true
        }
        hs.addView(tv, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT))
        row2.addView(hs, lp(9f))
        trView = tv
        trScroll = hs
        trScrollPending = false
        updateTrView()
        panel.addView(row2)
        panel.addView(View(this).apply { setBackgroundColor(cDivider) },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1))
        return panel
    }

    // مؤشر رفيع يُرسم مكان حرف واحد (يتحرك داخل النص عند الضغط عليه أو بالسهمين)
    private inner class CaretSpan(val color: Int, val w: Int) : ReplacementSpan() {
        override fun getSize(paint: Paint, text: CharSequence?, start: Int, end: Int, fm: Paint.FontMetricsInt?): Int = w

        override fun draw(
            canvas: Canvas, text: CharSequence?, start: Int, end: Int,
            x: Float, top: Int, y: Int, bottom: Int, paint: Paint
        ) {
            val old = paint.color
            paint.color = color
            val pad = (bottom - top) * 0.12f
            canvas.drawRect(x, top + pad, x + w, bottom - pad, paint)
            paint.color = old
        }
    }

    private fun updateTrView() {
        val v = trView ?: return
        val sb = SpannableStringBuilder()
        val cw = max(2, dp(2))
        if (trBuf.isEmpty()) {
            sb.append("▏")
            sb.setSpan(CaretSpan(cAccent, cw), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.append("اكتب النص هنا")
            sb.setSpan(ForegroundColorSpan(cHint), 1, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            v.textDirection = View.TEXT_DIRECTION_RTL
        } else {
            trCur = trCur.coerceIn(0, trBuf.length)
            // الأسطر الجديدة تُعرض مسافات (نفس الطول) لأن الخانة سطر واحد
            val all = trBuf.toString().replace('\n', ' ')
            sb.append(all, 0, trCur)
            sb.append("▏")
            sb.setSpan(CaretSpan(cAccent, cw), trCur, trCur + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.append(all, trCur, all.length)
            v.textDirection = if (isArabic(all)) View.TEXT_DIRECTION_RTL else View.TEXT_DIRECTION_LTR
        }
        v.text = sb
        trScrollSoon()
    }

    // بعد إعادة رسم الخانة نمرّر النص ليبقى المؤشر ظاهرًا
    private fun trScrollSoon() {
        val v = trView ?: return
        if (trScrollPending) return
        trScrollPending = true
        v.addOnLayoutChangeListener(object : View.OnLayoutChangeListener {
            override fun onLayoutChange(
                view: View?, l: Int, t: Int, r: Int, b: Int, oL: Int, oT: Int, oR: Int, oB: Int
            ) {
                v.removeOnLayoutChangeListener(this)
                trScrollPending = false
                trScrollNow()
            }
        })
        v.requestLayout()
    }

    private fun trScrollNow() {
        val v = trView ?: return
        val hs = trScroll ?: return
        val txt = v.text ?: return
        if (txt.isEmpty() || hs.width <= 0) return
        val lay = StaticLayout.Builder.obtain(txt, 0, txt.length, v.paint, 100000).setIncludePad(false).build()
        val off = (if (trBuf.isEmpty()) 0 else trCur).coerceIn(0, txt.length)
        val x = lay.getPrimaryHorizontal(off) + v.paddingLeft
        val full = lay.getLineWidth(0) + v.paddingLeft + v.paddingRight
        val vw = hs.width
        if (full <= vw) {
            hs.scrollTo(0, 0)
            return
        }
        hs.scrollTo((x - vw / 2f).toInt().coerceIn(0, (full - vw).toInt()), 0)
    }

    private fun trInsert(s: String) {
        trCur = trCur.coerceIn(0, trBuf.length)
        trBuf.insert(trCur, s)
        trCur += s.length
        updateTrView()
        scheduleTrPreview(450)
    }

    private fun trBackspace() {
        trCur = trCur.coerceIn(0, trBuf.length)
        if (trCur > 0) {
            var n = 1
            if (trCur >= 2 && Character.isLowSurrogate(trBuf[trCur - 1]) && Character.isHighSurrogate(trBuf[trCur - 2])) n = 2
            trBuf.delete(trCur - n, trCur)
            trCur -= n
        }
        updateTrView()
        scheduleTrPreview(450)
    }

    private fun trDeleteWord() {
        trCur = trCur.coerceIn(0, trBuf.length)
        var i = trCur
        while (i > 0 && trBuf[i - 1].isWhitespace()) i--
        while (i > 0 && !trBuf[i - 1].isWhitespace()) i--
        if (i < trCur) {
            trBuf.delete(i, trCur)
            trCur = i
        }
        updateTrView()
        scheduleTrPreview(450)
    }

    // سهم يمين/يسار: الاتجاه بصري، وفي النص العربي يكون «يسار» هو التقدّم في ترتيب الحروف
    private fun trMove(left: Boolean) {
        if (trBuf.isEmpty()) return
        trCur = trCur.coerceIn(0, trBuf.length)
        val rtl = isArabic(trBuf.toString())
        val forward = if (left) rtl else !rtl
        if (forward) {
            if (trCur < trBuf.length) {
                trCur += if (Character.isHighSurrogate(trBuf[trCur]) && trCur + 1 < trBuf.length) 2 else 1
            }
        } else if (trCur > 0) {
            trCur -= if (trCur >= 2 && Character.isLowSurrogate(trBuf[trCur - 1]) && Character.isHighSurrogate(trBuf[trCur - 2])) 2 else 1
        }
        updateTrView()
    }

    private fun trTap(x: Float, y: Float) {
        val v = trView ?: return
        if (trBuf.isEmpty()) return
        val off = v.getOffsetForPosition(x, y)
        if (off < 0) return
        var idx = if (off > trCur) off - 1 else off
        idx = idx.coerceIn(0, trBuf.length)
        if (idx in 1 until trBuf.length && Character.isLowSurrogate(trBuf[idx]) && Character.isHighSurrogate(trBuf[idx - 1])) idx--
        trCur = idx
        updateTrView()
    }

    private fun buildLangGrid() {
        val chosen = if (langPick == 1) trSrc else trTgt
        val h = (rowPx() * 4) / ((langs.size + 2) / 3)
        langs.chunked(3).forEach { chunk ->
            content.addView(langGridRow(chunk, chosen, h))
        }
    }

    private fun langGridRow(
        chunk: List<Pair<String, String>>,
        chosen: String,
        rowHeightPx: Int
    ): LinearLayout = newRow(rowHeightPx).apply {
        for ((code, name) in chunk) {
            addView(Key(name, kind = kPill, ts = 0.038f, active = code == chosen) {
                if (langPick == 1) trSrc = code else trTgt = code
                langPick = 0
                trPreviewFor = ""
                render()
                scheduleTrPreview(150)
            }, lp(1f))
        }
        repeat(3 - chunk.size) { addView(View(this@MyKeyboardService), lp(1f)) }
    }

    private fun translator(src: String, tgt: String): Translator =
        translators.getOrPut("$src>$tgt") {
            Translation.getClient(
                TranslatorOptions.Builder().setSourceLanguage(src).setTargetLanguage(tgt).build()
            )
        }

    // تحويل ذكي للغة: يكتشف لغة النص المكتوب ويقلب اللغتين عند الحاجة
    private fun smartLang(text: String): Boolean {
        if (isTv) {
            val ar = isArabic(text)
            val lat = text.any { it in 'a'..'z' || it in 'A'..'Z' }
            val det = if (ar) "ar" else if (lat && trSrc == "ar") "en" else trSrc
            if (det != trSrc) {
                val old = trSrc
                trSrc = det
                if (trTgt == det) trTgt = old
                return true
            }
            return false
        }
        var arCount = 0
        var latCount = 0
        for (ch in text) {
            when {
                ch in '\u0600'..'\u06FF' -> arCount++
                ch in 'a'..'z' || ch in 'A'..'Z' -> latCount++
            }
        }
        val det = when {
            arCount > 0 && arCount >= latCount -> "ar"
            latCount > 0 && latCount > arCount -> "en"
            else -> trSrc
        }
        if (det != trSrc) {
            val old = trSrc
            trSrc = det
            if (trTgt == det) trTgt = old
            return true
        }
        return false
    }

    private fun scheduleTrPreview(delay: Long) {
        status.removeCallbacks(trRun)
        if (!translating) return
        if (trBuf.isBlank()) {
            trPreview = ""
            trPreviewFor = ""
            status.visibility = View.GONE
            return
        }
        status.postDelayed(trRun, delay)
    }

    // ترجمة فورية أثناء الكتابة: يظهر الناتج مباشرة في صندوق الكتابة (نص مؤقت يتبدّل مع كل تعديل)
    private fun liveTranslate() {
        if (!translating) return
        val text = trBuf.toString()
        if (text.isBlank()) {
            currentInputConnection?.setComposingText("", 1)
            trPreview = ""
            trPreviewFor = ""
            status.removeCallbacks(hideStatus)
            status.visibility = View.GONE
            return
        }
        if (smartLang(text)) render()
        if (trSrc == trTgt) return
        val key = "$trSrc>$trTgt|$text"
        if (key == trPreviewFor) return
        val t = translator(trSrc, trTgt)
        showWorking("جاري الترجمة…")
        t.downloadModelIfNeeded(DownloadConditions.Builder().build())
            .addOnSuccessListener {
                translateLong(t, text, { translating && trBuf.toString() == text },
                    { _, pct -> if (text.length > 300) showWorking("جاري الترجمة… " + Ui.arNum(pct) + "٪") },
                    { result ->
                        trPreview = result
                        trPreviewFor = key
                        status.removeCallbacks(hideStatus)
                        status.visibility = View.GONE
                        currentInputConnection?.setComposingText(result, 1)
                    }, { showStatus("تعذّرت الترجمة") })
            }
            .addOnFailureListener { showStatus("تعذّر تنزيل ملف اللغة، تأكد من اتصال الإنترنت") }
    }

    // نسخ الترجمة إلى الحافظة بدل كتابتها
    private fun copyTranslation(result: String) {
        ownClip = SystemClock.uptimeMillis()
        cm.setPrimaryClip(ClipData.newPlainText("text", result))
        addClip(result)
        showStatus("نسخت الترجمة ✓")
    }

    // «✓»: تثبيت الترجمة في الحقل (تستبدل النص المؤقت) ثم تفريغ خانة الكتابة لجملة جديدة
    private fun applyTranslation(result: String) {
        val ic = currentInputConnection
        if (ic != null) {
            ic.beginBatchEdit()
            ic.commitText(result, 1)
            if (result.isNotEmpty() && !result.last().isWhitespace()) ic.commitText(" ", 1)
            ic.endBatchEdit()
        }
        trBuf.setLength(0)
        trCur = 0
        trPreview = ""
        trPreviewFor = ""
        updateTrView()
    }

    private fun doTranslate(copyOnly: Boolean = false) {
        val text = trBuf.toString()
        if (text.isBlank()) { showStatus("اكتب النص أولاً"); return }
        if (smartLang(text)) render()
        if (trSrc == trTgt) { showStatus("اختر لغتين مختلفتين"); return }
        val key = "$trSrc>$trTgt|$text"
        if (key == trPreviewFor && trPreview.isNotEmpty()) {
            if (copyOnly) copyTranslation(trPreview) else applyTranslation(trPreview)
            return
        }
        val t = translator(trSrc, trTgt)
        showWorking("جاري الترجمة… (أول مرة قد تتأخر لتنزيل ملف اللغة)")
        t.downloadModelIfNeeded(DownloadConditions.Builder().build())
            .addOnSuccessListener {
                translateLong(t, text, { translating && trBuf.toString() == text },
                    { _, pct -> showWorking("جاري الترجمة… " + Ui.arNum(pct) + "٪") },
                    { result -> if (copyOnly) copyTranslation(result) else applyTranslation(result) },
                    { showStatus("تعذّرت الترجمة") })
            }
            .addOnFailureListener { showStatus("تعذّر تنزيل ملف اللغة، تأكد من اتصال الإنترنت") }
    }

    // ================= الذكاء الاصطناعي (محادثة أصلية داخل الكيبورد) =================
    // لوحة صغيرة فوق الأزرار عند الضغط على ✦: فقاعات للرسائل وأسفلها خانة كتابة تُكتب بأزرار الكيبورد نفسها.
    // لا متصفح ولا صفحة ويب ولا مفتاح: السؤال يذهب إلى خدمات مجانية عبر AiChat ويصل الرد تدريجيًا.
    // عند الإغلاق لا يتغيّر شيء في الكيبورد، وتبقى المحادثة في الذاكرة حتى الضغط على «جديدة».

    private fun aiActive(): Boolean = aiOn && !translating && !gifSearch && !emoSearch &&
        (mode == Mode.LETTERS || mode == Mode.NUMPAD || mode == Mode.SYM1 || mode == Mode.SYM2 || mode == Mode.EMOJI)

    private fun openAi() {
        // لا تتداخل مع بقية أوضاع الكتابة
        if (translating) {
            currentInputConnection?.finishComposingText()
            translating = false
            langPick = 0
            trBuf.setLength(0)
            trCur = 0
            trPreview = ""
            trPreviewFor = ""
            status.removeCallbacks(trRun)
            status.visibility = View.GONE
        }
        gifSearch = false
        emoSearch = false
        emoBuf.setLength(0)
        if (mode == Mode.CALC || mode == Mode.CLIP || mode == Mode.SETTINGS || mode == Mode.PAGE || mode == Mode.GIF) {
            mode = Mode.LETTERS
        }
        aiOn = true
        render()
    }

    private fun aiClose(redraw: Boolean = true) {
        if (!aiOn) return
        aiOn = false
        aiStop()
        if (redraw && ::content.isInitialized) render()
    }

    // ارتفاع منطقة الرسائل فقط (الشريط العلوي وخانة الكتابة يُضافان إليها)
    private fun aiHeight(): Int {
        val h = resources.displayMetrics.heightPixels
        val small = max((rowPx() * 2.1f).toInt(), (h * 0.15f).toInt())
        val big = max(small + rowPx(), (h * 0.27f).toInt())
        // نُبقي ربع الشاشة على الأقل للتطبيق الظاهر خلف الكيبورد
        val used = lettersTotal() + (barPx() * 2.15f).toInt()
        val room = h - used - (h * 0.25f).toInt()
        val cap = max((rowPx() * 1.4f).toInt(), room)
        // التلفاز: لوحة الرسائل كبيرة دائمًا (لا لمس لتكبيرها)
        return min(if (isTv || prefs.getBoolean("aiBig", false)) big else small, cap)
    }

    // يضبط اللوحة عند كل رسم: إخفاؤها (بلا أي أثر) أو إظهارها بالحجم المختار
    private fun aiApply() {
        val box = aiBox ?: return
        val top = aiTop ?: return
        val sc = aiScroll ?: return
        if (!aiActive()) {
            box.visibility = View.GONE
            return
        }
        try {
            val sd = rootView.paddingLeft
            val blp = box.layoutParams as LinearLayout.LayoutParams
            if (blp.leftMargin != -sd || blp.rightMargin != -sd) {
                blp.setMargins(-sd, 0, -sd, 0)
                box.layoutParams = blp
            }
            box.setBackgroundColor(seeThru(cPanel, 0xE0))
            top.removeAllViews()
            top.addView(aiTopRow())
            top.addView(aiDivider(), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1))
            aiFillInput()
            sc.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, aiHeight())
            // ألوان الفقاعات تُثبَّت عند بنائها، فنعيد بناءها فقط إن تغيّرت السمة أو المقاس
            val sig = cText * 31 + cAccentBg * 17 + cGrayBtn * 7 + base().toInt()
            if (sig != aiSig) {
                aiSig = sig
                aiRebuild()
            }
            box.visibility = View.VISIBLE
            aiUpdateInput()
        } catch (t: Throwable) {
            aiOn = false
            box.visibility = View.GONE
            showStatus("تعذّر عرض الذكاء الاصطناعي")
        }
    }

    private fun aiDivider() = View(this).apply { setBackgroundColor(cDivider) }

    private fun aiTopRow(): LinearLayout {
        val row = newRow((barPx() * 0.93f).toInt())
        row.addView(Key(kind = kPlain, icon = icClose) { aiClose() }, lp(0.9f))
        row.addView(TextView(this).apply {
            text = "ذكاء اصطناعي"
            setTextColor(cHint)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, fs(0.036f))
            gravity = Gravity.CENTER
            maxLines = 1
        }, lp(2.6f))
        row.addView(Key("جديدة", kind = kOutline, ts = 0.036f) { aiNew() }, lp(1.7f))
        row.addView(Key("إدراج", kind = kOutline, ts = 0.036f) { aiInsert(aiLastReply()) }, lp(1.7f))
        if (isTv) {
            // التلفاز: سهمان لتمرير الرسائل بالريموت بدل زر تغيير الحجم
            row.addView(Key(kind = kPlain, icon = icGrowUp) { aiScrollBy(-1) }, lp(0.9f))
            row.addView(Key(kind = kPlain, icon = icGrowDown) { aiScrollBy(1) }, lp(0.9f))
        } else {
            row.addView(Key(kind = kPlain, icon = if (prefs.getBoolean("aiBig", false)) icGrowDown else icGrowUp) {
                aiToggleSize()
            }, lp(0.9f))
        }
        return row
    }

    // تمرير قائمة الرسائل بمقدار ثلاثة أرباع ارتفاعها (للتلفاز)
    private fun aiScrollBy(dir: Int) {
        val sc = aiScroll ?: return
        sc.smoothScrollBy(0, dir * max(dp(40), sc.height * 3 / 4))
    }

    private fun aiInputRow(): LinearLayout {
        val row = newRow((barPx() * 1.2f).toInt())
        row.addView(Key(kind = kGray, icon = if (aiBusy) icStop else icCheck) {
            if (aiBusy) aiStop() else aiSend()
        }, lp(1.5f))
        val tv = TextView(this).apply {
            setTextColor(cText)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, fs(0.046f))
            gravity = Gravity.RIGHT or Gravity.CENTER_VERTICAL
            setPadding(dp(8), 0, dp(10), 0)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.START
        }
        row.addView(tv, lp(9.5f))
        aiInput = tv
        return row
    }

    // صف الكتابة (يُعاد بناؤه عند تغيّر حالة الانشغال ليتبدّل زر الإرسال/الإيقاف)
    private fun aiFillInput() {
        val box = aiIn ?: return
        box.removeAllViews()
        box.addView(aiDivider(), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1))
        box.addView(aiInputRow())
        box.addView(aiDivider(), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1))
        aiUpdateInput()
    }

    private fun aiUpdateInput() {
        val v = aiInput ?: return
        val sb = SpannableStringBuilder()
        if (aiBuf.isEmpty()) {
            sb.append("▏")
            sb.setSpan(ForegroundColorSpan(cAccent), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.append("اكتب سؤالك هنا")
            v.textDirection = View.TEXT_DIRECTION_RTL
            sb.setSpan(ForegroundColorSpan(cHint), 1, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        } else {
            val s = aiBuf.toString()
            val ar = isArabic(s)
            sb.append(s)
            sb.append(if (ar) "‏" else "‎")
            val st = sb.length
            sb.append(if (ar) "▕" else "▏")
            sb.setSpan(ForegroundColorSpan(cAccent), st, st + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            v.textDirection = if (ar) View.TEXT_DIRECTION_RTL else View.TEXT_DIRECTION_LTR
        }
        v.text = sb
    }

    private fun aiMaxW(): Int = (resources.displayMetrics.widthPixels * kbW() * 0.8f).toInt()

    private fun aiBubble(m: AiChat.Msg): TextView {
        val user = m.role == "user"
        return TextView(this).apply {
            text = if (m.text.isEmpty()) "…" else m.text
            setTextColor(cText)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, fs(0.040f))
            setLineSpacing(0f, 1.1f)
            setPadding(dp(14), dp(9), dp(14), dp(10))
            maxWidth = aiMaxW()
            background = GradientDrawable().apply {
                cornerRadii = if (user) floatArrayOf(dpf(20f), dpf(20f), dpf(20f), dpf(20f), dpf(5f), dpf(5f), dpf(20f), dpf(20f))
                else floatArrayOf(dpf(20f), dpf(20f), dpf(20f), dpf(20f), dpf(20f), dpf(20f), dpf(5f), dpf(5f))
                if (user) {
                    orientation = GradientDrawable.Orientation.TL_BR
                    colors = intArrayOf(cAccentBg, withA(cAccent, 110))
                } else {
                    setColor(cGrayBtn)
                    setStroke(dp(1), withA(cAccent, 70))
                }
            }
            if (!user) {
                // ضغطة مطوّلة على رد = إدراجه في حقل التطبيق
                setOnLongClickListener {
                    aiInsert(m.text)
                    true
                }
            }
        }
    }

    private fun aiNote(msg: String): TextView {
        val full = "⚠ " + msg
        val sb = SpannableStringBuilder(full)
        val i = full.indexOf("\n(")
        if (i > 0) sb.setSpan(RelativeSizeSpan(0.8f), i, full.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        return TextView(this).apply {
            text = sb
            setTextColor(cHint)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, fs(0.034f))
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
    }

    // يبني قائمة الرسائل من الحالة (عند فتح اللوحة، وبعد كل إرسال أو فشل، وعند تغيّر السمة)
    private fun aiRebuild() {
        val list = aiList ?: return
        list.removeAllViews()
        aiCur = null
        val wrap = ViewGroup.LayoutParams.WRAP_CONTENT
        val fill = ViewGroup.LayoutParams.MATCH_PARENT
        if (aiMsgs.isEmpty() && aiErr == null) {
            list.gravity = Gravity.CENTER_VERTICAL
            list.addView(TextView(this).apply {
                text = "✦  مساعد M92  ✦\nاسألني أي شيء — ترجمة، صياغة، شرح، أفكار\nاكتب سؤالك بالأسفل ثم اضغط ✓"
                setTextColor(cHint)
                setTextSize(TypedValue.COMPLEX_UNIT_PX, fs(0.036f))
                gravity = Gravity.CENTER
                setLineSpacing(0f, 1.15f)
            }, LinearLayout.LayoutParams(fill, wrap))
        } else {
            list.gravity = Gravity.BOTTOM
            for (i in aiMsgs.indices) {
                val m = aiMsgs[i]
                val v = aiBubble(m)
                val p = LinearLayout.LayoutParams(wrap, wrap)
                p.gravity = if (m.role == "user") Gravity.RIGHT else Gravity.LEFT
                p.setMargins(0, dp(3), 0, dp(3))
                list.addView(v, p)
                if (aiBusy && i == aiMsgs.size - 1 && m.role == "assistant") aiCur = v
            }
            val e = aiErr
            if (e != null) list.addView(aiNote(e), LinearLayout.LayoutParams(fill, wrap))
        }
        aiStick = true
    }

    // ---------- الكتابة في خانة السؤال (تصلها حروف الكيبورد بدل حقل التطبيق) ----------

    private fun aiType(t: String) {
        if (aiBuf.length + t.length > 2000) return
        aiBuf.append(t)
        aiUpdateInput()
    }

    private fun aiDelete() {
        val n = aiBuf.length
        if (n == 0) return
        var k = 1
        if (n >= 2 && Character.isLowSurrogate(aiBuf[n - 1]) && Character.isHighSurrogate(aiBuf[n - 2])) k = 2
        aiBuf.setLength(n - k)
        aiUpdateInput()
    }

    private fun aiDeleteWord() {
        var n = aiBuf.length
        while (n > 0 && aiBuf[n - 1].isWhitespace()) n--
        while (n > 0 && !aiBuf[n - 1].isWhitespace()) n--
        aiBuf.setLength(n)
        aiUpdateInput()
    }

    private fun aiEnter() {
        if (aiBusy) showStatus("انتظر انتهاء الرد أو اضغط إيقاف") else aiSend()
    }

    // ---------- الإرسال والاستقبال ----------

    private fun aiSend() {
        if (aiBusy) return
        val q = aiBuf.toString().trim()
        if (q.isEmpty()) {
            showStatus("اكتب سؤالك أولاً")
            return
        }
        aiBuf.setLength(0)
        aiErr = null
        aiMsgs.add(AiChat.Msg("user", q))
        aiMsgs.add(AiChat.Msg("assistant", ""))
        val hist = ArrayList<AiChat.Msg>(aiMsgs.subList(0, aiMsgs.size - 1))
        aiBusy = true
        aiLive = ""
        val id = ++aiReq
        aiRebuild()
        aiFillInput()
        aiCall = AiChat.ask(hist, object : AiChat.Listener {
            override fun onText(raw: String) {
                if (id != aiReq) return
                aiLive = raw
                if (!aiFlushing) {
                    aiFlushing = true
                    mainH.postDelayed(aiFlush, 70L)
                }
            }

            override fun onDone(raw: String) {
                mainH.post { if (id == aiReq) aiFinish(raw) }
            }

            override fun onError(msg: String) {
                mainH.post { if (id == aiReq) aiFail(msg) }
            }
        })
    }

    // يعرض ما وصل من الرد حتى الآن (يُستدعى بحدّ أقصى مرة كل 70 ملّي ثانية)
    private fun aiShow(raw: String) {
        val m = aiMsgs.lastOrNull() ?: return
        if (!aiBusy || m.role != "assistant") return
        val t = AiChat.plain(raw)
        if (t.isEmpty()) return
        m.text = t
        aiCur?.text = t
    }

    private fun aiFinish(raw: String) {
        mainH.removeCallbacks(aiFlush)
        aiFlushing = false
        aiCall = null
        val m = aiMsgs.lastOrNull()
        if (m != null && m.role == "assistant") {
            val t = AiChat.plain(raw)
            if (t.isNotEmpty()) m.text = t
            aiCur?.text = m.text
        }
        aiBusy = false
        aiCur = null
        aiFillInput()
    }

    private fun aiFail(msg: String) {
        mainH.removeCallbacks(aiFlush)
        aiFlushing = false
        aiCall = null
        aiBusy = false
        aiRestoreQuestion()
        aiErr = msg
        aiRebuild()
        aiFillInput()
    }

    // إيقاف الطلب الجاري (زر ■ أو إغلاق اللوحة): نُبقي ما وصل من الرد، وإن لم يصل شيء يعود السؤال إلى الخانة
    private fun aiStop() {
        aiCall?.cancel()
        aiCall = null
        mainH.removeCallbacks(aiFlush)
        aiFlushing = false
        if (!aiBusy) return
        aiBusy = false
        aiReq++
        val m = aiMsgs.lastOrNull()
        if (m != null && m.role == "assistant") {
            val t = AiChat.plain(aiLive)
            if (t.isNotEmpty()) m.text = t
        }
        aiRestoreQuestion()
        aiRebuild()
        aiFillInput()
    }

    // ينزع الرد الفارغ ويُرجع السؤال إلى خانة الكتابة ليكفي ضغط ✓ لإعادة المحاولة
    private fun aiRestoreQuestion() {
        val a = aiMsgs.lastOrNull()
        if (a != null && a.role == "assistant" && a.text.isEmpty()) {
            aiMsgs.removeAt(aiMsgs.size - 1)
            val q = aiMsgs.lastOrNull()
            if (q != null && q.role == "user") {
                aiMsgs.removeAt(aiMsgs.size - 1)
                if (aiBuf.isEmpty()) aiBuf.append(q.text)
            }
        }
    }

    private fun aiNew() {
        aiStop()
        aiMsgs.clear()
        aiErr = null
        aiBuf.setLength(0)
        aiRebuild()
        aiFillInput()
    }

    private fun aiLastReply(): String {
        for (i in aiMsgs.indices.reversed()) {
            val m = aiMsgs[i]
            if (m.role == "assistant" && m.text.isNotEmpty()) return m.text
        }
        return ""
    }

    // يكتب الرد في حقل التطبيق الظاهر خلف الكيبورد
    private fun aiInsert(t: String) {
        val s = t.trim()
        if (s.isEmpty()) {
            showStatus("لا يوجد رد لإدراجه")
            return
        }
        val ic = currentInputConnection
        if (ic == null) {
            showStatus("لا يوجد حقل لإدراج النص")
            return
        }
        ic.commitText(s, 1)
        showStatus("أُدرج الرد ✓")
    }

    private fun aiToggleSize() {
        prefs.edit().putBoolean("aiBig", !prefs.getBoolean("aiBig", false)).apply()
        render()
    }

    private fun onClipChanged() {
        val t = clipText()
        if (t.startsWith("content://")) return
        lastClipSeen = t
        // رمز تحقق منسوخ (من AxonCall أو من أي تطبيق رسائل): يظهر فوق اللوحة بضغطة واحدة
        otpFrom(t)?.let { noteCode(it, "") }
        addClip(t)
        if (!autoTr || t.isBlank()) return
        if (SystemClock.uptimeMillis() - ownClip < 1200L) return
        clipChip = t
        clipChipAt = SystemClock.uptimeMillis()
        mainH.removeCallbacks(chipExpire)
        mainH.postDelayed(chipExpire, 15100)
        if (isInputViewShown && ::toolbarBox.isInitialized) refreshTop()
        else if (canOverlay()) showPill(t)
    }

    // ================= نافذة الترجمة العائمة عند النسخ =================

    private var bubble: View? = null

    private fun canOverlay(): Boolean = Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(this)

    private fun openOverlaySettings() {
        try {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Throwable) {
            showStatus("افتح إعدادات الجوال ثم التطبيقات ثم M92 ثم الظهور فوق التطبيقات")
        }
    }

    private fun hideTrBubble() {
        val v = bubble ?: return
        bubble = null
        bubbleGen++
        bubbleRun?.let { mainH.removeCallbacks(it) }
        bubbleRun = null
        if (bubbleEditing) {
            bubbleEditing = false
            try {
                (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                    .hideSoftInputFromWindow(v.windowToken, 0)
            } catch (e: Throwable) { }
        }
        try { (getSystemService(Context.WINDOW_SERVICE) as WindowManager).removeView(v) } catch (e: Throwable) { }
    }

    private var bubbleSrc = "auto"
    private var suggEmoji: String? = null
    private var pendingKey: Key? = null
    private var bubbleTgt = "ar"
    private var bubbleGen = 0
    private var bubbleEditing = false
    private var bubbleRun: Runnable? = null

    // أقصى طول يُترجم في النافذة (الأطول يُقصّ مع تنبيه)
    private val trMax = 20000

    // ترجمة نص طويل قطعة بعد قطعة (الترجمة على الجهاز تقصّ الطلب الطويل الواحد): تقدّم ونتيجة جزئية ثم الكاملة
    private fun translateLong(
        tr: Translator, text: String, alive: () -> Boolean,
        onPart: (String, Int) -> Unit, onDone: (String) -> Unit, onFail: () -> Unit
    ) {
        val pieces = TrChunks.split(text)
        val res = arrayOfNulls<String>(pieces.size)
        var total = 0
        for (p in pieces) if (p.translate) total++
        if (total == 0) {
            onDone(text)
            return
        }
        var finished = 0
        fun join(upto: Int): String {
            val sb = StringBuilder()
            for (i in 0..upto) sb.append(if (pieces[i].translate) (res[i] ?: "") else pieces[i].text)
            return sb.toString()
        }
        fun step(from: Int) {
            if (!alive()) return
            var j = from
            while (j < pieces.size && !pieces[j].translate) j++
            if (j >= pieces.size) {
                onDone(join(pieces.size - 1))
                return
            }
            val at = j
            tr.translate(pieces[at].text)
                .addOnSuccessListener { r ->
                    if (alive()) {
                        res[at] = r
                        finished++
                        if (finished < total) onPart(join(at), finished * 100 / total)
                        step(at + 1)
                    }
                }
                .addOnFailureListener { if (alive()) onFail() }
        }
        step(0)
    }

    // نافذة «انسخ للترجمة» العائمة (تُفتح من زر «ترجمة» في شريط الحافظة).
    // النص الأصلي والترجمة قابلان للتعديل (تظهر لوحتنا عند لمس النص)، والنص الطويل يُترجم قطعة بعد قطعة
    // ويظهر كاملًا مع تمرير داخلي بدل القصّ.
    private fun showTrBubble(text0: String) {
        hideTrBubble()
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        val d = resources.displayMetrics.density
        val sh = resources.displayMetrics.heightPixels
        fun px(v: Float) = (v * d).toInt()
        val bgC = Color.rgb(66, 66, 66)
        val fg = Color.WHITE
        val sub = Color.rgb(205, 205, 205)
        val blue = Color.rgb(138, 180, 248)
        val cutOff = text0.length > trMax
        val shown = if (cutOff) text0.substring(0, trMax) else text0

        val card = BubbleCard(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(px(20f), px(14f), px(20f), px(14f))
            background = GradientDrawable().apply {
                cornerRadius = px(16f).toFloat()
                setColor(bgC)
            }
            elevation = px(12f).toFloat()
        }
        // الرأس: الإغلاق | العنوان | الترس
        val head = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        head.addView(TextView(this).apply {
            this.text = "✕"
            textSize = 15f
            setTextColor(bgC)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.rgb(230, 230, 230))
            }
            setOnClickListener { hideTrBubble() }
        }, LinearLayout.LayoutParams(px(30f), px(30f)))
        head.addView(TextView(this).apply {
            this.text = "انسخ للترجمة"
            textSize = 19f
            setTextColor(fg)
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        head.addView(TextView(this).apply {
            this.text = "⚙"
            textSize = 22f
            setTextColor(sub)
            setPadding(px(2f), 0, px(10f), 0)
            setOnClickListener {
                hideTrBubble()
                try {
                    startActivity(Intent(this@MyKeyboardService, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } catch (e: Throwable) { }
            }
        })
        card.addView(head)
        val hintTv = TextView(this).apply {
            this.text = "إذا كانت الترجمة غير دقيقة، فالرجاء اختيار اللغة يدويًا"
            textSize = 13f
            setTextColor(fg)
            gravity = Gravity.CENTER
            setPadding(0, px(8f), 0, px(8f))
        }
        card.addView(hintTv)

        fun selector() = TextView(this).apply {
            textSize = 16f
            setTextColor(sub)
            setPadding(0, px(6f), 0, px(6f))
        }
        fun action(label: String) = TextView(this).apply {
            this.text = label
            textSize = 14f
            setTextColor(blue)
            setPadding(px(10f), px(6f), px(10f), px(6f))
        }
        fun listBox(): Pair<ScrollView, LinearLayout> {
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            val sv = ScrollView(this).apply {
                visibility = View.GONE
                setBackgroundColor(Color.rgb(85, 85, 85))
                addView(col)
            }
            return sv to col
        }
        fun cursor(c: Int): GradientDrawable = GradientDrawable().apply {
            setColor(c)
            setSize(max(2, px(2f)), px(22f))
        }

        val srcSel = selector()
        val pasteTv = action("لصق")
        val wipeTv = action("مسح")
        val doneTv = action("تم").apply { visibility = View.GONE }
        val srcRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        srcRow.addView(doneTv)
        srcRow.addView(wipeTv)
        srcRow.addView(pasteTv)
        srcRow.addView(srcSel, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val (srcBox, srcList) = listBox()
        val srcEt = BubbleEdit(this).apply {
            setText(shown)
            textSize = 17f
            setTextColor(fg)
            setHintTextColor(Color.rgb(165, 165, 165))
            hint = "اكتب أو الصق النص هنا"
            background = null
            setPadding(0, px(8f), 0, px(10f))
            minHeight = px(64f)
            gravity = Gravity.TOP or Gravity.START
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            imeOptions = EditorInfo.IME_FLAG_NO_EXTRACT_UI or EditorInfo.IME_FLAG_NO_FULLSCREEN
            highlightColor = Color.argb(110, 138, 180, 248)
            if (Build.VERSION.SDK_INT >= 29) textCursorDrawable = cursor(blue)
        }
        val tgtSel = selector()
        val (tgtBox, tgtList) = listBox()
        val outEt = BubbleEdit(this).apply {
            textSize = 17f
            setTextColor(blue)
            setHintTextColor(Color.rgb(120, 140, 175))
            hint = "الترجمة تظهر هنا"
            background = null
            setPadding(0, px(8f), 0, px(8f))
            minHeight = px(64f)
            gravity = Gravity.TOP or Gravity.START
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            imeOptions = EditorInfo.IME_FLAG_NO_EXTRACT_UI or EditorInfo.IME_FLAG_NO_FULLSCREEN
            highlightColor = Color.argb(110, 138, 180, 248)
            if (Build.VERSION.SDK_INT >= 29) textCursorDrawable = cursor(blue)
        }
        val noteTv = TextView(this).apply {
            textSize = 13f
            setTextColor(sub)
        }
        val copyTv = TextView(this).apply {
            this.text = "⊞ نسخ"
            textSize = 16f
            setTextColor(blue)
            setPadding(px(10f), px(8f), 0, px(2f))
            visibility = View.GONE
            setOnClickListener {
                val t = outEt.text.toString()
                if (t.isNotBlank()) {
                    ownClip = SystemClock.uptimeMillis()
                    cm.setPrimaryClip(ClipData.newPlainText("text", t))
                    this.text = "تم النسخ ✓"
                    mainH.postDelayed({ this.text = "⊞ نسخ" }, 1600L)
                }
            }
        }
        val insTv = TextView(this).apply {
            this.text = "⤓ إدراج"
            textSize = 16f
            setTextColor(blue)
            setPadding(px(10f), px(8f), 0, px(2f))
            visibility = View.GONE
        }
        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        bottom.addView(noteTv, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        bottom.addView(insTv)
        bottom.addView(copyTv)

        card.addView(srcRow)
        card.addView(srcBox, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, px(170f)))
        card.addView(srcEt)
        card.addView(View(this).apply { setBackgroundColor(Color.rgb(150, 150, 150)) },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, max(1, px(1f))))
        card.addView(View(this), LinearLayout.LayoutParams(1, px(8f)))
        card.addView(tgtSel)
        card.addView(tgtBox, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, px(170f)))
        card.addView(outEt)
        card.addView(bottom)

        val flagsIdle = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
        val flagsEdit = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
        @Suppress("DEPRECATION")
        val type = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                   else WindowManager.LayoutParams.TYPE_PHONE
        val lp = WindowManager.LayoutParams(
            (resources.displayMetrics.widthPixels * 0.92f).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT, type, flagsIdle, PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = px(40f)
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
        }

        fun alive(g: Int) = bubble === card && bubbleGen == g
        fun srcCode(s: String) = if (bubbleSrc == "auto") TrChunks.guess(s) else bubbleSrc
        fun dirOf(code: String) = if (code == "ar" || code == "fa" || code == "ur") View.TEXT_DIRECTION_RTL else View.TEXT_DIRECTION_LTR
        bubbleSrc = "auto"

        // أقصى ارتفاع لحقلي النص: يُحسب من المساحة الباقية فوق لوحة المفاتيح، وما زاد على ذلك يُمرَّر داخل الحقل
        fun caps() {
            val ime = if (isInputViewShown && ::frame.isInitialized && frame.height > 0) frame.height
                      else if (bubbleEditing) (sh * 0.4f).toInt() else 0
            val open = if (srcBox.visibility == View.VISIBLE || tgtBox.visibility == View.VISIBLE) px(170f) else 0
            val chrome = px(if (bubbleEditing) 190f else 250f) + open
            val avail = max(px(140f), sh - ime - px(40f) - chrome - px(16f))
            srcEt.maxHeight = max(px(70f), (avail * (if (bubbleEditing) 0.5f else 0.38f)).toInt())
            outEt.maxHeight = max(px(70f), (avail * (if (bubbleEditing) 0.5f else 0.62f)).toInt())
        }

        fun showIme(target: View) {
            if (bubble === card && bubbleEditing) {
                try { imm.showSoftInput(target, 0) } catch (e: Throwable) { }
            }
        }

        // وضع التعديل: تصير النافذة قابلة للتركيز كي تظهر لوحة المفاتيح، وتبقى اللمسات خارجها تصل للتطبيق
        fun enterEdit(target: View) {
            if (bubble !== card) return
            if (!bubbleEditing) {
                bubbleEditing = true
                lp.flags = flagsEdit
                try {
                    wm.updateViewLayout(card, lp)
                } catch (e: Throwable) {
                    bubbleEditing = false
                    return
                }
                hintTv.visibility = View.GONE
                doneTv.visibility = View.VISIBLE
                srcBox.visibility = View.GONE
                tgtBox.visibility = View.GONE
                caps()
            }
            target.requestFocus()
            mainH.postDelayed({ showIme(target) }, 160L)
            mainH.postDelayed({ showIme(target) }, 520L)
            mainH.postDelayed({ if (bubble === card && bubbleEditing) caps() }, 800L)
        }

        fun leaveEdit() {
            if (bubble !== card || !bubbleEditing) return
            bubbleEditing = false
            srcEt.clearFocus()
            outEt.clearFocus()
            try { imm.hideSoftInputFromWindow(card.windowToken, 0) } catch (e: Throwable) { }
            lp.flags = flagsIdle
            try { wm.updateViewLayout(card, lp) } catch (e: Throwable) { }
            hintTv.visibility = View.VISIBLE
            doneTv.visibility = View.GONE
            caps()
        }

        fun setOut(t: String) {
            outEt.setText(t)
        }

        var redo: () -> Unit = {}
        var manualTgt = false
        fun fill(list: LinearLayout, box: ScrollView, withAuto: Boolean, pick: (String) -> Unit) {
            list.removeAllViews()
            val items: List<Pair<String, String>> = if (withAuto) listOf("auto" to "الكشف عن اللغة") + langs else langs
            for ((c, n) in items) {
                list.addView(TextView(this).apply {
                    this.text = n
                    textSize = 16f
                    setTextColor(fg)
                    setPadding(px(14f), px(10f), px(14f), px(10f))
                    setOnClickListener {
                        box.visibility = View.GONE
                        pick(c)
                        redo()
                    }
                })
            }
        }
        fill(srcList, srcBox, true) { bubbleSrc = it }
        fill(tgtList, tgtBox, false) {
            bubbleTgt = it
            manualTgt = true
        }
        srcSel.setOnClickListener {
            leaveEdit()
            tgtBox.visibility = View.GONE
            srcBox.visibility = if (srcBox.visibility == View.VISIBLE) View.GONE else View.VISIBLE
            caps()
        }
        tgtSel.setOnClickListener {
            leaveEdit()
            srcBox.visibility = View.GONE
            tgtBox.visibility = if (tgtBox.visibility == View.VISIBLE) View.GONE else View.VISIBLE
            caps()
        }

        redo = {
            caps()
            val s0 = srcEt.text.toString()
            val s = srcCode(s0)
            if (bubbleSrc == "auto" && !manualTgt && s0.isNotBlank()) {
                bubbleTgt = if (isArabic(s0)) "en" else "ar"
            }
            if (bubbleTgt == s) bubbleTgt = if (s == "ar") "en" else "ar"
            val tg = bubbleTgt
            srcSel.text = (if (bubbleSrc == "auto") "الكشف عن اللغة: " + langName(s) else langName(bubbleSrc)) + "  ▾"
            tgtSel.text = langName(tg) + "  ▾"
            outEt.textDirection = dirOf(tg)
            val g = ++bubbleGen
            copyTv.visibility = View.GONE
            insTv.visibility = View.GONE
            if (s0.isBlank()) {
                setOut("")
                noteTv.text = ""
            } else {
                noteTv.text = "جاري الترجمة…"
                val tr = translator(s, tg)
                tr.downloadModelIfNeeded(DownloadConditions.Builder().build())
                    .addOnSuccessListener {
                        if (alive(g)) {
                            translateLong(tr, s0, { alive(g) },
                                { part, pct ->
                                    setOut(part)
                                    noteTv.text = "جاري الترجمة… " + Ui.arNum(pct) + "٪"
                                },
                                { full ->
                                    setOut(full)
                                    noteTv.text = if (cutOff) "تُرجم أول " + Ui.arNum(trMax) + " حرف فقط" else ""
                                    copyTv.text = "⊞ نسخ"
                                    copyTv.visibility = View.VISIBLE
                                    insTv.visibility = View.VISIBLE
                                },
                                { noteTv.text = "تعذّرت الترجمة" })
                        }
                    }
                    .addOnFailureListener {
                        if (alive(g)) noteTv.text = "تعذّر تنزيل ملف اللغة، تأكد من الاتصال بالإنترنت"
                    }
            }
        }
        val runner = Runnable { redo() }
        bubbleRun = runner

        srcEt.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                mainH.removeCallbacks(runner)
                mainH.postDelayed(runner, 450L)
            }
        })
        srcEt.setOnTouchListener { _, e ->
            if (e.actionMasked == MotionEvent.ACTION_DOWN) enterEdit(srcEt)
            false
        }
        outEt.setOnTouchListener { _, e ->
            if (e.actionMasked == MotionEvent.ACTION_DOWN) enterEdit(outEt)
            false
        }
        srcEt.onBack = { leaveEdit() }
        outEt.onBack = { leaveEdit() }
        card.onBack = {
            if (bubbleEditing) {
                leaveEdit()
                true
            } else false
        }
        pasteTv.setOnClickListener {
            val t = try { clipText() } catch (e: Throwable) { "" }
            if (t.isNotBlank() && !t.startsWith("content://")) {
                srcEt.setText(if (t.length > trMax) t.substring(0, trMax) else t)
                srcEt.setSelection(srcEt.text.length)
            }
        }
        wipeTv.setOnClickListener { srcEt.setText("") }
        // «إدراج»: يضع الترجمة (بعد تعديلك لها) في صندوق الكتابة الذي كنت فيه ثم يغلق النافذة
        insTv.setOnClickListener {
            val t = outEt.text.toString()
            if (t.isNotBlank()) {
                leaveEdit()
                mainH.postDelayed({
                    if (bubble === card) {
                        val ic = currentInputConnection
                        if (ic != null) {
                            ic.commitText(t, 1)
                            hideTrBubble()
                        } else {
                            noteTv.text = "اضغط على صندوق الكتابة أولًا ثم اضغط إدراج"
                        }
                    }
                }, 320L)
            }
        }
        doneTv.setOnClickListener { leaveEdit() }
        card.viewTreeObserver.addOnWindowFocusChangeListener { has ->
            if (bubble === card && bubbleEditing) {
                if (has) showIme(if (outEt.hasFocus()) outEt else srcEt) else leaveEdit()
            }
        }
        // أثناء التعديل لا تُغلق النافذة بلمسة خارجها (لمس لوحة المفاتيح يُحسب «خارجًا»)
        card.setOnTouchListener { _, e ->
            if (e.actionMasked == MotionEvent.ACTION_OUTSIDE) {
                if (!bubbleEditing) hideTrBubble()
                true
            } else false
        }
        try { wm.addView(card, lp) } catch (e: Throwable) { return }
        bubble = card
        caps()
        redo()
    }

    // ===== شريط الحافظة: «لصق» + زر «ترجمة» يظهر بعد النسخ =====

    private var clipChip = ""
    private val chipExpire = Runnable {
        if (::toolbarBox.isInitialized && isInputViewShown && mode == Mode.LETTERS) refreshTop()
    }
    private var clipChipAt = 0L

    private fun clipChipActive() = false

    // ================= رمز التحقق من الرسائل (AxonCall أو الحافظة) =================

    private var codeChip: String? = null
    private var codeChipAt = 0L
    private var codeFrom = ""

    private val codeWords = listOf(
        "رمز", "كود", "الرمز", "التحقق", "تحقق", "المرور", "تفعيل", "الدخول",
        "otp", "code", "verification", "verify", "pin", "password", "one-time", "2fa"
    )

    /** يستخرج رمز تحقق من نص: إما أرقام وحدها، أو أرقام قرب كلمة "رمز" */
    private fun otpFrom(text: String): String? {
        val s = text.trim()
        if (s.isEmpty()) return null
        if (s.length in 4..8 && s.all { it.isDigit() }) return s
        val lower = s.lowercase()
        if (codeWords.none { lower.contains(it) }) return null
        val m = Regex("""(?<![\d.,])\d{4,8}(?![\d.,])""").findAll(s).toList()
        if (m.isEmpty()) return null
        val anchor = codeWords.mapNotNull { w -> lower.indexOf(w).takeIf { it >= 0 } }.minOrNull() ?: 0
        return m.minByOrNull { kotlin.math.abs(it.range.first - anchor) }?.value
    }

    private fun noteCode(code: String, from: String) {
        codeChip = code
        codeFrom = from
        codeChipAt = SystemClock.uptimeMillis()
        if (isInputViewShown && ::toolbarBox.isInitialized) mainH.post { refreshTop() }
    }

    /** الرمز صالح للعرض خمس دقائق من وصوله */
    private fun codeChipActive(): Boolean {
        val c = codeChip ?: return false
        if (c.isEmpty()) return false
        if (SystemClock.uptimeMillis() - codeChipAt > 5 * 60_000L) { codeChip = null; return false }
        return true
    }

    /** يستقبل الرمز من AxonCall فور وصول الرسالة، حتى واللوحة مخفية */
    private val codeReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, i: Intent?) {
            val code = i?.getStringExtra("code").orEmpty()
            if (code.length in 4..8 && code.all { it.isDigit() }) {
                noteCode(code, i?.getStringExtra("from").orEmpty())
            }
        }
    }

    private fun codeBar(): LinearLayout {
        val code = codeChip.orEmpty()
        val bar = barBase()
        bar.addView(View(this), lp(0.25f))
        val label = if (codeFrom.isBlank()) "رمز التحقق" else "رمز ${codeFrom.take(14)}"
        bar.addView(Key(label, kind = kPlain, ts = 0.040f) { }, lp(2.0f))
        bar.addView(View(this).apply { setBackgroundColor(withA(cAccent, 120)) },
            LinearLayout.LayoutParams(dp(1), (barPx() * 0.5f).toInt()).apply { gravity = Gravity.CENTER_VERTICAL })
        bar.addView(Key(code, kind = kPlain, ts = 0.058f, tint = cAccent) {
            insertText(code)
            codeChip = null
            refreshTop()
        }, lp(2.2f))
        bar.addView(Key("✕", kind = kPlain, ts = 0.045f) {
            codeChip = null
            refreshTop()
        }, lp(0.7f))
        return bar
    }

    private fun clipBar(): LinearLayout {
        val t = clipChip
        val bar = barBase()
        bar.addView(View(this), lp(0.3f))
        val one = t.replace('\n', ' ').trim()
        val preview = if (one.length > 20) one.take(20) + "…" else one
        bar.addView(Key(preview, kind = kPlain, ts = 0.040f, tint = cAccent) {
            clipChip = ""
            insertText(t)
            refreshTop()
        }, lp(4.8f))

        return bar
    }

    // ================= قاموس كبير + تصحيح تلقائي =================

    @Volatile private var bigAr: List<String> = emptyList()
    @Volatile private var bigEn: List<String> = emptyList()
    @Volatile private var knownAr: Set<String> = emptySet()
    @Volatile private var topAr: Set<String> = emptySet()
    @Volatile private var topEn: Set<String> = emptySet()
    @Volatile private var bucketAr: Map<Char, List<Pair<Int, String>>> = emptyMap()
    @Volatile private var bucketEn: Map<Char, List<Pair<Int, String>>> = emptyMap()
    @Volatile private var lenAr: Map<Int, List<Pair<String, String>>> = emptyMap()
    @Volatile private var lenEn: Map<Int, List<Pair<String, String>>> = emptyMap()
    @Volatile private var knownEn: Set<String> = emptySet()
    private var autoCorrect = true
    private var lastCorr: Triple<String, String, String>? = null

    private fun loadBigDicts() {
        Thread {
          try {
            var miss = ""
            fun read(name: String): List<String> = try {
                assets.open(name).bufferedReader().readLines().map { it.trim() }.filter { it.isNotEmpty() }
            } catch (e: Throwable) { miss += " $name"; emptyList() }
            val a = read("dict_ar.txt")
            val e = read("dict_en.txt")
            // كان الفشل صامتًا: بلا هذين الملفين تعمل الاقتراحات من القائمة المدمجة الصغيرة فقط
            if (miss.isNotEmpty()) TvLog.note(this, "القاموس الكبير مفقود:$miss", IllegalStateException(miss.trim()))
            bigAr = a
            bigEn = e
            topAr = (arWords + a.take(8000)).toHashSet()
            topEn = (enWords + e.take(8000)).map { it.lowercase() }.toHashSet()
            fun buckets(list: List<String>): Map<Char, List<Pair<Int, String>>> {
                val m = HashMap<Char, ArrayList<Pair<Int, String>>>()
                list.forEachIndexed { i, w -> if (w.isNotEmpty()) m.getOrPut(w.lowercase()[0]) { ArrayList() }.add(i to w) }
                return m
            }
            fun byLen(list: List<String>): Map<Int, List<Pair<String, String>>> {
                val m = HashMap<Int, ArrayList<Pair<String, String>>>()
                for (w in list) { val n = norm(w); m.getOrPut(n.length) { ArrayList() }.add(n to w) }
                return m
            }
            bucketAr = buckets(a)
            bucketEn = buckets(e)
            lenAr = byLen(arWords + a)
            lenEn = byLen(enWords + e)
            knownAr = (a + arWords).toHashSet()
            knownEn = (e + enWords).map { it.lowercase() }.toHashSet()
          } catch (t: Throwable) {
            // قاموس تالف أو ذاكرة ضيقة: نكمل بالقائمة المدمجة بدل أن ينهار الخيط
            TvLog.note(this, "خطأ تحميل القاموس", t)
          }
        }.start()
    }

    private fun norm(s: String): String {
        val sb = StringBuilder()
        for (ch in s.lowercase(Locale.ROOT)) {
            when (ch) {
                'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
                'ى' -> sb.append('ي')
                'ة' -> sb.append('ه')
                'ؤ' -> sb.append('و')
                'ئ' -> sb.append('ي')
                in 'ً'..'ْ', 'ـ' -> {}
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    // مسافة التحرير (مع تبديل حرفين متجاورين) بحد أقصى
    private fun editDist(a: String, b: String, maxD: Int): Int {
        if (abs(a.length - b.length) > maxD) return maxD + 1
        val n = a.length
        val m = b.length
        var pp = IntArray(m + 1)
        var p = IntArray(m + 1) { it }
        var c = IntArray(m + 1)
        for (i in 1..n) {
            c[0] = i
            var best = c[0]
            for (j in 1..m) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                var v = min(min(p[j] + 1, c[j - 1] + 1), p[j - 1] + cost)
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) v = min(v, pp[j - 2] + 1)
                c[j] = v
                if (v < best) best = v
            }
            if (best > maxD) return maxD + 1
            val t = pp; pp = p; p = c; c = t
        }
        return p[m]
    }

    private fun isKnown(w: String): Boolean {
        val ar = isArabic(w)
        val k = if (ar) w else w.lowercase()
        if ((learned[k] ?: 0) >= 2) return true
        val set = if (ar) knownAr else knownEn
        if (set.isEmpty()) return true
        return k in set
    }

    // أفضل التصحيحات: (الكلمة، المسافة) مرتبة بالمسافة ثم الشيوع
    private fun corrections(w: String, limit: Int = 5): List<Pair<String, Int>> {
        if (w.length < 2) return emptyList()
        val ar = isArabic(w)
        val byLen = if (ar) lenAr else lenEn
        if (byLen.isEmpty()) return emptyList()
        val nw = norm(w)
        val maxD = if (nw.length >= 7) 2 else 1
        val out = ArrayList<Triple<String, Int, Int>>()
        val seen = HashSet<String>()
        val lw = w.lowercase()
        val t0 = SystemClock.uptimeMillis()
        outer@ for (len in (nw.length - maxD)..(nw.length + maxD)) {
            val list = byLen[len] ?: continue
            for (idx in list.indices) {
                // حدّ زمني: لا نؤخّر الكتابة أكثر من ثوانٍ قليلة من الملّي ثانية في البحث عن تصحيح
                if ((idx and 127) == 127 && SystemClock.uptimeMillis() - t0 > 18L) break@outer
                val pr = list[idx]
                val nc = pr.first
                val cand = pr.second
                if (nw.isNotEmpty() && nc.isNotEmpty() && nw[0] != nc[0] && nw.length <= 4) continue
                val d = if (nc == nw) 0 else editDist(nw, nc, maxD)
                if (d > maxD) continue
                val lenDiff = if (nw.length >= nc.length) nw.length - nc.length else nc.length - nw.length
                if (d == 1 && nw.length <= 3 && lenDiff > 0) continue
                val key = cand.lowercase()
                if (key == lw || !seen.add(key)) continue
                out.add(Triple(cand, d, idx))
                if (out.size >= 60) break
            }
        }
        return out.sortedWith(compareBy<Triple<String, Int, Int>> { it.second }.thenBy { it.third })
            .take(limit).map { it.first to it.second }
    }

    private fun matchCase(src: String, w: String): String = when {
        src.length > 1 && src.all { !it.isLetter() || it.isUpperCase() } -> w.uppercase()
        src.isNotEmpty() && src[0].isUpperCase() -> w.replaceFirstChar { it.uppercaseChar() }
        else -> w
    }

    // يصحح الكلمة السابقة للمؤشر عند كتابة مسافة أو علامة ترقيم
    private fun maybeAutoCorrect(sep: String) {
        if (!autoCorrect || mode != Mode.LETTERS || !isTextField() || isPrivate()) return
        val v = (currentInputEditorInfo?.inputType ?: 0) and InputType.TYPE_MASK_VARIATION
        if (v == InputType.TYPE_TEXT_VARIATION_URI || v == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
            v == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS || v == InputType.TYPE_TEXT_VARIATION_FILTER) return
        val ic = currentInputConnection ?: return
        val w = currentWord()
        // تصحيح تلقائي: لا نغيّر كلمة قصيرة أو كلمة كتبتها من قبل
        if (w.length < 3 || isKnown(w)) return
        val key = if (isArabic(w)) w else w.lowercase()
        if ((learned[key] ?: 0) >= 1) return
        val best = corrections(w, 1).firstOrNull() ?: return
        // نسمح بالتصحيح إذا كانت مسافة المحرر 1 فقط (خطأ إملائي واحد)
        if (best.second > 1) return
        val fixed = matchCase(w, best.first)
        ic.beginBatchEdit()
        ic.deleteSurroundingText(w.length, 0)
        ic.commitText(fixed, 1)
        ic.endBatchEdit()
        lastCorr = Triple(w, fixed, sep)
    }

    // حذف مباشرة بعد التصحيح يعيد الكلمة الأصلية
    private fun undoAutoCorrect(): Boolean {
        val c = lastCorr ?: return false
        lastCorr = null
        val ic = currentInputConnection ?: return false
        val tail = c.second + c.third
        val before = ic.getTextBeforeCursor(tail.length, 0)?.toString() ?: return false
        if (before != tail) return false
        if (c.third.isNotEmpty()) {
            // بعد المسافة: نحذف المسافة فقط ويبقى المؤشر في آخر حرف من الكلمة المصحّحة
            ic.deleteSurroundingText(c.third.length, 0)
            lastCorr = null
            return true
        }
        ic.beginBatchEdit()
        ic.deleteSurroundingText(tail.length, 0)
        ic.commitText(c.first, 1)
        ic.endBatchEdit()
        learn(c.first)
        learn(c.first)
        clipChip = ""
        if (::toolbarBox.isInitialized && isInputViewShown) refreshTop()
        return true
    }


    // جذور ومشتقات الكلمات ← الرمز التعبيري (يُبحث عنها داخل الكلمة بعد توحيد الهمزات)
    private val emoStems = listOf(
        "بكي" to "😢", "بكا" to "😢", "ابكي" to "😢", "دموع" to "😢", "دمعه" to "😢", "حزين" to "😔", "حزن" to "😔",
        "زعل" to "😞", "ضيق" to "😞", "مكتئب" to "😞", "قهر" to "😤", "ضحك" to "😁", "اضحك" to "😁",
        "هههه" to "😂", "ههه" to "😂", "تبسم" to "😊", "ابتسم" to "😊", "مبسوط" to "😄", "فرح" to "😄",
        "سعيد" to "😄", "سعاده" to "😄", "وناسه" to "🥳", "حفله" to "🥳", "عيد" to "🎉", "مبروك" to "🎉",
        "تهنئه" to "🎉", "حبيب" to "😍", "احبك" to "❤️", "حبك" to "❤️", "يحب" to "❤️", "تحب" to "❤️",
        "نحب" to "❤️", "احب" to "❤️", "عشق" to "😍", "غرام" to "😍", "قلب" to "❤️", "بوس" to "😘",
        "غضب" to "😡", "معصب" to "😡", "عصب" to "😡", "زهق" to "😒", "ملل" to "🥱", "طفش" to "🥱",
        "نوم" to "😴", "نايم" to "😴", "انام" to "😴", "نعس" to "😪", "تعب" to "😩", "تعبان" to "😩",
        "مريض" to "🤒", "مرض" to "🤒", "خوف" to "😨", "خايف" to "😨", "صدم" to "😱", "مصدوم" to "😱",
        "خجل" to "😳", "استح" to "😳", "فكر" to "🤔", "يفكر" to "🤔", "سكت" to "🤐", "شكر" to "🙏",
        "يعطيك" to "🙏", "دعاء" to "🤲", "يارب" to "🤲", "الله" to "🤲", "تمام" to "👍", "ممتاز" to "👌",
        "رائع" to "👏", "برافو" to "👏", "قوي" to "💪", "قوه" to "💪", "نار" to "🔥", "حار" to "🥵",
        "برد" to "🥶", "مطر" to "🌧️", "شمس" to "☀️", "قمر" to "🌙", "ليل" to "🌙", "صباح" to "☀️",
        "مساء" to "🌙", "ورد" to "🌹", "زهر" to "🌸", "قهوه" to "☕", "شاي" to "🍵", "اكل" to "🍽️",
        "جوع" to "🤤", "جوعان" to "🤤", "بيتزا" to "🍕", "كيك" to "🎂", "ميلاد" to "🎂", "هديه" to "🎁",
        "فلوس" to "💰", "راتب" to "💰", "سياره" to "🚗", "سفر" to "✈️", "طياره" to "✈️", "بيت" to "🏠",
        "شغل" to "💼", "دوام" to "💼", "دراس" to "📚", "كتاب" to "📖", "جوال" to "📱", "صوره" to "📸",
        "موسيق" to "🎵", "اغني" to "🎶", "كوره" to "⚽", "مباراه" to "⚽", "قطه" to "🐱", "كلب" to "🐶",
        "سلام" to "👋", "مرحبا" to "👋", "هلا" to "👋", "باي" to "👋", "وداع" to "👋", "صح" to "✅",
        "غلط" to "❌", "لا" to "🙅", "عيون" to "👀", "شوف" to "👀", "سر" to "🤫", "كذب" to "🤥",
        "مجنون" to "🤪", "ميت" to "💀", "موت" to "💀", "قرف" to "🤢", "ياع" to "🤢", "عاده" to "🙂",
        "cry" to "😢", "sad" to "😔", "laugh" to "😁", "lol" to "😂", "haha" to "😂", "happy" to "😄",
        "smile" to "😊", "love" to "❤️", "kiss" to "😘", "angry" to "😡", "mad" to "😡", "sleep" to "😴",
        "tired" to "😩", "sick" to "🤒", "scared" to "😨", "shock" to "😱", "think" to "🤔", "thank" to "🙏",
        "pray" to "🤲", "ok" to "👌", "good" to "👍", "great" to "👏", "cool" to "😎", "fire" to "🔥",
        "hot" to "🥵", "cold" to "🥶", "rain" to "🌧️", "sun" to "☀️", "coffee" to "☕", "food" to "🍽️",
        "hungry" to "🤤", "pizza" to "🍕", "cake" to "🎂", "birthday" to "🎂", "gift" to "🎁", "money" to "💰",
        "car" to "🚗", "travel" to "✈️", "home" to "🏠", "work" to "💼", "study" to "📚", "book" to "📖",
        "music" to "🎵", "song" to "🎶", "ball" to "⚽", "cat" to "🐱", "dog" to "🐶", "hello" to "👋",
        "hi" to "👋", "bye" to "👋", "yes" to "✅", "no" to "🙅", "party" to "🥳", "congrat" to "🎉"
    ).map { normStem(it.first) to it.second }

    private fun normStem(x: String): String = norm(x)

    // رمز تعبيري مناسب للكلمة
    private fun emojiFor(w: String): String? {
        if (w.length < 2) return null
        emojiMap[w]?.let { return it }
        emojiMap[w.lowercase()]?.let { return it }
        val n0 = norm(w)
        val forms = linkedSetOf(n0)
        if (n0.startsWith("ال") && n0.length > 3) forms.add(n0.substring(2))
        for (pre in listOf("وال", "بال", "لل", "فال", "و", "ب", "ل", "ف")) {
            if (n0.startsWith(pre) && n0.length > pre.length + 1) {
                forms.add(n0.substring(pre.length))
                if (n0.startsWith(pre + "ال") && n0.length > pre.length + 3) forms.add(n0.substring(pre.length + 2))
            }
        }
        if (n0.endsWith("s") && n0.length > 3) forms.add(n0.dropLast(1))
        // المضارع: ي ت ن ا في أول الكلمة
        for (f in forms.toList()) if (f.length > 3 && f[0] in "يتنا") forms.add(f.substring(1))
        // كلمة كاملة ثم جزء من الكلمة (الأطول أولًا)
        for (n in forms) emoStems.firstOrNull { it.first == n }?.let { return it.second }
        for ((st, e) in emoStems.sortedByDescending { it.first.length }) {
            if (st.length >= 3 && forms.any { it.contains(st) }) return e
        }
        for (n in forms) {
            for ((k, v) in emojiMap) if (norm(k) == n) return v
        }
        for (n in forms) {
            for ((k, v) in emoKw) {
                val nk = norm(k)
                if (nk == n || (nk.length >= 3 && n.startsWith(nk)) || (n.length >= 3 && nk.startsWith(n))) {
                    return v.split(" ").firstOrNull { it.isNotEmpty() }
                }
            }
        }
        return null
    }

    // ================= لقطات الشاشة في الحافظة =================

    private var shotObserver: ContentObserver? = null
    private var lastShotId = -1L
    private val mainH by lazy { Handler(Looper.getMainLooper()) }
    private val shotRun = Runnable { checkShot() }
    // آخر 30 صورة مصغّرة فقط في الذاكرة
    private val thumbs = object : LinkedHashMap<String, Bitmap>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Bitmap>?) = size > 30
    }
    // طابور واحد لفحص لقطات الشاشة حتى لا تُضاف اللقطة مرتين
    private val shotExec = java.util.concurrent.Executors.newSingleThreadExecutor()

    private fun imgPerm(): String =
        if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_IMAGES
        else Manifest.permission.READ_EXTERNAL_STORAGE

    private fun hasImgPerm(): Boolean =
        Build.VERSION.SDK_INT < 23 || checkSelfPermission(imgPerm()) == PackageManager.PERMISSION_GRANTED

    private fun watchShots() {
        if (isTv) return
        if (shotObserver != null || !hasImgPerm()) return
        val o = object : ContentObserver(mainH) {
            override fun onChange(selfChange: Boolean) {
                mainH.removeCallbacks(shotRun)
                mainH.postDelayed(shotRun, 1500)
            }
        }
        try {
            contentResolver.registerContentObserver(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, true, o)
            shotObserver = o
        } catch (e: Throwable) { }
    }

    private fun checkShot() {
        if (shotExec.isShutdown) return
        try { shotExec.execute {
            try {
                val col = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                val proj = arrayOf(
                    MediaStore.Images.Media._ID, MediaStore.Images.Media.DISPLAY_NAME,
                    MediaStore.Images.Media.DATE_ADDED, MediaStore.Images.Media.BUCKET_DISPLAY_NAME
                )
                contentResolver.query(col, proj, null, null, MediaStore.Images.Media.DATE_ADDED + " DESC")?.use { c ->
                    if (!c.moveToFirst()) return@use
                    val id = c.getLong(0)
                    val name = c.getString(1) ?: ""
                    val added = c.getLong(2)
                    val bucket = c.getString(3) ?: ""
                    if (id == lastShotId) return@use
                    if (System.currentTimeMillis() / 1000 - added > 90) return@use
                    val shot = name.contains("screenshot", true) || bucket.contains("screenshot", true) ||
                        name.contains("لقطة") || bucket.contains("لقطات")
                    if (!shot) return@use
                    lastShotId = id
                    val ext = if (name.endsWith(".png", true)) "png" else "jpg"
                    val dir = File(filesDir, "clipimg").apply { mkdirs() }
                    val f = File(dir, "shot_$id.$ext")
                    contentResolver.openInputStream(ContentUris.withAppendedId(col, id))?.use { inp ->
                        f.outputStream().use { inp.copyTo(it) }
                    }
                    cropBars(f)
                    if (f.length() > 0) mainH.post {
                        addClip("img:" + f.absolutePath)
                        if (isInputViewShown && ::status.isInitialized) showStatus("أُضيفت لقطة الشاشة إلى الحافظة")
                    }
                }
            } catch (e: Throwable) { }
        } } catch (e: Throwable) { }   // الطابور أُوقف أثناء إغلاق اللوحة
    }

    // قص شريط الحالة العلوي وشريط التنقل السفلي من لقطة الشاشة
    private fun cropBars(f: File) {
        try {
            // لقطة 1440×3200 بالدقّة الكاملة = ١٨ ميغا، والقصّ ينسخها فتصبح ٣٦ ميغا في لحظة.
            // نقيس أولًا ونصغّر إلى ما لا يزيد عن ١٦٠٠ بكسل طولًا — يكفي للحافظة بفارق كبير.
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(f.absolutePath, o)
            if (o.outHeight <= 0 || o.outWidth <= 0) return
            var s = 1
            while (o.outHeight / (s * 2) >= 1600) s *= 2
            val bmp = BitmapFactory.decodeFile(
                f.absolutePath, BitmapFactory.Options().apply { inSampleSize = s }
            ) ?: return
            val dm = android.util.DisplayMetrics()
            @Suppress("DEPRECATION")
            (getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay.getRealMetrics(dm)
            val sh = max(dm.heightPixels, dm.widthPixels).toFloat()
            val sw = min(dm.heightPixels, dm.widthPixels).toFloat()
            if (bmp.height <= bmp.width) { bmp.recycle(); return }
            if (abs(bmp.height.toFloat() / bmp.width - sh / sw) > 0.06f) { bmp.recycle(); return }
            fun dim(n: String): Int {
                val id = resources.getIdentifier(n, "dimen", "android")
                return if (id > 0) resources.getDimensionPixelSize(id) else 0
            }
            val sc = bmp.height / sh
            val top = (dim("status_bar_height") * sc).toInt()
            val bot = (dim("navigation_bar_height") * sc).toInt()
            val h = bmp.height - top - bot
            if (top <= 0 && bot <= 0 || h < bmp.height / 2) { bmp.recycle(); return }
            val out = android.graphics.Bitmap.createBitmap(bmp, 0, top, bmp.width, h)
            val png = f.name.endsWith(".png", true)
            f.outputStream().use {
                out.compress(if (png) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG, 92, it)
            }
            if (out !== bmp) out.recycle()
            bmp.recycle()
        } catch (e: Throwable) { }
    }

    private fun dropClipFile(item: String) {
        if (item.startsWith("img:")) {
            thumbs.remove(item)
            try { File(item.removePrefix("img:")).delete() } catch (e: Throwable) { }
        }
    }

    private fun thumb(item: String, maxPx: Int): Bitmap? {
        thumbs[item]?.let { return it }
        val path = item.removePrefix("img:")
        return try {
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, o)
            var s = 1
            while (o.outHeight / (s * 2) >= maxPx) s *= 2
            BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = s })?.also { thumbs[item] = it }
        } catch (e: Throwable) { null }
    }

    private fun pasteImage(item: String) {
        val f = File(item.removePrefix("img:"))
        if (!f.exists()) { showStatus("الصورة لم تعد موجودة"); return }
        val uri = try { FileProvider.getUriForFile(this, "$packageName.files", f) } catch (e: Throwable) { null }
        if (uri == null) { showStatus("تعذّر لصق الصورة"); return }
        val mime = when {
            f.name.endsWith(".png", true) -> "image/png"
            f.name.endsWith(".gif", true) -> "image/gif"
            else -> "image/jpeg"
        }
        val ei = currentInputEditorInfo
        val ic = currentInputConnection
        if (ei != null && ic != null) {
            val types = EditorInfoCompat.getContentMimeTypes(ei)
            if (types.any { ClipDescription.compareMimeTypes(mime, it) }) {
                val info = InputContentInfoCompat(uri, ClipDescription("صورة", arrayOf(mime)), null)
                val flags = if (Build.VERSION.SDK_INT >= 25) InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION else 0
                if (InputConnectionCompat.commitContent(ic, ei, info, flags, null)) return
            }
        }
        ownClip = SystemClock.uptimeMillis()
        cm.setPrimaryClip(ClipData.newUri(contentResolver, "صورة", uri))
        showStatus(if (mime == "image/gif") "هذا التطبيق لا يقبل GIF من لوحة المفاتيح. نسخته: اضغط مطولاً في الخانة واختر لصق"
                   else "هذه الخانة لا تقبل الصور مباشرة. نسخت الصورة: اضغط مطولاً في الخانة واختر لصق")
    }

    // ================= زر «ترجمة» العائم عند النسخ =================

    private var pill: View? = null
    private val hidePillRun = Runnable { hidePill() }

    private fun hidePill() {
        val v = pill ?: return
        pill = null
        mainH.removeCallbacks(hidePillRun)
        try { (getSystemService(Context.WINDOW_SERVICE) as WindowManager).removeView(v) } catch (e: Throwable) { }
    }

    private fun showPill(text: String) {
        hidePill()
        if (isTv) return
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val d = resources.displayMetrics.density
        fun px(v: Float) = (v * d).toInt()
        val v = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            gravity = Gravity.CENTER_VERTICAL
            setPadding(px(8f), px(6f), px(14f), px(6f))
            background = GradientDrawable().apply {
                val r = px(26f).toFloat()
                cornerRadii = floatArrayOf(r, r, 0f, 0f, 0f, 0f, r, r)
                setColor(Color.rgb(33, 150, 243))
            }
            elevation = px(8f).toFloat()
        }
        v.addView(TextView(this).apply {
            this.text = "✕"
            textSize = 13f
            setTextColor(Color.rgb(33, 150, 243))
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.WHITE)
            }
            setOnClickListener { hidePill() }
        }, LinearLayout.LayoutParams(px(26f), px(26f)))
        v.addView(TextView(this).apply {
            this.text = "ترجمة  aأ"
            textSize = 16f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(px(10f), px(4f), 0, px(4f))
            setOnClickListener {
                hidePill()
                showTrBubble(text)
            }
        })
        @Suppress("DEPRECATION")
        val type = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                   else WindowManager.LayoutParams.TYPE_PHONE
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            y = (resources.displayMetrics.heightPixels * 0.22f).toInt()
        }
        try { wm.addView(v, lp) } catch (e: Throwable) { return }
        pill = v
        mainH.postDelayed(hidePillRun, 6000)
    }

    // ================= GIF (GIPHY) =================

    private val gifCats = listOf(
        "رائج" to "", "ضحك" to "laugh", "حب" to "love", "شكرًا" to "thank you", "مبروك" to "congratulations",
        "صباح الخير" to "good morning", "تصفيق" to "applause", "حزين" to "sad", "واو" to "wow",
        "رقص" to "dance", "موافق" to "ok", "مرحبا" to "hello", "غضب" to "angry", "نعسان" to "sleepy"
    )
    private var gifQuery = ""
    private var gifItems: List<Pair<String, String>> = emptyList()
    private var gifMsg = ""
    private var gifSearch = false
    private val gifBuf = StringBuilder()
    // كاش GIF بحدّ بالبايت لا بالعدد: ٦٠ ملفًا كانت تصل إلى ١٠٠ ميغا وتقتل عملية اللوحة
    private val GIF_CACHE_MAX = 12L * 1024 * 1024   // ١٢ ميغا
    private var gifCacheBytes = 0L
    private val gifBytes = object : LinkedHashMap<String, ByteArray>(32, 0.75f, true) {
        override fun put(key: String, value: ByteArray): ByteArray? {
            val prev = super.put(key, value)
            gifCacheBytes += value.size.toLong() - (prev?.size?.toLong() ?: 0L)
            // الأقدم استخدامًا أولًا (accessOrder = true) حتى ننزل تحت الحد
            while (gifCacheBytes > GIF_CACHE_MAX && size > 1) {
                val k = keys.firstOrNull() ?: break
                super.remove(k)?.let { gifCacheBytes -= it.size.toLong() }
            }
            return prev
        }
        override fun remove(key: String): ByteArray? {
            val v = super.remove(key)
            if (v != null) gifCacheBytes -= v.size.toLong()
            return v
        }
        override fun clear() {
            super.clear()
            gifCacheBytes = 0L
        }
    }

    // تحميل صور GIF: 4 في نفس الوقت، وكل صورة تُحمَّل مرة واحدة وتظهر في خانتها الحالية
    private val gifPool = java.util.concurrent.Executors.newFixedThreadPool(4)
    private val gifWaiting = HashMap<String, ImageView>()
    private val gifLoading = HashSet<String>()

    private fun httpBytes(url: String): ByteArray? = try {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 8000
        c.readTimeout = 15000
        c.inputStream.use { it.readBytes() }
    } catch (e: Throwable) { null }

    private fun openGif() {
        emoSearch = false
        gifSearch = false
        mode = Mode.GIF
        if (gifItems.isEmpty()) loadGifs(gifQuery) else render()
    }

    private fun loadGifs(q: String) {
        gifQuery = q
        // بلا مفتاح خاص نستعمل مفتاح GIPHY العام المجاني للتجربة
        val key = BuildConfig.GIPHY_KEY.ifEmpty { "dc6zaTOxFJmzC" }
        if (key.isEmpty()) {
            gifItems = emptyList()
            gifMsg = "لتشغيل GIF أضف مفتاح GIPHY في إعدادات المستودع (GIPHY_KEY)"
            render()
            return
        }
        gifItems = emptyList()
        gifMsg = "جاري التحميل…"
        render()
        Thread {
            val enc = URLEncoder.encode(q, "UTF-8")
            val u = if (q.isEmpty()) "https://api.giphy.com/v1/gifs/trending?api_key=$key&limit=30&rating=g"
                    else "https://api.giphy.com/v1/gifs/search?api_key=$key&q=$enc&limit=30&rating=g&lang=" +
                         (if (isArabic(q)) "ar" else "en")
            val list = ArrayList<Pair<String, String>>()
            var err = false
            try {
                val body = httpBytes(u)?.toString(Charsets.UTF_8)
                if (body == null) err = true else {
                    val arr = JSONObject(body).getJSONArray("data")
                    for (i in 0 until arr.length()) {
                        val im = arr.getJSONObject(i).getJSONObject("images")
                        val prev = im.optJSONObject("fixed_width_small")?.optString("url") ?: continue
                        val full = im.optJSONObject("fixed_width")?.optString("url") ?: prev
                        if (prev.isNotEmpty()) list.add(prev to full)
                    }
                }
            } catch (e: Throwable) { err = true }
            mainH.post {
                if (gifQuery != q) return@post
                gifItems = list
                gifMsg = when {
                    err -> "تعذّر الاتصال، تأكد من الإنترنت"
                    list.isEmpty() -> "لا توجد نتائج"
                    else -> ""
                }
                if (mode == Mode.GIF) render()
            }
        }.start()
    }

    private fun showGifInto(iv: ImageView, bytes: ByteArray) {
        try {
            if (Build.VERSION.SDK_INT >= 28) {
                val d = ImageDecoder.decodeDrawable(ImageDecoder.createSource(ByteBuffer.wrap(bytes)))
                iv.setImageDrawable(d)
                if (d is AnimatedImageDrawable) d.start()
            } else {
                iv.setImageBitmap(BitmapFactory.decodeByteArray(bytes, 0, bytes.size))
            }
        } catch (e: Throwable) { }
    }

    private fun gifChips(): LinearLayout {
        val bar = barBase()
        val sv = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            gravity = Gravity.CENTER_VERTICAL
        }
        row.addView(Key(kind = kBar, icon = icMagnify) {
            gifSearch = true
            gifBuf.setLength(0)
            mode = Mode.LETTERS
            render()
        }, LinearLayout.LayoutParams((barPx() * 0.95f).toInt(), barPx()))
        for ((label, q) in gifCats) {
            row.addView(Key(label, kind = kPill, ts = 0.036f, active = q == gifQuery) { loadGifs(q) },
                LinearLayout.LayoutParams((base() * (0.08f + label.length * 0.028f)).toInt(), (barPx() * 0.78f).toInt())
                    .apply { setMargins(dp(3), 0, dp(3), 0) })
        }
        sv.addView(row, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.MATCH_PARENT))
        bar.addView(sv, lp(1f))
        return bar
    }

    private fun gifSearchBar(): LinearLayout {
        val bar = barBase()
        bar.addView(Key(kind = kBar, icon = icCloseFill) {
            gifSearch = false
            openGif()
        }, lp(0.9f))
        bar.addView(TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_PX, fs(0.042f))
            gravity = Gravity.CENTER
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.START
            if (gifBuf.isEmpty()) { text = "ابحث عن GIF"; setTextColor(cHint) }
            else { text = gifBuf.toString(); setTextColor(cText) }
        }, lp(5f))
        bar.addView(Key(kind = kBar, icon = icMagnify) { runGifSearch() }, lp(0.9f))
        return bar
    }

    private fun runGifSearch() {
        val q = gifBuf.toString().trim().ifEmpty { gifQuery.ifBlank { "hello" } }
        gifSearch = false
        mode = Mode.GIF
        loadGifs(q)
    }

    // ملصقات جاهزة بلا إنترنت: الأكثر شيوعًا وإعجابًا
    private val stickerPacks: List<Pair<String, List<String>>> = listOf(
        "الأكثر" to listOf("ما شاء الله 🌹", "الله يعطيك العافية 💪", "تسلم يدينك ❤️", "مبروك 🎉🎊", "الله يسلمك 🤍",
            "جزاك الله خير 🤲", "صباح الخير ☀️", "مساء الخير 🌙", "تصبح على خير 😴", "يعطيك العافية 👏",
            "أحبك ❤️", "شكرًا 🌷", "العفو 😊", "إن شاء الله 🤲", "بالتوفيق ✨",
            "الله يحفظك 🕊️", "كل عام وأنتم بخير 🌙", "رمضان مبارك 🌙✨", "عيدكم مبارك 🎈", "جمعة مباركة 🕌"),
        "إعجاب" to listOf("👍", "👏👏👏", "🔥🔥🔥", "💯", "😍😍😍", "❤️❤️❤️", "🙌", "🤩", "😎👍", "✨💫✨",
            "🥰", "💖", "⭐⭐⭐⭐⭐", "🏆", "🎯", "💪🔥", "👌", "😂😂😂", "🤣", "😭😂"),
        "تعابير" to listOf("(◕‿◕)", "ʕ•ᴥ•ʔ", "(╯°□°)╯︵ ┻━┻", "¯\\_(ツ)_/¯", "(ಥ﹏ಥ)", "(づ｡◕‿‿◕｡)づ", "٩(◕‿◕｡)۶",
            "(¬‿¬)", "(≧▽≦)", "(｡•́︿•̀｡)", "(ノ◕ヮ◕)ノ*:･ﾟ✧", "ლ(╹◡╹ლ)", "(•_•) ( •_•)>⌐■-■ (⌐■_■)", "(҂◡_◡)", "(☞ﾟヮﾟ)☞"),
        "مشاعر" to listOf("وحشتني 🥺", "تعبان 😮‍💨", "زهقان 😒", "نعسان 😴", "جوعان 🍔", "فرحان 🥳", "زعلان 😔",
            "مستحيل 😱", "طيب 🙂", "لا حول ولا قوة إلا بالله", "يا ساتر 🙈", "خلاص 🤝", "تمام 👌", "ماشي ✌️", "أبشر 🫡")
    )
    private var stickerCat = 0

    private fun buildGif() {
        val cell = (emoRowPx() * 0.95f).toInt()
        val tabs = newRow(emoBarPx()).apply { setBackgroundColor(cCatBar) }
        stickerPacks.forEachIndexed { i, pk ->
            tabs.addView(TextView(this).apply {
                text = pk.first
                typeface = tf
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_PX, fs(0.036f))
                setTextColor(if (i == stickerCat) cAccent else cText)
                setOnClickListener { stickerCat = i; render() }
            }, lp(1f))
        }
        content.addView(tabs)
        val grid = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
        }
        stickerPacks[stickerCat.coerceIn(0, stickerPacks.size - 1)].second.chunked(2).forEach { chunk ->
            val line = newRow(cell)
            for (t in chunk) {
                line.addView(TextView(this).apply {
                    text = t
                    typeface = tf
                    gravity = Gravity.CENTER
                    maxLines = 2
                    setPadding(dp(4), dp(2), dp(4), dp(2))
                    setTextColor(cText)
                    setTextSize(TypedValue.COMPLEX_UNIT_PX, fs(if (t.length <= 6) 0.062f else 0.040f))
                    setOnClickListener { insertText(t) }
                }, lp(1f))
            }
            repeat(2 - chunk.size) { line.addView(View(this), lp(1f)) }
            grid.addView(line)
        }
        content.addView(ScrollView(this).apply {
            setBackgroundColor(cEmoBg)
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, emoGridPx() - emoBarPx())
            addView(grid)
        })
        content.addView(gifBottomBar())
    }

    private fun gifEmptyView(): TextView = TextView(this).apply {
        text = gifMsg
        setTextColor(cHint)
        setTextSize(TypedValue.COMPLEX_UNIT_PX, fs(0.036f))
        gravity = Gravity.CENTER
        setPadding(dp(12), dp(50), dp(12), 0)
    }

    private fun gifTileView(prev: String, full: String): ImageView = ImageView(this).apply {
        scaleType = ImageView.ScaleType.CENTER_CROP
        setPadding(dp(2), dp(2), dp(2), dp(2))
        setBackgroundColor(cEmoBg)
        setOnClickListener { sendGif(full) }
        val cached = gifBytes[prev]
        if (cached != null) showGifInto(this, cached) else {
            gifWaiting[prev] = this
            if (!gifPool.isShutdown && gifLoading.add(prev)) try {
                gifPool.execute {
                    val bts = httpBytes(prev)
                    mainH.post {
                        gifLoading.remove(prev)
                        val target = gifWaiting.remove(prev)
                        if (bts != null) {
                            gifBytes[prev] = bts
                            if (target != null && mode == Mode.GIF) showGifInto(target, bts)
                        }
                    }
                }
            } catch (e: Throwable) { gifLoading.remove(prev) }
        }
    }

    private fun gifBottomBar(): LinearLayout = newRow(emoBarPx()).apply {
        setBackgroundColor(cCatBar)
        addView(Key(kind = kCat, icon = icKeyboard) { go(Mode.LETTERS) }, lp(1f))
        addView(Key("ملصقات بلا إنترنت", kind = kPlain, ts = 0.030f, tint = cHint) {}, lp(3f))
        addView(Key(kind = kCat, icon = icSmile) { go(Mode.EMOJI) }, lp(1f))
        addView(Key(kind = kCat, icon = icBackFill, repeat = true) { deleteChar() }, lp(1f))
    }

    private fun sendGif(url: String) {
        showStatus("جاري إرسال GIF…")
        Thread {
            val bts = httpBytes(url)
            mainH.post {
                if (bts == null) { showStatus("تعذّر تحميل GIF"); return@post }
                val dir = File(filesDir, "clipimg").apply { mkdirs() }
                val f = File(dir, "gif_" + abs(url.hashCode()) + ".gif")
                try { f.writeBytes(bts) } catch (e: Throwable) { showStatus("تعذّر حفظ GIF"); return@post }
                // نُبقي آخر 20 ملف GIF فقط حتى لا تمتلئ ذاكرة الهاتف
                try {
                    dir.listFiles()?.filter { it.name.startsWith("gif_") }
                        ?.sortedByDescending { it.lastModified() }
                        ?.drop(20)?.forEach { it.delete() }
                } catch (e: Throwable) { }
                if (!isInputViewShown) {
                    // أُغلقت اللوحة أثناء التحميل: ننسخ الـ GIF للحافظة بدل أن يضيع
                    try {
                        val uri = FileProvider.getUriForFile(this, "$packageName.files", f)
                        ownClip = SystemClock.uptimeMillis()
                        cm.setPrimaryClip(ClipData.newUri(contentResolver, "GIF", uri))
                    } catch (e: Throwable) { }
                    return@post
                }
                status.visibility = View.GONE
                pasteImage("img:" + f.absolutePath)
            }
        }.start()
    }

    // ================= Google TV: التحكم بالريموت =================

    private val isTv: Boolean by lazy {
        val um = getSystemService(Context.UI_MODE_SERVICE) as android.app.UiModeManager
        BuildConfig.IS_TV ||
            um.currentModeType == android.content.res.Configuration.UI_MODE_TYPE_TELEVISION ||
            packageManager.hasSystemFeature("android.software.leanback")
    }
    private var tvFocus: View? = null
    private var tvX = -1f
    private var tvY = -1f
    private val tvRing by lazy {
        GradientDrawable().apply {
            cornerRadius = dpf(10f)
            setStroke(dp(3), cAccent)
            setColor(Color.argb(40, Color.red(cAccent), Color.green(cAccent), Color.blue(cAccent)))
        }
    }

    // كل العناصر القابلة للضغط والظاهرة في اللوحة
    private fun tvTargets(): List<View> {
        val out = ArrayList<View>()
        fun walk(v: View) {
            if (!v.isShown || v.width == 0 || v.height == 0) return
            if (v is Key) { if (v.label.isNotEmpty() || v.icon != 0) out.add(v); return }
            if (v is ViewGroup) { for (i in 0 until v.childCount) walk(v.getChildAt(i)) ; return }
            if (v.isClickable && v.hasOnClickListeners()) out.add(v)
        }
        if (::rootView.isInitialized) walk(rootView)
        return out
    }

    private fun centerOf(v: View): Pair<Float, Float> {
        val loc = IntArray(2)
        v.getLocationOnScreen(loc)
        return (loc[0] + v.width / 2f) to (loc[1] + v.height / 2f)
    }

    private fun tvSet(v: View?) {
        tvFocus?.foreground = null
        tvFocus = v
        if (v == null) return
        v.foreground = tvRing
        val (x, y) = centerOf(v)
        tvX = x; tvY = y
        v.requestRectangleOnScreen(Rect(0, 0, v.width, v.height), false)
    }

    // بعد إعادة رسم اللوحة: نرجع التحديد لأقرب زر لمكانه السابق
    private fun tvRestore() {
        if (!isTv) return
        if (!::rootView.isInitialized) return
        rootView.post {
            val list = tvTargets()
            if (list.isEmpty()) return@post
            if (tvX < 0) {
                // أول مرة: أول حرف في صف الحروف الأول
                // نتجاوز زر «ع» في الشريط العلوي ونبدأ من أول حرف فعلي في الصفوف
                val keys = list.filterIsInstance<Key>()
                tvSet(keys.firstOrNull { it.cal != 0 && it.label.length == 1 }
                    ?: keys.firstOrNull { it.label.length == 1 } ?: list[0])
                return@post
            }
            tvSet(list.minByOrNull { val (x, y) = centerOf(it); (x - tvX) * (x - tvX) + (y - tvY) * (y - tvY) })
        }
    }

    private fun tvMove(dx: Int, dy: Int) {
        val list = tvTargets()
        if (list.isEmpty()) return
        val cur = tvFocus
        if (cur == null || cur !in list) { tvRestore(); return }
        val (cx, cy) = centerOf(cur)
        var best: View? = null
        var bestScore = Float.MAX_VALUE
        for (v in list) {
            if (v === cur) continue
            val (x, y) = centerOf(v)
            val along = if (dx != 0) (x - cx) * dx else (y - cy) * dy
            if (along <= 4f) continue
            val across = if (dx != 0) abs(y - cy) else abs(x - cx)
            val score = along + across * 3f
            if (score < bestScore) { bestScore = score; best = v }
        }
        if (best != null) tvSet(best)
    }

    private fun tvPress() {
        val v = tvFocus ?: return
        if (v is Key) v.press() else v.performClick()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        try {
            if (isTv && isInputViewShown && ::rootView.isInitialized) {
                when (keyCode) {
                    KeyEvent.KEYCODE_DPAD_UP -> { tvMove(0, -1); return true }
                    KeyEvent.KEYCODE_DPAD_DOWN -> { tvMove(0, 1); return true }
                    KeyEvent.KEYCODE_DPAD_LEFT -> { tvMove(-1, 0); return true }
                    KeyEvent.KEYCODE_DPAD_RIGHT -> { tvMove(1, 0); return true }
                    KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                        if (event.repeatCount == 0) tvPress()
                        return true
                    }
                }
            }
        } catch (t: Throwable) {
            TvLog.note(this, "خطأ مفتاح الريموت", t)
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        if (isTv && isInputViewShown && ::rootView.isInitialized) {
            when (keyCode) {
                KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_LEFT,
                KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER,
                KeyEvent.KEYCODE_NUMPAD_ENTER -> return true
            }
        }
        return super.onKeyUp(keyCode, event)
    }

    // ================= القاموس وتكملة الكلمات =================

    private fun isWordChar(c: Char) = Character.isLetter(c) || c == '\'' || c in 'ً'..'ْ'

    private fun currentWord(): String {
        val ic = currentInputConnection ?: return ""
        if (!ic.getSelectedText(0).isNullOrEmpty()) return ""
        val before = ic.getTextBeforeCursor(48, 0)?.toString() ?: return ""
        var i = before.length
        while (i > 0 && isWordChar(before[i - 1])) i--
        return before.substring(i)
    }

    private fun isWordText(w: String) = w.any { Character.isLetter(it) }

    private fun previousWord(): String {
        val ic = currentInputConnection ?: return ""
        val before = ic.getTextBeforeCursor(96, 0)?.toString() ?: return ""
        var i = before.length
        while (i > 0 && isWordChar(before[i - 1])) i--
        while (i > 0 && !isWordChar(before[i - 1]) && before[i - 1] != '\n') i--
        if (i > 0 && before[i - 1] == '\n') return ""
        val end = i
        while (i > 0 && isWordChar(before[i - 1])) i--
        return before.substring(i, end)
    }

    private fun suggKey() = previousWord() + "|" + currentWord()

    // كلمات تأتي غالبًا بعد كلمة معيّنة (تُستعمل حين تكون الكلمة الحالية فارغة)
    private val arNextSeed: Map<String, List<String>> = mapOf(
        "انا" to listOf("احب", "اريد", "ابي", "اقدر", "ما"),
        "احب" to listOf("اكل", "البس", "العب", "اقرا", "اسمع"),
        "اريد" to listOf("اكل", "اروح", "اشتري", "اسوي", "اتكلم"),
        "ابي" to listOf("اكل", "اروح", "اشوف", "اسوي"),
        "ما" to listOf("احب", "اقدر", "ادري", "اعرف", "فيه"),
        "لا" to listOf("اعرف", "شكرا", "بأس", "مو", "ادري"),
        "في" to listOf("البيت", "المدرسة", "الشغل", "الحين", "الله"),
        "من" to listOf("فضلك", "الصبح", "الحين", "اليوم", "الله"),
        "على" to listOf("طول", "الله", "راسي", "كل", "الحال"),
        "الله" to listOf("يعطيك", "يحفظك", "يسلمك", "يوفقك", "يرحمه"),
        "يعطيك" to listOf("العافية", "الف", "الصحة"),
        "شكرا" to listOf("جزيلا", "لك", "يا", "على"),
        "انت" to listOf("وينك", "شلونك", "زين", "تحب", "تقدر"),
        "كيف" to listOf("حالك", "الحال", "اقدر", "تسوي"),
        "متى" to listOf("ترجع", "بتوصل", "راح", "نروح"),
        "هل" to listOf("تريد", "تقدر", "تعرف", "ممكن"),
        "وش" to listOf("اسوي", "تبي", "رايك", "صار"),
        "كتب" to listOf("احب", "تطلع", "اكتب", "لي", "عن"),
        "احبك" to listOf("كثير", "يا", "ومشتاق", "من"),
        "تبي" to listOf("اكل", "اروح", "تشرب", "تسوي"),
        "ان" to listOf("شاء", "شاء الله", "ما", "يكون")
    )

    private fun candidates(): List<String> {
        if (closedKey != null && closedKey == suggKey()) return emptyList()
        closedKey = null
        if (swipeAlts.isNotEmpty()) return swipeAlts
        val cur = currentWord()
        val prev = previousWord()
        val ar = if (cur.isNotEmpty()) isArabic(cur) else if (prev.isNotEmpty()) isArabic(prev) else isAr
        if (cur.isEmpty()) return emptyList()
        val scores = HashMap<String, Int>()
        val dict = if (ar) arWords else enWords
        if (cur.isNotEmpty()) {
            val p = cur.lowercase()
            for (w in dict) {
                val lw = w.lowercase()
                if (lw.length > p.length && lw.startsWith(p)) scores[w] = (scores[w] ?: 0) + 3
            }
            for ((w, n) in learned) {
                val lw = w.lowercase()
                if (lw.length > p.length && lw.startsWith(p)) scores[w] = (scores[w] ?: 0) + 8 + n * 10
            }
            val bucket = (if (ar) bucketAr else bucketEn)[p[0]] ?: emptyList()
            var hits = 0
            for ((rank, bw) in bucket) {
                if (hits >= 25) break
                val lw = bw.lowercase()
                if (lw.length > p.length && lw.startsWith(p)) {
                    scores[bw] = (scores[bw] ?: 0) + 4 + max(0, 6 - rank / 1500)
                    hits++
                }
            }
            if (cur.length >= 2 && !isKnown(cur)) {
                for ((cw, dd) in corrections(cur)) scores[cw] = (scores[cw] ?: 0) + 40 - dd * 10
            }
            if (prev.isNotEmpty()) {
                bigIdx[prev]?.forEach { (nw, n) ->
                    if (nw.lowercase().startsWith(p)) scores[nw] = (scores[nw] ?: 0) + 20 + n * 15
                }
            }
        } else {
            bigIdx[prev]?.forEach { (nw, n) -> scores[nw] = (scores[nw] ?: 0) + 20 + n * 15 }
            if (ar) arNextSeed[prev]?.forEachIndexed { k, nw -> scores[nw] = (scores[nw] ?: 0) + 14 - k }
            val fillers = if (ar) listOf("في", "من", "على", "الله", "بس", "مره", "إن")
                          else listOf("I", "the", "you", "to", "and", "is", "it")
            fillers.forEachIndexed { k, w -> if (w != prev) scores[w] = (scores[w] ?: 0) + 7 - k }
        }
        val words = scores.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key.length })
            .map { it.key }
            .filter { it != cur }
            .take(5)   // عرض 5 اقتراحات بدلاً من 3
            .toMutableList()
        if (cur.isNotEmpty() && cur[0].isUpperCase()) {
            for (k in words.indices) words[k] = words[k].replaceFirstChar { it.uppercaseChar() }
        }
        if (cur.length >= 2) words.add(cur)
        suggEmoji = null
        if (emojiSugOn) {
            suggEmoji = emojiFor(cur) ?: emojiFor(prev)
        }
        return words
    }

    private fun applySuggestion(w: String) {
        val ic = currentInputConnection ?: return
        if (!isWordText(w)) {
            ic.commitText(w, 1)
            addRecentEmoji(w)
            return
        }
        if (swipeAlts.isNotEmpty() && w in swipeAlts) {
            ic.beginBatchEdit()
            ic.deleteSurroundingText(swipePre.length + swipeLast.length + 1, 0)
            ic.commitText("$swipePre$w ", 1)
            ic.endBatchEdit()
            swipeAlts = emptyList()
            learn(w)
            return
        }
        swipeAlts = emptyList()
        val cur = currentWord()
        val prev = previousWord()
        ic.beginBatchEdit()
        ic.deleteSurroundingText(cur.length, 0)
        ic.commitText("$w ", 1)
        ic.endBatchEdit()
        learn(w)
        learnPair(prev, w)
    }

    private fun learnPair(prev: String, w: String) {
        if (!learnOn || prev.isEmpty() || w.isEmpty() || isPrivate()) return
        val k = prev + "\u001F" + w
        bigrams[k] = (bigrams[k] ?: 0) + 1
        if (bigrams.size > 3000) {
            bigrams.entries.minByOrNull { it.value }?.key?.let { bigrams.remove(it) }
        }
        bigIdx.getOrPut(prev) { HashMap() }[w] = bigrams[k] ?: 1
        scheduleSaveWords()
    }

    private fun learn(w: String) {
        if (!learnOn || w.length < 2 || isPrivate()) return
        val key = if (isArabic(w)) w else w.lowercase()
        learned[key] = (learned[key] ?: 0) + 1
        if (learned.size > 2000) {
            learned.entries.minByOrNull { it.value }?.key?.let { learned.remove(it) }
        }
        scheduleSaveWords()
    }

    // فهرس الأزواج: الكلمة السابقة ← (الكلمة التالية، العدد)
    private val bigIdx = HashMap<String, HashMap<String, Int>>()
    private val saveWordsRun = Runnable {
        prefs.edit()
            .putString("words", learned.entries.joinToString("\u001E") { it.key + "\u001F" + it.value })
            .putString("bigrams", bigrams.entries.joinToString("\u001E") { it.key + "\u001D" + it.value })
            .apply()
    }

    private fun scheduleSaveWords() {
        mainH.removeCallbacks(saveWordsRun)
        mainH.postDelayed(saveWordsRun, 4000)
    }

    private fun rebuildBigIdx() {
        bigIdx.clear()
        for ((k, n) in bigrams) {
            val parts = k.split("\u001F")
            if (parts.size == 2) bigIdx.getOrPut(parts[0]) { HashMap() }[parts[1]] = n
        }
    }

    private fun loadWords() {
        bigrams.clear()
        val bs = prefs.getString("bigrams", "") ?: ""
        for (e in bs.split("\u001E")) {
            val parts = e.split("\u001D")
            if (parts.size == 2) parts[1].toIntOrNull()?.let { bigrams[parts[0]] = it }
        }
        learned.clear()
        val s = prefs.getString("words", "") ?: ""
        for (e in s.split("\u001E")) {
            val parts = e.split("\u001F")
            if (parts.size == 2) parts[1].toIntOrNull()?.let { learned[parts[0]] = it }
        }
        rebuildBigIdx()
    }

    private fun isArabic(s: String) = Regex("[\\u0600-\\u06FF]").containsMatchIn(s)

    // وضع خاص: كلمة مرور، أو الوضع الخفي مفعّل، أو التطبيق طلب عدم التعلّم (مثل التبويب الخفي في المتصفح)
    private fun isPrivate(): Boolean {
        if (incognito || isPassword()) return true
        val o = currentInputEditorInfo?.imeOptions ?: return false
        return (o and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0
    }

    private fun isTextField(): Boolean =
        ((currentInputEditorInfo?.inputType ?: 0) and InputType.TYPE_MASK_CLASS) == InputType.TYPE_CLASS_TEXT

    // حقول الأرقام والهاتف والتاريخ لا تقبل الأرقام الهندية (١٢٣) في أغلب التطبيقات
    private fun isNumField(): Boolean {
        val cls = (currentInputEditorInfo?.inputType ?: 0) and InputType.TYPE_MASK_CLASS
        return cls == InputType.TYPE_CLASS_NUMBER || cls == InputType.TYPE_CLASS_PHONE ||
            cls == InputType.TYPE_CLASS_DATETIME
    }

    private fun isPhoneField(): Boolean =
        ((currentInputEditorInfo?.inputType ?: 0) and InputType.TYPE_MASK_CLASS) == InputType.TYPE_CLASS_PHONE

    private fun isPassword(): Boolean {
        val t = currentInputEditorInfo?.inputType ?: return false
        val cls = t and InputType.TYPE_MASK_CLASS
        val v = t and InputType.TYPE_MASK_VARIATION
        if (cls == InputType.TYPE_CLASS_TEXT) {
            return v == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                v == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                v == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
        }
        return cls == InputType.TYPE_CLASS_NUMBER && v == InputType.TYPE_NUMBER_VARIATION_PASSWORD
    }
    // ================= الحروف =================

    private fun isDigitAlt(s: String) = s.length == 1 && s[0].isDigit()

    private fun numRowView(digitsStr: String = "1234567890"): LinearLayout {
        val row = newRow((rowPx() * 0.82f).toInt())
        val ds = digitsStr
        for (dChar in ds) {
            val d = dChar.toString()
            row.addView(Key(d, ts = 0.052f) { type(d) }, lp(1f))
        }
        return row
    }

    private fun buildArabic() {
        if (numRowAr) content.addView(numRowView(arDigits))
        arRows.forEachIndexed { i, chars ->
            appendLetterRowTail(arabicLetterRow(chars.toList()), i, 1.5f)
        }
        content.addView(lettersBottom())
    }

    private fun arabicLetterRow(chars: List<Char>): LinearLayout = newRow().apply {
        for (ch in chars) {
            var alts = arAlts[ch] ?: emptyList()
            if (numRowAr) alts = alts.filter { !isDigitAlt(it) }
            val s = ch.toString()
            val k = Key(s, cal = 1, hint = alts.firstOrNull(), alts = alts) { type(s) }
            if (ch == 'ر') k.onLong = { switchToGboard() }
            addView(k, lp(1f))
        }
    }

    // ضغط مطوّل على «ر»: التحويل إلى كيبورد قوقل (Gboard)
    private fun switchToGboard() {
        val imm = getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
        val gb = try {
            imm.enabledInputMethodList.firstOrNull { it.packageName == "com.google.android.inputmethod.latin" }
        } catch (e: Throwable) { null }
        if (gb == null) {
            showStatus("فعّل كيبورد قوقل أولًا")
            imm.showInputMethodPicker()
            return
        }
        val token = try { window?.window?.attributes?.token } catch (e: Throwable) { null }
        val ok = try {
            if (token != null) { imm.setInputMethod(token, gb.id); true } else false
        } catch (e: Throwable) { false }
        if (!ok) imm.showInputMethodPicker()
    }

    private fun englishLetterRow(rowIndex: Int, chars: List<Char>, digits: String): LinearLayout = newRow().apply {
        if (rowIndex == 1) addView(View(this@MyKeyboardService), lp(0.46f))
        if (rowIndex == 2) {
            addView(Key(kind = kRound, icon = if (shift > 0) icShiftOn else icShift, active = shift == 2) {
                shift = if (shift == 0) 1 else 0
                render()
            }.also { k -> k.onLong = { shift = 2; render() } }, lp(1.4f))
        }
        chars.forEachIndexed { j, ch ->
            val s = if (shift > 0) ch.uppercaseChar().toString() else ch.toString()
            val alts: List<String> = if (rowIndex == 0 && !numRow) listOf(digits[j].toString()) else emptyList()
            addView(Key(s, cal = 2, hint = alts.firstOrNull(), alts = alts) {
                type(s)
                if (shift == 1) { shift = 0; render() }
            }, lp(1f))
        }
        if (rowIndex == 1) addView(View(this@MyKeyboardService), lp(0.46f))
    }

    private fun appendLetterRowTail(row: LinearLayout, rowIndex: Int, backspaceWeight: Float) {
        if (rowIndex == 2) row.addView(backspace(), lp(backspaceWeight))
        content.addView(row)
    }

    private fun buildEnglish() {
        if (numRow) content.addView(numRowView())
        val digits = "1234567890"
        val rows = enRows
        rows.forEachIndexed { i, chars ->
            appendLetterRowTail(englishLetterRow(i, chars.toList(), digits), i, 1.4f)
        }
        content.addView(lettersBottom())
    }

    // زر الحذف: ضغطة تحذف حرفًا، والسحب عليه يمينًا أو يسارًا يحذف كلمة كاملة مع كل خطوة
    private fun backspace() = Key(kind = kRound, icon = icBack, repeat = true) { deleteChar() }
        .also { k -> k.dragPx = 30f; k.dragStep = { n -> repeat(abs(n)) { deleteWord() } } }

    private fun deleteWord() {
        if (aiActive()) { aiDeleteWord(); return }
        if (translating) { trDeleteWord(); return }
        if (gifSearch || emoSearch) { deleteChar(); return }
        val ic = currentInputConnection ?: return
        swipeAlts = emptyList()
        lastCorr = null
        val sel = ic.getSelectedText(0)
        if (!sel.isNullOrEmpty()) { ic.commitText("", 1); return }
        val before = ic.getTextBeforeCursor(80, 0)?.toString() ?: return
        if (before.isEmpty()) return
        var i = before.length
        while (i > 0 && before[i - 1].isWhitespace()) i--
        while (i > 0 && !before[i - 1].isWhitespace()) i--
        val n = before.length - i
        if (n > 0) ic.deleteSurroundingText(n, 0)
    }

    private fun enterKey() = Key(kind = kEnter, icon = enterIcon()) { pressEnter() }

    private fun enterIcon(): Int {
        if (translating || aiActive()) return icCheck
        val o = currentInputEditorInfo?.imeOptions ?: 0
        if ((o and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0) return icEnter
        return when (o and EditorInfo.IME_MASK_ACTION) {
            EditorInfo.IME_ACTION_SEARCH -> icSearch
            EditorInfo.IME_ACTION_DONE -> icCheck
            else -> icEnter
        }
    }

    // الصف السفلي بنفس المسافات المقيسة من لوحة المرجع (الأوزان بوحدة قريبة من البكسل عند عرض 1080)
    private fun bottomRow(k1: Key, k2: Key, k3: Key, space: Key, k5: Key): LinearLayout {
        val row = newRow()
        row.addView(k1, lp(115f))
        row.addView(View(this), lp(2.8f))
        row.addView(k2, lp(115f))
        row.addView(View(this), lp(2.8f))
        row.addView(k3, lp(116f))
        row.addView(View(this), lp(6.8f))
        row.addView(space, lp(383f))
        row.addView(View(this), lp(6.8f))
        row.addView(k5, lp(116f))
        row.addView(View(this), lp(16.8f))
        row.addView(if (mode == Mode.SYM1 || mode == Mode.SYM2) Key(kind = kEnter, icon = icReturn) { go(Mode.LETTERS) } else enterKey(), lp(179f))
        row.addView(View(this), lp(11f))
        return row
    }

    private fun lettersBottom(): LinearLayout {
        val k1 = Key(if (isAr) "؟!" else "?!", kind = kFn, ts = 0.038f) { go(Mode.SYM1) }
        val k2 = Key("123", kind = kFn, ts = 0.040f, hint = if (isTv) null else if (isAr) "✎☺" else "☺", hintCenter = true) {
            go(Mode.NUMPAD)
        }.also { k -> k.onLong = { go(Mode.EMOJI) } }
        val k3 = if (isAr) {
            Key("،", kind = kPill, ts = 0.050f, hint = "_", hintCenter = true, alts = listOf("_")) { type("،") }
        } else {
            Key(",", kind = kPill, ts = 0.050f) { type(",") }
        }
        // التلفاز: لا ميكروفون على المسافة (الإملاء الصوتي بالضغط المطوّل غير متاح بالريموت)
        val sp = Key(kind = kPill, icon = if (isTv) icSpace else icMic,
            hint = if (isTv) null else if (isAr) "ع" else "En") { type(" ") }
            .also { k -> k.onLong = { voice() }; k.dragStep = { n -> moveCursor(n, 0) } }
        val k5 = if (isAr) {
            Key(".", kind = kPill, ts = 0.050f, hintLeft = "؟", hint = "ً",
                alts = listOf("؟")) { type(".") }
        } else {
            Key(".", kind = kPill, ts = 0.050f, hint = "?!", alts = listOf("?")) { type(".") }
        }
        return bottomRow(k1, k2, k3, sp, k5)
    }

    // ================= الأرقام العمودية =================

    private fun buildNumpad() {
        val total = rowPx() * 4
        val box = newRow(total)

        val left = vCol()
        val ops = if (isPhoneField()) listOf("+", "*", "#", ",") else listOf(if (isAr) "٪" else "%", "_", "#", "@")
        for (s in ops) {
            left.addView(Key(s, kind = kLine, ts = 0.038f) { type(s) }, lpV(1f))
        }
        box.addView(left, lp(0.78f))

        box.addView(numpadMidCol(), lp(3f))

        box.addView(numpadRightCol(), lp(0.78f))

        content.addView(box)
    }

    private fun numpadMidCol(): LinearLayout = vCol().apply {
        for (r in listOf("123", "456", "789")) {
            val line = numpadHRow()
            for (d in r) line.addView(digitKey(d), lp(1f))
            addView(line, lpV(1f))
        }
        val last = numpadHRow()
        last.addView(Key(kind = kRound, icon = icReturn) { go(Mode.LETTERS) }, lp(1f))
        last.addView(digitKey('0'), lp(1f))
        last.addView(Key(if (isAr) "؟!" else "?!", kind = kFn, ts = 0.044f) { go(Mode.SYM1) }, lp(1f))
        addView(last, lpV(1f))
    }

    private fun numpadHRow(): LinearLayout =
        LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }

    private fun numpadRightCol(): LinearLayout = vCol().apply {
        addView(backspace(), lpV(1f))
        if (isNumField()) {
            addView(View(this@MyKeyboardService), lpV(1f))
        } else {
            addView(Key(if (numAr) "1234" else "١٢٣٤", kind = kFn, ts = 0.040f) {
                numAr = !numAr
                prefs.edit().putBoolean("numAr", numAr).apply()
                render()
            }, lpV(1f))
        }
        addView(Key(kind = kRound, icon = icSpace) { type(" ") }, lpV(1f))
        addView(Key(kind = kEnter, icon = icReturn) { go(Mode.LETTERS) }, lpV(1f))
    }

    private fun digitKey(d: Char): Key {
        if (isNumField()) return Key(d.toString(), cal = 3) { type(d.toString()) }
        val s = if (numAr) arDigits[d - '0'].toString() else d.toString()
        val other = if (numAr) d.toString() else arDigits[d - '0'].toString()
        // الضغط المطول على أرقام عربية يُظهر الرقم الإنجليزي (والعكس)
        return Key(s, cal = 3, hint = other, alts = listOf(other)) { type(s) }
    }

    // ================= الرموز =================

    private fun symActionRow(toggleLabel: String, toggleTs: Float, onToggle: () -> Unit, items: List<String>, itemTs: Float) {
        val r4 = newRow(symRowPx())
        r4.addView(Key(toggleLabel, kind = kFn, ts = toggleTs, onTap = onToggle), lp(1.25f))
        for (s in items) r4.addView(Key(s, ts = itemTs) { type(s) }, lp(1f))
        r4.addView(backspace(), lp(1.25f))
        addSymRow(r4)
    }

    private fun buildSym1() {
        symRow(listOf("۞", "الله", "ريال", "♔", "♡", "≈", "•", if (isAr) "٪" else "%", "«", "»"))
        symRow(listOf("@", "#", "$", "_", "&", "-", "+", "(", ")", "/"))
        symActionRow(
            toggleLabel = ">\\=",
            toggleTs = 0.038f,
            onToggle = { go(Mode.SYM2) },
            items = listOf("*", "\"", "'", ":", if (isAr) "؛" else ";", "!", if (isAr) "؟" else "?"),
            itemTs = 0.048f
        )
        content.addView(symBottom(
            symBottomKey(if (isAr) "،" else ",", ts = 0.048f, kind = kPill),
            symBottomKey(if (isAr) "؟" else "?", ts = 0.048f, kind = kPill) // استبدال "." بـ "؟"
        ))
    }

    private fun buildSym2() {
        symRow(listOf("£", "€", "ج.م", "`", "√", "π", "÷", "=", "|"))  // تمت إزالة "×"
        symTabRow(listOf("^", "°", "{", "}", "[", "]", "<", ">", "\\"))
        symActionRow(
            toggleLabel = if (isAr) "؟١٢٣" else "?123",
            toggleTs = 0.036f,
            onToggle = { go(Mode.SYM1) },
            items = listOf("Δ", "©", "®", "™", "✓", "§", "¶"),
            itemTs = 0.046f
        )
        content.addView(symBottom(
            symBottomKey("«", ts = 0.046f),
            symBottomKey("»", ts = 0.046f)
        ))
    }

    private fun symBottomKey(label: String, ts: Float = 0.048f, kind: Int = 0): Key =
        if (kind != 0) Key(label, kind = kind, ts = ts) { type(label) }
        else Key(label, ts = ts) { type(label) }

    private fun symTabRow(items: List<String>, itemTs: Float = 0.046f) {
        val r3 = newRow(symRowPx())
        r3.addView(Key(kind = kRound, icon = icTab) { type("\t") }, lp(1f))
        for (s in items) r3.addView(Key(s, ts = itemTs) { type(s) }, lp(1f))
        addSymRow(r3)
    }

    // ثلاثة صفوف رموز تملأ ارتفاع أربعة صفوف (بعد حذف صف الأرقام)
    private fun symRowPx() = (rowPx() * 1.1f).toInt()
    private fun symGapPx() = (rowPx() * 4 - symRowPx() * 3) / 3

    private fun addSymRow(row: LinearLayout) {
        content.addView(View(this), LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, symGapPx()))
        content.addView(row)
    }

    private fun symRow(items: List<String>) {
        val row = newRow(symRowPx())
        for (s in items) row.addView(Key(s, ts = if (s.length > 1) 0.036f else 0.048f) { type(s) }, lp(1f))
        addSymRow(row)
    }

    private fun symBottom(a: Key, b: Key): LinearLayout =
        bottomRow(
            Key(if (isAr) "ابج" else "ABC", kind = kFn, ts = 0.040f) { go(Mode.LETTERS) },
            Key("123", kind = kFn, ts = 0.046f) { go(Mode.NUMPAD) },
            a,
            Key(kind = kPill, icon = icSpace) { type(" ") },
            b
        )
    // ================= الإيموجي =================

    private fun emojiList(cat: Int): List<String> = when (cat) {
        0 -> recentEmojis
        1 -> emoActivity
        2 -> emoFlags
        3 -> emoObjects
        4 -> emoFood
        5 -> emoNature
        6 -> emoHearts
        7 -> emoSmileys
        else -> emoSymbols
    }

    private fun addRecentEmoji(e: String) {
        recentEmojis.remove(e)
        recentEmojis.add(0, e)
        while (recentEmojis.size > 32) recentEmojis.removeAt(recentEmojis.size - 1)
        saveList("recentEmojis", recentEmojis)
    }

    // مقاسات لوحة الإيموجي كما قيست من صورة المرجع (عرض 1080): تبويبات 110 + شبكة 600 (صف 141) + شريط أقسام 110
    private fun emoBarPx() = (base() * 0.1019f * scale).toInt()
    private fun emoGridPx() = lettersTotal() - emoBarPx()
    private fun emoRowPx() = (base() * 0.1306f * scale).toInt()

    // يدرج نصًا مباشرة في الحقل (أو في خانة الترجمة إن كانت مفتوحة) دون المرور بمنطق الكتابة
    private fun commitRaw(t: String) {
        if (translating) {
            trInsert(t)
        } else if (aiActive()) {
            aiType(t)
        } else {
            currentInputConnection?.commitText(t, 1)
        }
    }

    private fun pickEmoji(e: String) {
        commitRaw(e)
        addRecentEmoji(e)
    }

    // التبويبات العلوية: وجوه | وجوه نصية | بطاقات تهنئة | تركيبات | بطاقات ترحيب (من اليمين لليسار)
    private fun emojiTabs(): LinearLayout {
        val bar = newRow(emoBarPx())
        bar.setBackgroundColor(cCatBar)
        for (i in 4 downTo 0) {
            bar.addView(Key(kind = kEmoTab, icon = icTabEmo + i, active = emojiTab == i) {
                if (emojiTab != i) {
                    emojiTab = i
                    render()
                }
            }, lp(1f))
        }
        return bar
    }

    private fun cardGrid(items: List<String>, cols: Int, rowH: Int, ts: Float, card: Boolean, grid: LinearLayout) {
        items.chunked(cols).forEach { chunk ->
            val line = newRow(rowH)
            chunk.forEach { t ->
                line.addView(
                    Key(t, kind = if (card) kCard else kPlain, ts = ts, cal = if (card) 0 else 5) { commitRaw(t) },
                    lp(1f)
                )
            }
            repeat(cols - chunk.size) { line.addView(View(this), lp(1f)) }
            grid.addView(line)
        }
    }

    private fun buildEmoji() {
        emojiTab = 0
        if (emojiCat == 0 && recentEmojis.isEmpty()) emojiCat = 7
        val cell = emoRowPx()
        val grid = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
        }
        when (emojiTab) {
            0 -> populateEmojiGrid(grid, cell)
            1 -> cardGrid(kaomoji, 2, (cell * 0.78f).toInt(), 0.046f, false, grid)
            2 -> cardGrid(greetCards, 2, (cell * 0.82f).toInt(), 0.042f, true, grid)
            3 -> cardGrid(comboCards, 3, cell, 0.062f, false, grid)
            else -> cardGrid(helloCards, 2, (cell * 0.82f).toInt(), 0.046f, true, grid)
        }
        content.addView(emojiScrollView(grid))
        content.addView(emojiCatBar())
    }

    private fun populateEmojiGrid(grid: LinearLayout, cellPx: Int) {
        emojiList(emojiCat).chunked(8).forEach { chunk ->
            grid.addView(emojiGridRow(chunk, cellPx))
        }
    }

    private fun emojiGridRow(chunk: List<String>, cellPx: Int): LinearLayout = newRow(cellPx).apply {
        chunk.forEach { e ->
            addView(Key(e, kind = kPlain, ts = 0.062f, cal = 5) { pickEmoji(e) }, lp(1f))
        }
        repeat(8 - chunk.size) { addView(View(this@MyKeyboardService), lp(1f)) }
    }

    private fun emojiScrollView(grid: LinearLayout): ScrollView = ScrollView(this).apply {
        setBackgroundColor(cEmoBg)
        isVerticalScrollBarEnabled = false
        overScrollMode = View.OVER_SCROLL_NEVER
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, emoGridPx())
        addView(grid)
    }

    private fun openEmojiSearch() {
        emoSearch = true
        emoBuf.setLength(0)
        mode = Mode.LETTERS
        render()
    }

    private fun closeEmojiSearch() {
        emoSearch = false
        emoBuf.setLength(0)
        render()
    }

    // شريط الأقسام السفلي: [تبديل اقتراح الإيموجي][الترس] | شريط تمرير بعشرة أقسام | [حذف][لوحة الحروف]
    private fun emojiCatBar(): LinearLayout {
        val b = base()
        val bar = newRow(emoBarPx())
        bar.setBackgroundColor(cCatBar)
        val itemW = (b * 88f / 1080f).toInt()
        val stripW = itemW * 10
        val lineW = max(1, (b * 0.0019f).toInt())

        bar.addView(Key(kind = kCat, icon = if (emojiSugOn) icEmoOn else icEmoOff) {
            val on = !emojiSugOn
            prefs.edit().putBoolean("emojiSugOn", on).apply()
            showStatus(if (on) "تم تشغيل اقتراح الإيموجي" else "تم إيقاف اقتراح الإيموجي")
            render()
        }, lp(110f))
        bar.addView(Key(kind = kCat, icon = icGear) { openSettings() }, lp(110f))
        bar.addView(View(this).apply { setBackgroundColor(KeyboardTheme.shade(cCatBar, 0.93f)) },
            LinearLayout.LayoutParams(lineW, LinearLayout.LayoutParams.MATCH_PARENT))

        val sv = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            layoutDirection = View.LAYOUT_DIRECTION_LTR
        }
        val strip = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
        }
        val items = listOf(
            1 to icBall, 2 to icFlag, 3 to icBulb, 4 to icBurger, 5 to icFlower,
            6 to icHeart, 7 to icFace, 8 to icSparkFace, 0 to icClockFill, -1 to icMagnify
        )
        for ((id, icn) in items) {
            strip.addView(Key(kind = kCat, icon = icn, active = id == emojiCat && emojiTab == 0 && id >= 0) {
                when {
                    id < 0 -> openEmojiSearch()
                    id == 0 && recentEmojis.isEmpty() -> showStatus("لا توجد رموز حديثة بعد")
                    else -> {
                        emojiTab = 0
                        emojiCat = id
                        render()
                    }
                }
            }, LinearLayout.LayoutParams(itemW, LinearLayout.LayoutParams.MATCH_PARENT))
        }
        sv.addView(strip, FrameLayout.LayoutParams(stripW, FrameLayout.LayoutParams.MATCH_PARENT))
        sv.setOnScrollChangeListener { _, x, _, _, _ -> emojiScrollX = x }
        bar.addView(sv, lp(660f - 2f * lineW * 1080f / b))
        sv.post {
            val maxX = max(0, stripW - sv.width)
            val want = if (emojiScrollX >= 0) emojiScrollX else {
                val idx = items.indexOfFirst { it.first == emojiCat }.coerceAtLeast(0)
                idx * itemW + itemW / 2 - sv.width / 2
            }
            sv.scrollTo(want.coerceIn(0, maxX), 0)
        }

        bar.addView(View(this).apply { setBackgroundColor(KeyboardTheme.shade(cCatBar, 0.93f)) },
            LinearLayout.LayoutParams(lineW, LinearLayout.LayoutParams.MATCH_PARENT))
        bar.addView(Key(kind = kCat, icon = icBackFill, repeat = true) { deleteChar() }, lp(100f))
        bar.addView(Key(kind = kCat, icon = icKeyboard) { go(Mode.LETTERS) }, lp(100f))
        return bar
    }

    // ================= البحث عن رمز =================

    private fun emojiResults(q: String): List<String> {
        val s = q.trim().lowercase(Locale.ROOT)
        if (s.isEmpty()) {
            val base = if (recentEmojis.isNotEmpty()) recentEmojis.take(20) else emptyList()
            return base.ifEmpty { listOf("😂", "❤️", "👍", "🙏", "😍", "🔥", "😢", "🎉", "😊", "🌹") }
        }
        val out = LinkedHashSet<String>()
        for ((k, v) in emoKw) {
            if (k.startsWith(s) || s.startsWith(k) || (s.length >= 2 && k.contains(s))) {
                out.addAll(v.split(" ").filter { it.isNotEmpty() })
            }
        }
        for (e in recentEmojis) if (out.size < 6) out.add(e)
        return out.toList().take(40)
    }

    private fun emojiSearchBar(): LinearLayout {
        val bar = barBase()
        bar.addView(Key(kind = kBar, icon = icMagnify) { }, lp(0.8f))
        val q = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_PX, fs(0.042f))
            gravity = Gravity.CENTER
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.START
            val sb = SpannableStringBuilder()
            if (emoBuf.isEmpty()) {
                sb.append("ابحث عن رمز")
                sb.setSpan(ForegroundColorSpan(cHint), 0, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            } else {
                sb.append(emoBuf.toString())
                sb.setSpan(ForegroundColorSpan(cText), 0, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            text = sb
        }
        bar.addView(q, lp(2.3f))
        val sv = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            layoutDirection = View.LAYOUT_DIRECTION_LTR
        }
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
        }
        for (e in emojiResults(emoBuf.toString())) {
            row.addView(Key(e, kind = kPlain, ts = 0.058f, cal = 5) {
                pickEmoji(e)
                closeEmojiSearch()
            }, LinearLayout.LayoutParams((barPx() * 0.95f).toInt(), LinearLayout.LayoutParams.MATCH_PARENT))
        }
        sv.addView(row, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.MATCH_PARENT))
        bar.addView(sv, lp(4.6f))
        bar.addView(Key(kind = kBar, icon = icCloseFill) { closeEmojiSearch() }, lp(0.9f))
        return bar
    }

    // ================= الحافظة =================

    private fun appendClipShotsSection(list: LinearLayout, shots: List<String>, itemH: Int, b: Float) {
        val stripH = (itemH * 1.7f).toInt()
        val hs = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val strip = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(4), dp(4), dp(4), dp(4))
        }
        for (item in shots) {
            val bm = thumb(item, stripH)
            val w = if (bm != null && bm.height > 0) (stripH - dp(8)) * bm.width / bm.height else stripH / 2
            strip.addView(ImageView(this).apply {
                setImageBitmap(bm)
                scaleType = ImageView.ScaleType.FIT_CENTER
                setOnClickListener { pasteImage(item) }
                setOnLongClickListener { v -> itemMenu(v, item); true }
            }, LinearLayout.LayoutParams(max(dp(30), w), stripH - dp(8)).apply { setMargins(dp(4), 0, dp(4), 0) })
        }
        hs.addView(strip, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, stripH))
        list.addView(hs, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, stripH))
        list.addView(View(this).apply { setBackgroundColor(cRowLine) },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, max(1, (b * 0.0009f).toInt())))
    }

    private fun clipImageView(text: String, itemH: Int): ImageView = ImageView(this).apply {
        setImageBitmap(thumb(text, itemH))
        scaleType = ImageView.ScaleType.FIT_CENTER
        adjustViewBounds = false
        setPadding(0, dp(3), 0, dp(3))
        setOnClickListener { pasteImage(text) }
    }

    private fun clipTextView(text: String, textPx: Float): TextView = TextView(this).apply {
        this.text = text.replace('\n', ' ')
        typeface = tf
        setTextColor(Color.WHITE)
        setTextSize(TypedValue.COMPLEX_UNIT_PX, textPx)
        gravity = Gravity.CENTER
        maxLines = 1
        includeFontPadding = false
        ellipsize = TextUtils.TruncateAt.MIDDLE
        setOnClickListener { insertText(text) }
        setOnLongClickListener { editClip(text); true }
        var x0 = 0f
        var y0 = 0f
        var swiping = false
        setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> { x0 = e.rawX; y0 = e.rawY; swiping = false; false }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - x0
                    val dy = e.rawY - y0
                    if (!swiping && dx < -dp(14) && abs(dx) > abs(dy) * 1.5f) {
                        swiping = true
                        v.parent?.requestDisallowInterceptTouchEvent(true)
                        v.cancelLongPress()
                    }
                    if (swiping) { v.translationX = min(0f, dx); v.alpha = 1f - min(0.7f, abs(dx) / 400f); true } else false
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (swiping) {
                        val dx = e.rawX - x0
                        v.translationX = 0f
                        v.alpha = 1f
                        swiping = false
                        if (e.actionMasked == MotionEvent.ACTION_UP && dx < -dp(80)) deleteClipWithUndo(text)
                        true
                    } else false
                }
                else -> false
            }
        }
    }

    private fun clipEmptyView(): TextView = TextView(this).apply {
        text = if (clipTab == 0) "ما تنسخه يظهر هنا" else "اضغط + لإضافة جملة من خانة الكتابة"
        setTextColor(cHint)
        setTextSize(TypedValue.COMPLEX_UNIT_PX, fs(0.036f))
        gravity = Gravity.CENTER
        setPadding(0, dp(40), 0, 0)
    }

    private fun clipTabsH() = barPx() + (base() * 0.0079f).toInt()
    private fun clipTealH() = (base() * 0.1019f * scale).toInt()
    private fun clipRowH() = (base() * 0.1120f * scale + 0.5f).toInt()

    private fun buildClip() {
        val b = base()
        // لا تظهر الأشرطة إلا عند وجود منسوخ (تبويب الحافظة فقط)
        val hideBars = clipTab == 0 && clips.isEmpty() && !isTv
        val tabsH = if (hideBars) 0 else clipTabsH()
        if (!hideBars) toolbarBox.addView(clipTabsBar(b, tabsH))

        val tealH = if (hideBars) 0 else clipTealH()
        val itemH = clipRowH()
        val listH = lettersTotal() - (b * KeyboardTheme.PAD_TOP).toInt() - tabsH - tealH
        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
        }
        val shots = clips.filter { it.startsWith("img:") }
        if (clipTab == 0 && shots.isNotEmpty()) {
            appendClipShotsSection(list, shots, itemH, b)
        }
        val items: List<Pair<String, Boolean>> = when (clipTab) {
            0 -> clipItems().filter { !it.first.startsWith("img:") }
            1 -> phrases.map { it to false }
            2 -> decorated.map { it to false }
            else -> love.map { it to false }
        }
        if (items.isEmpty()) list.addView(clipEmptyView())
        val textPx = calSize(6)
        val lineH = max(1, (b * 0.0009f).toInt())
        for ((text, recent) in items) {
            list.addView(clipItemRow(text, recent, itemH, textPx, b))
            list.addView(View(this).apply { setBackgroundColor(cRowLine) },
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, lineH))
            if (!isTv) list.addView(View(this), LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, (b * 0.013f).toInt()))
        }
        content.addView(ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, listH)
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            addView(list)
        })
        if (!hideBars) content.addView(clipBottomBar(tealH, b))
    }

    private fun clipTabsBar(b: Float, tabsH: Int): LinearLayout {
        val names = listOf("الحافظة", "الجمل المستخدمة", "جّمَلَ مَزِخرفُةّ 🔥", "حب")
        // أوزان التبويبات (بكسل عند 1080) من الأسطر المقيسة: حب | زخرفة | الجمل | الحافظة
        val weights = listOf(198f, 364f, 308f, 210f)
        clipTab = 0
        val gapB = (b * 0.0079f).toInt()
        val inset = (b * 0.0046f).toInt()
        val tabs = newRow(tabsH)
        tabs.background = if (Pal.glass) GlassBar(inset, gapB) else InsetDrawable(pillDrawable(), inset, 0, inset, gapB)
        val tsz = labelPx() / b
        for (i in 0 downTo 0) {
            val cell = FrameLayout(this)
            cell.addView(Key(names[i], kind = kTab, ts = tsz, active = clipTab == i) {
                clipTab = i
                render()
            }, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, tabsH - gapB))
            if (clipTab == i) {
                cell.addView(View(this).apply { setBackgroundColor(cAccent) },
                    FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, max(2, (b * 0.0046f).toInt()), Gravity.BOTTOM))
            }
            tabs.addView(cell, lp(1f))
        }
        return tabs
    }

    private fun clipItemRow(text: String, recent: Boolean, itemH: Int, textPx: Float, b: Float): LinearLayout {
        val isImg = text.startsWith("img:")
        val row = newRow(itemH)
        if (isTv) {
            // التلفاز: أزرار مباشرة (حذف وترجمة) بدل القائمة المنبثقة التي لا يصل إليها الريموت
            row.addView(Key(kind = kPlain, icon = icTrash) {
                clips.remove(text)
                pins.remove(text)
                dropClipFile(text)
                saveClips()
                render()
            }, lp(100f))
            if (isImg) row.addView(View(this), lp(100f))
            else row.addView(Key(kind = kPlain, icon = icTrans) { openTranslateWith(text) }, lp(100f))
        } else {
            row.addView(Key(kind = kPlain, icon = icDots, onTapV = { v -> itemMenu(v, text) }), lp(100f))
        }
        if (clipTab == 0) {
            val pinned = text in pins
            row.addView(Key(kind = kPlain, icon = if (pinned) icPin else icPinOff) {
                if (pinned) pins.remove(text) else pins.add(text)
                saveClips()
                render()
            }, lp(100f))
        } else {
            row.addView(View(this), lp(100f))
        }
        if (isImg) row.addView(clipImageView(text, itemH), lp(if (isTv) 724f else 824f))
        else row.addView(clipTextView(text, textPx), lp(if (isTv) 724f else 824f))
        if (recent && !isTv) row.addView(Key(kind = kPlain, icon = icClock) {}, lp(56f))
        else row.addView(View(this), lp(56f))
        return row
    }

    private fun clipBottomBar(tealH: Int, b: Float): LinearLayout {
        // الشريط الفيروزي السفلي: مواضع الأيقونات من الصورة (68، 207، 345، 484، ... 998)
        val bottom = newRow(tealH).apply { setBackgroundColor(cTeal) }
        bottom.addView(Key(kind = kPlain, icon = icTrash, tint = cTealIcon) { clearClips() }, lp(138.4f))
        if (isTv) bottom.addView(View(this), lp(138.4f))
        else bottom.addView(Key(kind = kPlain, icon = icGear, tint = cTealIcon, iu = 0.9f) { openSettings() }, lp(138.4f))
        bottom.addView(Key(kind = kPlain, icon = if (clipLock) icLock else icUnlock, tint = cTealIcon) {
            clipLock = !clipLock
            prefs.edit().putBoolean("clipLock", clipLock).apply()
            showStatus(if (clipLock) "تم إيقاف حفظ ما تنسخه" else "تم تشغيل حفظ ما تنسخه")
            render()
        }, lp(138.4f))
        bottom.addView(View(this), lp(499.8f))
        bottom.addView(Key(kind = kPlain, icon = icKeyboard, tint = cTealIcon) { go(Mode.LETTERS) }, lp(165f))
        return bottom
    }

    private fun clipItems(): List<Pair<String, Boolean>> {
        // الصور فوق، ثم أحدث منسوخ نصي، ثم المثبّتات، ثم المنسوخات الأقدم
        val out = mutableListOf<Pair<String, Boolean>>()
        val free = clips.filter { it !in pins }
        val newest = free.firstOrNull { !it.startsWith("img:") }
        if (newest != null) out.add(newest to true)
        for (c in clips) if (c in pins) out.add(c to false)
        for (c in free) if (c != newest) out.add(c to false)
        return out
    }

    private fun itemMenu(anchor: View, text: String) {
        if (text.startsWith("img:")) {
            showMenu(anchor, listOf(
                "لصق" to { pasteImage(text) },
                "حذف" to {
                    clips.remove(text)
                    pins.remove(text)
                    dropClipFile(text)
                    saveClips()
                    render()
                }
            ))
            return
        }
        val items = mutableListOf<Pair<String, () -> Unit>>()
        items.add("لصق" to { insertText(text) })
        items.add("نسخ" to {
            ownClip = SystemClock.uptimeMillis()
            cm.setPrimaryClip(ClipData.newPlainText("text", text))
            showStatus("تم النسخ ✓")
        })
        if (Regex("https?://\\S+").matches(text.trim())) items.add("فتح الرابط" to {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(text.trim())).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (e: Throwable) { showStatus("تعذّر فتح الرابط") }
        })
        // تمت إزالة زر "ترجمة" من القائمة المنبثقة للحافظة
        if (clipTab == 1) items.add("حذف" to {
            phrases.remove(text)
            saveList("phrases", phrases)
            render()
        })
        if (clipTab == 2) items.add("حفظ في الجمل المستخدمة" to {
            if (text !in phrases) phrases.add(0, text)
            saveList("phrases", phrases)
            showStatus("تم الحفظ ✓")
        })
        showMenu(anchor, items)
    }

    // ضغط مطوّل على منسوخ نصي: نافذة تعديل، «حفظ» يعيد النص معدّلًا إلى نفس مكانه في الحافظة
    private fun editClip(text: String) {
        if (text.startsWith("img:")) return
        val input = android.widget.EditText(this).apply {
            setText(text)
            setSelection(text.length)
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            minLines = 3
            gravity = Gravity.TOP or Gravity.START
            setPadding(dp(16), dp(12), dp(16), dp(12))
        }
        val dlg = android.app.AlertDialog.Builder(this)
            .setTitle("تعديل المنسوخ")
            .setView(input)
            .setPositiveButton("حفظ") { _, _ ->
                val nw = input.text.toString()
                if (nw.isNotBlank() && nw != text) {
                    val i = clips.indexOf(text)
                    if (i >= 0) clips[i] = nw
                    if (text in pins) { pins.remove(text); pins.add(nw) }
                    saveClips()
                    showStatus("تم حفظ التعديل ✓")
                }
                render()
            }
            .setNegativeButton("إلغاء", null)
            .create()
        dlg.window?.let { w ->
            w.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.rgb(28, 28, 34)))
            try {
                w.attributes.token = window?.window?.attributes?.token
                w.setType(android.view.WindowManager.LayoutParams.TYPE_INPUT_METHOD_DIALOG)
            } catch (e: Throwable) {}
        }
        dlg.show()
        input.requestFocus()
    }

    private fun deleteClipWithUndo(text: String) {
        if (clipTab > 1) return
        val wasPinned = text in pins
        val idx = clips.indexOf(text)
        val phr = clipTab == 1
        if (phr) phrases.remove(text) else {
            clips.remove(text)
            pins.remove(text)
        }
        if (phr) saveList("phrases", phrases) else saveClips()
        render()
        undoBar(text) {
            if (phr) { phrases.add(0, text); saveList("phrases", phrases) }
            else {
                clips.add(idx.coerceIn(0, clips.size), text)
                if (wasPinned) pins.add(text)
                saveClips()
            }
            render()
        }
        if (text.startsWith("img:")) mainH.postDelayed({ if (text !in clips) dropClipFile(text) }, 6000)
    }

    private fun undoBar(text: String, undo: () -> Unit) {
        showStatus("تم الحذف · اضغط هنا للتراجع ↩")
        undoAction = undo
        mainH.removeCallbacks(undoClear)
        mainH.postDelayed(undoClear, 3000)
    }
    private var undoAction: (() -> Unit)? = null
    private val undoClear = Runnable { undoAction = null }

    private fun clearClips() {
        if (clipTab != 0) { showStatus("المسح متاح في تبويب الحافظة"); return }
        val now = System.currentTimeMillis()
        if (now - trashArmed > 3000) {
            trashArmed = now
            showStatus("اضغط مرة أخرى لمسح المنسوخات غير المثبّتة")
            return
        }
        trashArmed = 0
        clips.filter { it !in pins }.forEach { dropClipFile(it) }
        clips.retainAll { it in pins }
        saveClips()
        render()
        showStatus("تم المسح ✓")
    }

    private fun addPhrase() {
        val ic = currentInputConnection
        val sel = ic?.getSelectedText(0)?.toString()
        val text = if (!sel.isNullOrEmpty()) sel else textAround().let { it.first + it.second }
        if (text.isBlank()) { showStatus("اكتب الجملة في خانة الكتابة ثم اضغط +"); return }
        phrases.remove(text)
        phrases.add(0, text)
        saveList("phrases", phrases)
        clipTab = 1
        render()
        showStatus("تمت إضافة الجملة ✓")
    }

    private fun clipText(): String {
        val clip = cm.primaryClip ?: return ""
        if (clip.itemCount == 0) return ""
        return clip.getItemAt(0).coerceToText(this)?.toString() ?: ""
    }

    private fun addClip(t: String) {
        if (t.isBlank() || clipLock || incognito) return
        // أكواد التحقق (4 إلى 8 أرقام) لا تُحفظ في سجل الحافظة حمايةً لحسابك
        if (Regex("\\d{4,8}").matches(t.trim())) return
        clips.remove(t)
        // الكلمة الجديدة تُضاف في أول القائمة (قبل المثبّتات)،
        // والكلمة التي تليها ستظهر تحت آخر مثبّت
        clips.add(0, t)
        var i = clips.size - 1
        while (clips.size > 40 && i >= 0) {
            if (clips[i] !in pins) dropClipFile(clips.removeAt(i))
            i--
        }
        saveClips()
        if (mode == Mode.CLIP && ::content.isInitialized) render()
    }

    private fun saveClips() {
        saveList("clips", clips)
        saveList("pins", pins.toList())
    }

    private fun saveList(key: String, list: List<String>) {
        prefs.edit().putString(key, list.joinToString("\u001F")).apply()
    }

    private fun loadList(key: String, into: MutableList<String>) {
        prefs.getString(key, "")?.split("\u001F")?.filter { it.isNotEmpty() }?.let { into.addAll(it) }
    }

    private fun insertText(t: String) {
        currentInputConnection?.commitText(t, 1)
    }

    // ================= الحاسبة =================

    private fun calcRowPx() = (base() * KeyboardTheme.CALC_PITCH * scale).toInt()
    private fun calcBottomPx() = (base() * 0.0059f).toInt() + dp(bottomPad)

    private fun buildCalc() {
        val calcRow = calcRowPx()
        val dispH = lettersTotal() - calcRow * 4 - calcBottomPx()
        val d = CalcDisplay()
        d.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dispH)
        toolbarBox.addView(d)
        calcDisplay = d
        updateCalcDisplay()
        val pad = listOf(
            listOf("7", "8", "9", "÷", "C"),
            listOf("4", "5", "6", "×", "⌫"),
            listOf("1", "2", "3", "-", "%"),
            listOf("00", "0", ".", "+", "=")
        )
        for (r in pad) {
            content.addView(calcPadRow(r, calcRow))
        }
    }

    private fun calcPadRow(rowKeys: List<String>, rowHeightPx: Int): LinearLayout = newRow(rowHeightPx).apply {
        for (k in rowKeys) {
            if (k == "⌫") {
                addView(Key(kind = kCalc, icon = icBackFill, repeat = true) { calcTap(k) }, lp(1f))
            } else {
                addView(Key(k, kind = kCalc, cal = 4) { calcTap(k) }, lp(1f))
            }
        }
    }

    // بعد «=» يبدأ الرقم التالي عملية جديدة، أما العملية الحسابية فتكمل على النتيجة
    private var calcFresh = false
    private var calcDivZero = false

    // آخر رقم يُكتب في نهاية التعبير (فارغ إن انتهى بعملية)
    private fun calcTail(): String {
        var i = calcExpr.length
        while (i > 0 && (calcExpr[i - 1].isDigit() || calcExpr[i - 1] == '.')) i--
        return calcExpr.substring(i)
    }

    private fun calcTap(k: String) {
        val ops = "+-×÷"
        when (k) {
            "C" -> {
                calcExpr = ""
                calcFresh = false
            }
            "⌫" -> {
                calcExpr = calcExpr.dropLast(1)
                calcFresh = false
            }
            "=" -> {
                val r = evaluate(calcClean())
                if (r == null) {
                    if (calcExpr.isNotEmpty()) showStatus(if (calcDivZero) "لا يمكن القسمة على صفر" else "العملية غير صحيحة")
                } else {
                    calcExpr = r
                    calcFresh = true
                }
            }
            else -> {
                val isOp = k.length == 1 && ops.indexOf(k[0]) >= 0
                if (calcFresh) {
                    calcFresh = false
                    if (!isOp && k != "%") calcExpr = ""
                }
                if (isOp) {
                    if (calcExpr.isEmpty()) {
                        if (k == "-") calcExpr = "-"
                    } else {
                        val last = calcExpr[calcExpr.length - 1]
                        if (ops.indexOf(last) < 0) {
                            calcExpr += k
                        } else if (k == "-" && (last == '×' || last == '÷')) {
                            calcExpr += k
                        } else {
                            var e = calcExpr
                            while (e.isNotEmpty() && ops.indexOf(e[e.length - 1]) >= 0) e = e.dropLast(1)
                            calcExpr = if (e.isEmpty()) (if (k == "-") "-" else "") else e + k
                        }
                    }
                } else if (k == "%") {
                    if (calcExpr.isNotEmpty() && (calcExpr.last().isDigit() || calcExpr.last() == '%')) calcExpr += k
                } else if (k == ".") {
                    val tail = calcTail()
                    if (tail.isEmpty()) calcExpr += "0." else if (!tail.contains('.')) calcExpr += "."
                } else if (k == "00") {
                    val tail = calcTail()
                    if (tail.isEmpty()) calcExpr += "0" else if (tail != "0") calcExpr += "00"
                } else {
                    val tail = calcTail()
                    if (tail == "0") calcExpr = calcExpr.dropLast(1) + k else calcExpr += k
                }
            }
        }
        updateCalcDisplay()
    }

    // التعبير بعد حذف عملية معلّقة في آخره (مثل 5+ تُحسب 5)
    private fun calcClean(): String = calcExpr.trimEnd('+', '-', '×', '÷')

    private fun calcInsert() {
        val result = evaluate(calcClean()) ?: calcExpr
        if (result.isNotEmpty()) {
            insertText(result)
            showStatus("تم إدراج $result")
        }
    }

    private fun updateCalcDisplay() {
        calcDisplay?.let {
            it.text = calcExpr
            it.invalidate()
        }
    }

    private fun evaluate(e: String): String? {
        calcDivZero = false
        return try {
            if (e.isEmpty()) null else formatNumber(Calc(e).parse())
        } catch (ex: Exception) {
            calcDivZero = ex is ArithmeticException
            null
        }
    }

    private fun formatNumber(d: Double): String =
        if (d == Math.floor(d) && !d.isInfinite() && abs(d) < 1e15)
            d.toLong().toString()
        else
            String.format(Locale.US, "%.8f", d).trimEnd('0').trimEnd('.')

    private class Calc(val s: String) {
        private var i = 0

        fun parse(): Double {
            val v = expr()
            if (i < s.length) throw IllegalArgumentException()
            return v
        }

        private fun expr(): Double {
            var v = term()
            while (i < s.length) {
                when (s[i]) {
                    '+' -> { i++; v += term() }
                    '-', '−' -> { i++; v -= term() }
                    else -> return v
                }
            }
            return v
        }

        private fun term(): Double {
            var v = factor()
            while (i < s.length) {
                when (s[i]) {
                    '×', '*' -> { i++; v *= factor() }
                    '÷', '/' -> {
                        i++
                        val d = factor()
                        if (d == 0.0) throw ArithmeticException()
                        v /= d
                    }
                    else -> return v
                }
            }
            return v
        }

        private fun factor(): Double {
            if (i >= s.length) throw IllegalArgumentException()
            if (s[i] == '-' || s[i] == '−') { i++; return -factor() }
            var v: Double
            if (s[i] == '(') {
                i++
                v = expr()
                if (i >= s.length || s[i] != ')') throw IllegalArgumentException()
                i++
            } else {
                val start = i
                while (i < s.length && (s[i].isDigit() || s[i] == '.')) i++
                if (start == i) throw IllegalArgumentException()
                v = s.substring(start, i).toDouble()
            }
            while (i < s.length && s[i] == '%') { v /= 100.0; i++ }
            return v
        }
    }

    // شاشة الحاسبة: حلقة داكنة حول مستطيل بزوايا كبيرة، وأيقونة لوحة المفاتيح فيروزية أعلى اليسار (قياسات صورة المرجع)
    private inner class CalcDisplay : View(this@MyKeyboardService) {
        var text = ""
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private val ro = RectF()
        private val rs = RectF()
        private val rfill = RectF()

        override fun onDraw(c: Canvas) {
            val u = width / 1080f
            val l = 4.5f * u
            val r = width - 4.5f * u
            val t = 9f * u
            val bt = height - 9.9f * u
            val ring = 8.5f * u
            val rad = 71f * u
            val shine = KeyboardTheme.mix(cBar, Color.WHITE, 0.045f)
            p.style = Paint.Style.FILL
            rs.set(l, t + 3.2f * u, r, bt + 3.2f * u)
            p.color = shine
            c.drawRoundRect(rs, rad, rad, p)
            ro.set(l, t, r, bt)
            p.color = cBarEdge
            c.drawRoundRect(ro, rad, rad, p)
            rfill.set(l + ring, t + ring, r - ring, bt - ring)
            p.color = seeThru(cBar, 0xD8)
            c.drawRoundRect(rfill, rad - ring, rad - ring, p)
            BarIcons.draw(c, "kb", 58f * u, 62f * u, u * 1.04f, cAccent, cBar)
            if (text.isNotEmpty()) {
                p.style = Paint.Style.FILL
                p.color = cText
                p.typeface = tf
                p.textAlign = Paint.Align.RIGHT
                p.textSize = base() * 0.085f
                val maxW = rfill.width() - 150f * u
                val w = p.measureText(text)
                if (w > maxW) p.textSize = p.textSize * maxW / w
                c.drawText(text, rfill.right - 44f * u, rfill.centerY() + 18f * u - (p.descent() + p.ascent()) / 2f, p)
                p.typeface = Typeface.DEFAULT
            }
        }

        override fun onTouchEvent(e: MotionEvent): Boolean {
            if (e.actionMasked == MotionEvent.ACTION_UP) {
                if (vibOn) performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                val u = width / 1080f
                if (e.x < 150f * u && e.y < 130f * u) go(Mode.LETTERS) else calcInsert()
            }
            return true
        }
    }

    // ================= الكتابة الصوتية =================

    private fun voice() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        if (Build.VERSION.SDK_INT >= 28) {
            for (imi in imm.enabledInputMethodList) {
                for (st in imm.getEnabledInputMethodSubtypeList(imi, true)) {
                    if (st.mode == "voice") {
                        switchInputMethod(imi.id, st)
                        return
                    }
                }
            }
        }
        showStatus("فعّل الكتابة الصوتية من Google في إعدادات لوحات المفاتيح")
    }

    // ================= أدوات الكتابة =================

    private fun textAround(): Pair<String, String> {
        val ic = currentInputConnection ?: return "" to ""
        val before = ic.getTextBeforeCursor(5000, 0)?.toString() ?: ""
        val after = ic.getTextAfterCursor(5000, 0)?.toString() ?: ""
        return before to after
    }

    private fun showStatus(msg: String, autoHide: Boolean = true) {
        status.removeCallbacks(hideStatus)
        status.text = msg
        status.visibility = View.VISIBLE
        if (autoHide) status.postDelayed(hideStatus, 2500)
    }

    // «جاري الترجمة…» تحت شريط الأدوات: لا يُعرض على التلفاز (الجوال يعرضه كما كان)
    private fun showWorking(msg: String) {
        // «جاري الترجمة…» لا يُعرض تحت الأدوات (تلفاز وجوال)
    }

    private fun sendKey(code: Int) {
        val ic = currentInputConnection ?: return
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
    }

    // اهتزاز وصوت عند الضغط حسب إعدادات «صوت لوحة المفاتيح»
    private fun feedback(v: View, space: Boolean = false) {
        if (vibOn) {
            v.performHapticFeedback(
                HapticFeedbackConstants.KEYBOARD_TAP,
                HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING
            )
        }
        if (soundOn) {
            am.playSoundEffect(
                if (space) AudioManager.FX_KEYPRESS_SPACEBAR else AudioManager.FX_KEYPRESS_STANDARD,
                soundVol / 100f
            )
        }
    }

    private fun type(text: String) {
        if (translating) {
            trInsert(text)
            return
        }
        if (gifSearch) {
            gifBuf.append(text)
            refreshTop()
            return
        }
        if (emoSearch) {
            emoBuf.append(text)
            refreshTop()
            return
        }
        if (aiActive()) {
            aiType(text)
            return
        }
        val ic = currentInputConnection ?: return
        if (swipeAlts.isNotEmpty()) swipeAlts = emptyList()
        clipChip = ""
        lastCorr = null
        if (text == " " && snipOn && snipMap.isNotEmpty() && !isPassword()) {
            val tk = lastToken()
            val sv = snippetFor(tk)
            if (sv != null) {
                expandSnippet(tk, sv, true)
                return
            }
        }
        if (text.length == 1 && (text[0].isWhitespace() || text[0] in ".,!?؟،;:")) maybeAutoCorrect(text)
        if (text.length == 1 && !isWordChar(text[0])) {
            val w = currentWord()
            if (w.length >= 2) {
                learn(w)
                learnPair(previousWord(), w)
            }
        }
        ic.commitText(text, 1)
    }

    private fun deleteChar() {
        if (translating) {
            trBackspace()
            return
        }
        if (gifSearch) {
            if (gifBuf.isNotEmpty()) gifBuf.setLength(gifBuf.length - 1)
            refreshTop()
            return
        }
        if (emoSearch) {
            if (emoBuf.isNotEmpty()) {
                emoBuf.setLength(emoBuf.length - 1)
                refreshTop()
            }
            return
        }
        if (aiActive()) {
            aiDelete()
            return
        }
        if (swipeAlts.isNotEmpty()) swipeAlts = emptyList()
        val ic = currentInputConnection ?: return
        if (undoAutoCorrect()) return
        val sel = ic.getSelectedText(0)
        if (!sel.isNullOrEmpty()) {
            ic.commitText("", 1)
            return
        }
        sendKey(KeyEvent.KEYCODE_DEL)
    }

    private fun pressEnter() {
        if (translating) { doTranslate(); return }
        if (gifSearch) { runGifSearch(); return }
        if (emoSearch) {
            emojiResults(emoBuf.toString()).firstOrNull()?.let { pickEmoji(it) }
            closeEmojiSearch()
            return
        }
        if (aiActive()) {
            aiEnter()
            return
        }
        val ic = currentInputConnection ?: return
        val w = currentWord()
        if (w.length >= 2) learn(w)
        swipeAlts = emptyList()
        val options = currentInputEditorInfo?.imeOptions ?: 0
        val action = options and EditorInfo.IME_MASK_ACTION
        val noEnterAction = (options and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
        if (!noEnterAction &&
            action != EditorInfo.IME_ACTION_NONE &&
            action != EditorInfo.IME_ACTION_UNSPECIFIED
        ) {
            ic.performEditorAction(action)
        } else {
            ic.commitText("\n", 1)
        }
    }

    // ================= القوائم المنبثقة =================

    private fun showMenu(anchor: View, items: List<Pair<String, () -> Unit>>) {
        popup?.dismiss()
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(4), dp(4), dp(4), dp(4))
            background = GradientDrawable().apply {
                cornerRadius = dpf(10f); setColor(cBar); setStroke(dp(1), cAccent)
            }
        }
        for ((t, fn) in items) {
            box.addView(TextView(this).apply {
                text = mapOf("لصق" to "⤵", "نسخ" to "⧉", "ترجمة" to "🌐", "فتح الرابط" to "↗", "حذف" to "🗑")[t] ?: t
                setTextColor(cText)
                setTextSize(TypedValue.COMPLEX_UNIT_PX, fs(0.038f))
                gravity = Gravity.CENTER
                setPadding(dp(22), dp(10), dp(22), dp(10))
                setOnClickListener {
                    popup?.dismiss()
                    fn()
                }
            })
        }
        box.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED)
        val pw = PopupWindow(box, LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT, false)
        pw.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        pw.isOutsideTouchable = true
        val loc = IntArray(2)
        anchor.getLocationInWindow(loc)
        val x = max(0, loc[0])
        var y = loc[1] - box.measuredHeight / 2
        if (y < 0) y = 0
        pw.showAtLocation(anchor, Gravity.NO_GRAVITY, x, y)
        popup = pw
    }

    private fun showAlts(anchor: View, alts: List<String>) {
        popup?.dismiss()
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            setPadding(dp(4), dp(4), dp(4), dp(4))
            background = GradientDrawable().apply {
                cornerRadius = dpf(10f); setColor(cBar); setStroke(dp(1), cAccent)
            }
        }
        for (a in alts) {
            box.addView(Key(a, ts = 0.068f) { type(a); popup?.dismiss() },
                LinearLayout.LayoutParams(dp(52), dp(60)).apply { setMargins(dp(2), 0, dp(2), 0) })
        }
        val pw = PopupWindow(box, LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT, false)
        pw.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        pw.isOutsideTouchable = true
        pw.isClippingEnabled = false
        val loc = IntArray(2)
        anchor.getLocationInWindow(loc)
        val screenW = resources.displayMetrics.widthPixels
        var x = loc[0] + anchor.width / 2 - dp(28) * alts.size
        x = x.coerceIn(0, max(0, screenW - dp(56) * alts.size - dp(12)))
        pw.showAtLocation(anchor, Gravity.NO_GRAVITY, x, loc[1] - dp(76))
        popup = pw
    }
    // ================= المقاسات =================

    private fun base(): Float {
        val dm = resources.displayMetrics
        // على التلفزيون: اللوحة تأخذ قرابة نصف ارتفاع الشاشة فقط
        if (isTv) return min(dm.widthPixels, dm.heightPixels) * 0.5f
        return min(dm.widthPixels, dm.heightPixels).toFloat()
    }

    private fun barFactor() = when (barSize) { 0 -> 0.88f; 2 -> 1.16f; else -> 1f }

    private fun rowPx() = (base() * KeyboardTheme.ROW_PITCH * scale).toInt()
    private fun barPx() = (base() * KeyboardTheme.BAR * scale * barFactor()).toInt()
    private fun fs(f: Float) = base() * f * (fontScale * 1.02f)

    // الارتفاع الكلي للوحة الحروف (يستعمله باقي اللوحات ليبقى الارتفاع واحدًا: 820 بكسل عند عرض 1080)
    private fun lettersTotal(): Int {
        val b = base()
        return (b * KeyboardTheme.PAD_TOP).toInt() + barPx() + (b * KeyboardTheme.CONTENT_TOP).toInt() +
            rowPx() * 4 + (b * KeyboardTheme.PAD_BOTTOM).toInt()
    }

    private fun newRow(h: Int = rowPx()) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        layoutDirection = View.LAYOUT_DIRECTION_LTR
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, h)
    }

    private fun vCol() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

    private fun lp(w: Float) =
        LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, w)

    private fun lpV(w: Float) =
        LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, w)

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun dpf(v: Float) = v * resources.displayMetrics.density

    private fun withA(c: Int, a: Int) = Color.argb(a, Color.red(c), Color.green(c), Color.blue(c))

    // ================= الخلفية =================

    private fun loadBg(): Bitmap? {
        val id = resources.getIdentifier("kb_bg", "drawable", packageName)
        if (id == 0) return null
        return try {
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(resources, id, o)
            var s = 1
            while (o.outWidth / (s * 2) >= 1080) s *= 2
            BitmapFactory.decodeResource(resources, id, BitmapFactory.Options().apply { inSampleSize = s })
        } catch (e: Throwable) {
            null
        }
    }


    // ================= الخلفية + الكتابة بالتمرير =================

    private inner class BgLayout : LinearLayout(this@MyKeyboardService) {
        var bmp: Bitmap? = null
        private val bp = Paint(Paint.FILTER_BITMAP_FLAG)
        private val src = Rect()
        private val dst = RectF()
        private val tp = Paint(Paint.ANTI_ALIAS_FLAG)
        private val tpath = Path()
        private val keyRects = ArrayList<RectF>()
        private val keyLetters = ArrayList<String>()
        private val xs = ArrayList<Float>()
        private val ys = ArrayList<Float>()
        private val letters = StringBuilder()
        private val loc = IntArray(2)
        private val me = IntArray(2)
        private var downX = 0f
        private var downY = 0f
        private var armed = false
        private var swiping = false

        init {
            setWillNotDraw(false)
        }

        override fun onDraw(c: Canvas) {
            super.onDraw(c)
            if (Pal.glass) {
                // خلفية الزجاج المرسومة داخل اللوحة (أو صورتك إن وُجدت)
                Glass.ensure(bmp)
                val gs = Glass.sharp ?: return
                dst.set(0f, 0f, width.toFloat(), height.toFloat())
                c.drawBitmap(gs, null, dst, bp)
                return
            }
            if (Pal.backdrop) {
                // خلفية التصميم المرسومة بالكود (تدرج + زخرفة)، تُقصّ من الوسط لتملأ اللوحة
                val db = DesignBg.get(KeyboardTheme.themes[themeIdx])
                val dw = width.toFloat()
                val dh = height.toFloat()
                if (dw <= 0f || dh <= 0f) return
                val ds = max(dw / db.width, dh / db.height)
                val sw0 = dw / ds
                val sh0 = dh / ds
                val l0 = (db.width - sw0) / 2f
                val t0 = (db.height - sh0) / 2f
                src.set(l0.toInt(), t0.toInt(), (l0 + sw0).toInt(), (t0 + sh0).toInt())
                dst.set(0f, 0f, dw, dh)
                c.drawBitmap(db, src, dst, bp)
                return
            }
            val b = bmp ?: return
            val vw = width.toFloat()
            val vh = height.toFloat()
            if (vw <= 0f || vh <= 0f) return
            val sc = max(vw / b.width, vh / b.height)
            val sw = vw / sc
            val sh = vh / sc
            val l = (b.width - sw) / 2f
            val t = (b.height - sh) / 2f
            src.set(l.toInt(), t.toInt(), (l + sw).toInt(), (t + sh).toInt())
            dst.set(0f, 0f, vw, vh)
            c.drawBitmap(b, src, dst, bp)
            c.drawColor(Color.argb(110, 0, 0, 0))
        }

        override fun dispatchDraw(c: Canvas) {
            super.dispatchDraw(c)
            if (swiping && trailOn && xs.size > 1) {
                tpath.reset()
                tpath.moveTo(xs[0], ys[0])
                for (i in 1 until xs.size) tpath.lineTo(xs[i], ys[i])
                tp.style = Paint.Style.STROKE
                tp.strokeCap = Paint.Cap.ROUND
                tp.strokeJoin = Paint.Join.ROUND
                tp.strokeWidth = dpf(7f)
                tp.color = withA(cAccent, 70)
                c.drawPath(tpath, tp)
                tp.strokeWidth = dpf(3f)
                tp.color = withA(cAccent, 230)
                c.drawPath(tpath, tp)
            }
        }

        private fun gather(v: View) {
            if (v is Key) {
                if (v.swipeKey) {
                    v.getLocationInWindow(loc)
                    getLocationInWindow(me)
                    val l = (loc[0] - me[0]).toFloat()
                    val t = (loc[1] - me[1]).toFloat()
                    keyRects.add(RectF(l, t, l + v.width, t + v.height))
                    keyLetters.add(v.label)
                }
            } else if (v is ViewGroup) {
                for (i in 0 until v.childCount) gather(v.getChildAt(i))
            }
        }

        private fun hit(x: Float, y: Float): Int {
            for (i in keyRects.indices) if (keyRects[i].contains(x, y)) return i
            return -1
        }

        private fun addLetterAt(x: Float, y: Float) {
            val i = hit(x, y)
            if (i < 0) return
            val s = keyLetters[i]
            if (letters.isEmpty() || letters.last().toString() != s) letters.append(s)
        }

        private fun record(x: Float, y: Float) {
            if (xs.isNotEmpty()) {
                // نملأ الفراغ بين نقطتين حتى لا تفوتنا حروف عند الحركة السريعة
                val px = xs[xs.size - 1]
                val py = ys[ys.size - 1]
                val d = sqrt((x - px) * (x - px) + (y - py) * (y - py))
                val step = dpf(5f)
                val n = (d / step).toInt()
                for (k in 1..n) {
                    val t = k.toFloat() / (n + 1)
                    addLetterAt(px + (x - px) * t, py + (y - py) * t)
                }
            }
            addLetterAt(x, y)
            xs.add(x)
            ys.add(y)
        }

        private fun reset() {
            armed = false
            swiping = false
            xs.clear()
            ys.clear()
            letters.setLength(0)
            invalidate()
        }

        override fun onInterceptTouchEvent(e: MotionEvent): Boolean {
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    reset()
                    if (swipeOn && mode == Mode.LETTERS && !translating && !emoSearch && !aiActive()) {
                        keyRects.clear()
                        keyLetters.clear()
                        gather(this)
                        if (hit(e.x, e.y) >= 0) {
                            armed = true
                            downX = e.x
                            downY = e.y
                            record(e.x, e.y)
                        }
                    }
                }
                MotionEvent.ACTION_POINTER_DOWN -> if (!swiping) armed = false
                MotionEvent.ACTION_MOVE -> if (armed && !swiping) {
                    record(e.x, e.y)
                    val dx = e.x - downX
                    val dy = e.y - downY
                    val th = dpf(26f)
                    if (dx * dx + dy * dy > th * th) {
                        swiping = true
                        return true
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> if (!swiping) reset()
            }
            return false
        }

        override fun onTouchEvent(e: MotionEvent): Boolean {
            if (!swiping) return super.onTouchEvent(e)
            when (e.actionMasked) {
                MotionEvent.ACTION_MOVE -> {
                    record(e.x, e.y)
                    invalidate()
                }
                MotionEvent.ACTION_UP -> {
                    record(e.x, e.y)
                    val tr = letters.toString()
                    reset()
                    swipeFinish(tr)
                }
                MotionEvent.ACTION_CANCEL -> reset()
            }
            return true
        }
    }

    private fun swipeFinish(trace: String) {
        if (trace.length < 2) return
        val vocab: List<String> = if (isAr) arWords else enWords
        val ranked = SwipeMatcher.rank(trace, vocab, learned, 4)
        if (ranked.isEmpty()) {
            showStatus("لم أتعرّف على الكلمة، جرّب مرة أخرى")
            return
        }
        swipeCommit(ranked)
    }

    private fun swipeCommit(ranked: List<String>) {
        val ic = currentInputConnection ?: return
        fun cased(x: String) = when {
            isAr -> x
            shift == 2 -> x.uppercase()
            shift == 1 -> x.replaceFirstChar { it.uppercaseChar() }
            else -> x
        }
        val list = ranked.map { cased(it) }
        val w = list[0]
        val before = ic.getTextBeforeCursor(1, 0)?.toString() ?: ""
        // مسافة قبل الكلمة إذا كان المؤشر ملاصقًا لكلمة أو علامة ترقيم
        swipePre = if (before.isNotEmpty() && !before[0].isWhitespace()) " " else ""
        ic.commitText("$swipePre$w ", 1)
        swipeLast = w
        swipeAlts = list
        learn(ranked[0])
        if (shift == 1) { shift = 0; render() } else refreshTop()
    }
    // ================= الزر =================

    private inner class Key(
        val label: String = "",
        val kind: Int = kLetter,
        val icon: Int = 0,
        val ts: Float = 0f,
        val cal: Int = 0,
        val hint: String? = null,
        val hintLeft: String? = null,
        val hintCenter: Boolean = false,
        val alts: List<String> = emptyList(),
        val repeat: Boolean = false,
        val active: Boolean = false,
        val tint: Int = 0,
        val iu: Float = 1f,
        val wf: Float = 1f,
        val onTapV: ((View) -> Unit)? = null,
        val onTap: () -> Unit = {}
    ) : View(this@MyKeyboardService) {

        var onLong: (() -> Unit)? = null
        // كل ضغطة زر تمرّ من هنا: الحماية هنا تحمي مسار الكتابة بالكامل
        fun press() {
            try {
                val tv = onTapV
                if (tv != null) tv(this) else onTap()
            } catch (t: Throwable) {
                TvLog.note(this@MyKeyboardService, "خطأ ضغطة زر: " + label, t)
                try { showStatus("تعذّر تنفيذ الزر") } catch (t2: Throwable) { }
            }
        }
        var dragStep: ((Int) -> Unit)? = null
        var dragPx = 11f
        private var lastX = 0f
        val swipeKey = (cal == 1 || cal == 2) && label.length == 1
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private val r = RectF()
        private val ir = RectF()
        private val path = Path()
        private var down = false
        private var longDone = false

        private val longRun = Runnable {
            longDone = true
            try {
                when {
                    alts.size > 1 -> showAlts(this, alts)
                    alts.size == 1 -> type(alts[0])
                    else -> onLong?.invoke()
                }
            } catch (t: Throwable) {
                TvLog.note(this@MyKeyboardService, "خطأ ضغطة مطوّلة: " + label, t)
            }
        }

        private val repeatRun = object : Runnable {
            override fun run() {
                try { onTap() } catch (t: Throwable) {
                    TvLog.note(this@MyKeyboardService, "خطأ تكرار زر: " + label, t)
                    return
                }
                postDelayed(this, 28)
            }
        }

        init {
            isHapticFeedbackEnabled = true
        }

        private fun fill(col: Int) = when {
            Color.alpha(col) < 255 -> col
            hasBg -> withA(col, 0xD0)
            else -> col
        }

        // نصف قطر زوايا الأزرار المربعة حسب «شكل لوحة المفاتيح»
        private fun squareRadius(b: Float): Float = when (keyShape) {
            1 -> min(r.width(), r.height()) * 0.22f
            2 -> min(r.width(), r.height()) / 2f
            else -> b * KeyboardTheme.RADIUS
        }

        // جسم الزر: تدرج، لمعة داخلية، حافة داكنة (مقاسات صورة المرجع)
        private var gradSh: Shader? = null
        private var gradT = 0
        private var gradB = 0
        private var gradH = 0f
        private var gradY = 0f

        // جسم الزر الزجاجي: زجاج مصنفر يأخذ الجزء المغبّش من الخلفية خلفه (انظر Glass.kt)
        private val gLoc = IntArray(2)
        private val gRoot = IntArray(2)

        private fun drawGlassBody(c: Canvas, rad: Float) {
            val u = base() / 1080f
            getLocationInWindow(gLoc)
            rootView.getLocationInWindow(gRoot)
            Glass.ensure(bgBitmap)
            val rr = max(rad, min(r.width(), r.height()) * 0.20f)
            Glass.drawFrost(c, r, rr, u, (gLoc[0] - gRoot[0]).toFloat(), (gLoc[1] - gRoot[1]).toFloat(),
                rootView.width, rootView.height, down, cAccent, kind == kEnter)
        }

        private fun drawBody(c: Canvas, b: Float, rad: Float, top: Int, bot: Int) {
            if (Pal.glass) { drawGlassBody(c, rad); return }
            val u = b / 1080f
            val we = b * KeyboardTheme.EDGE
            p.style = Paint.Style.FILL
            val ft = fill(top)
            val fb = fill(bot)
            if (gradSh == null || gradT != ft || gradB != fb || gradH != r.height() || gradY != r.top) {
                gradSh = LinearGradient(0f, r.top, 0f, r.bottom, ft, fb, Shader.TileMode.CLAMP)
                gradT = ft; gradB = fb; gradH = r.height(); gradY = r.top
            }
            p.shader = gradSh
            c.drawRoundRect(r, rad, rad, p)
            p.shader = null
            p.style = Paint.Style.STROKE
            p.strokeWidth = 1.3f * u
            p.color = cShine
            val d = we / 2f + 1.5f * u
            ir.set(r.left + d, r.top + d, r.right - d, r.bottom - d)
            val ri = max(rad - d, 0f)
            c.drawRoundRect(ir, ri, ri, p)
            p.strokeWidth = we
            p.color = if (edgeGlow) withA(cAccent, 170) else cEdge
            c.drawRoundRect(r, rad, rad, p)
            if (glowOn && down) {
                p.strokeWidth = we * 2.4f
                p.color = withA(Color.WHITE, 150)
                c.drawRoundRect(r, rad, rad, p)
            }
        }

        override fun onDraw(c: Canvas) {
            // أي خطأ رسم نادر لا يجوز أن يُسقط لوحة المفاتيح كلها
            try {
                drawKey(c)
            } catch (t: Throwable) {
                TvLog.note(context, "خطأ رسم زر", t)
                p.shader = null
                p.clearShadowLayer()
            }
        }

        private fun drawKey(c: Canvas) {
            val b = base()
            val u = b / 1080f
            val we = b * KeyboardTheme.EDGE
            val w = width.toFloat()
            val h = height.toFloat()
            var mx = b * KeyboardTheme.KEY_GAP_X + we / 2f
            var my = h * (if (kind == kCalc) KeyboardTheme.CALC_GAP_Y else KeyboardTheme.KEY_GAP_Y) + we / 2f
            when (kind) {
                kGray -> { mx = b * 0.0145f; my = h * 0.123f }
                kBar, kPlain, kLine, kTab, kCard -> { mx = b * 0.0033f; my = h * 0.058f }
            }
            if (kind == kPlain || kind == kCard) my = h * 0.06f
            r.set(mx, my, w - mx, h - my)
            if (wf != 1f) {
                val cw = r.width() * wf
                val cx0 = r.centerX()
                r.left = cx0 - cw / 2f
                r.right = cx0 + cw / 2f
            }
            p.shader = null
            p.clearShadowLayer()
            when (kind) {
                kLetter, kCalc -> {
                    val top = if (down) cKeyDown else cKeyTop
                    val bot = if (down) cKeyDown else cKeyBot
                    drawBody(c, b, squareRadius(b), top, bot)
                }
                kFn, kEnter, kPill, kRound -> {
                    val rad = min(r.width(), r.height()) / 2f
                    val top = if (down) cKeyDown else if (kind == kEnter) cEnterTop else cKeyTop
                    val bot = if (down) cKeyDown else if (kind == kEnter) cEnterBot else cKeyBot
                    drawBody(c, b, rad, top, bot)
                    if (active) {
                        p.style = Paint.Style.STROKE
                        p.strokeWidth = 1.6f * u
                        p.color = cAccent
                        c.drawRoundRect(r, rad, rad, p)
                    }
                }
                kBar -> if (active || down) {
                    // دائرة التفعيل المضيئة (قياس المرجع: 101×92 عند عرض 1080)
                    val ow = min(w - 2f * 9.5f * u, 101f * u)
                    val oh = min(h - 2f * 6f * u, 92f * u)
                    ir.set(w / 2f - ow / 2f, h / 2f - oh / 2f, w / 2f + ow / 2f, h / 2f + oh / 2f)
                    p.style = Paint.Style.FILL
                    p.color = if (down) cKeyDown else cAccentBg
                    c.drawOval(ir, p)
                    if (active && icon != 0 && !Pal.light) {
                        // هالة سماوية ناعمة حول حافة الدائرة
                        val gr = ow * 0.62f
                        p.shader = RadialGradient(w / 2f, h / 2f, gr,
                            intArrayOf(withA(cAccent, 0), withA(cAccent, 0), withA(cAccent, 46), withA(cAccent, 0)),
                            floatArrayOf(0f, 0.74f, 0.88f, 1f), Shader.TileMode.CLAMP)
                        c.drawCircle(w / 2f, h / 2f, gr, p)
                        p.shader = null
                    }
                    if (active) {
                        p.style = Paint.Style.STROKE
                        p.strokeWidth = 3f * u
                        p.color = KeyboardTheme.mix(cAccentBg, if (Pal.light || Pal.glass) Color.WHITE else Color.rgb(203, 238, 244), if (Pal.light) 0.14f else 0.11f)
                        ir.inset(1.5f * u, 1.5f * u)
                        c.drawOval(ir, p)
                    }
                }
                kPlain -> if (down) {
                    p.style = Paint.Style.FILL
                    p.color = cKeyDown
                    c.drawRoundRect(r, dpf(10f), dpf(10f), p)
                }
                kLine -> {
                    if (down) {
                        p.style = Paint.Style.FILL
                        p.color = cKeyDown
                        c.drawRect(0f, 0f, w, h, p)
                    }
                    p.style = Paint.Style.STROKE
                    p.strokeWidth = max(1f, 1.2f * u)
                    p.color = cLine
                    c.drawLine(16f * u, h - p.strokeWidth, w - 16f * u, h - p.strokeWidth, p)
                }
                kOutline -> {
                    val rad = r.height() / 2f
                    p.style = Paint.Style.FILL
                    p.color = if (down || active) cKeyDown else cPanel
                    c.drawRoundRect(r, rad, rad, p)
                    p.style = Paint.Style.STROKE
                    p.strokeWidth = 1.6f * u
                    p.color = if (active) cAccent else cOutline
                    c.drawRoundRect(r, rad, rad, p)
                }
                kCard -> {
                    val rad = r.height() * 0.28f
                    p.style = Paint.Style.FILL
                    p.color = if (down) cKeyDown else cPanel
                    c.drawRoundRect(r, rad, rad, p)
                    p.style = Paint.Style.STROKE
                    p.strokeWidth = 1.4f * u
                    p.color = cOutline
                    c.drawRoundRect(r, rad, rad, p)
                }
                kTab -> if (down) {
                    p.style = Paint.Style.FILL
                    p.color = cKeyDown
                    c.drawRoundRect(r, dpf(10f), dpf(10f), p)
                }
                kCat -> if (active || down) {
                    p.style = Paint.Style.FILL
                    p.color = if (down && !active) cKeyDown else cCatSel
                    c.drawRect(0f, 0f, w, h, p)
                }
                kEmoTab -> if (active || down) {
                    p.style = Paint.Style.FILL
                    p.color = if (down && !active) cKeyDown else cEmoBg
                    c.drawRect(0f, 0f, w, h, p)
                }
                kGray -> {
                    val rad = r.height() / 2f
                    p.style = Paint.Style.FILL
                    p.color = if (down) cKeyDown else cGrayBtn
                    c.drawRoundRect(r, rad, rad, p)
                }
            }

            if (icon != 0) {
                drawIcon(c, b)
            } else if (label.isNotEmpty()) {
                drawLabel(c, b)
            }
            drawHints(c, b)
        }

        private fun labelColor(): Int = when {
            tint != 0 -> tint
            kind == kBar && active -> if (Pal.light) cAccent else if (Pal.glass) Color.WHITE else Color.rgb(203, 238, 244)
            kind == kFn || kind == kEnter || kind == kTab || kind == kRound -> cAccent
            kind == kCalc -> cCalcText
            kind == kPill && active -> cAccent
            kind == kLine -> Pal.label
            kind == kBar && label == "ع" -> cText
            else -> cText
        }

        private fun drawLabel(c: Canvas, b: Float) {
            val u = b / 1080f
            p.style = Paint.Style.FILL
            p.textAlign = Paint.Align.CENTER
            p.typeface = if (kind == kBar || kind == kTab || kind == kOutline || kind == kCard || cal == 0) {
                if (kind == kPlain || kind == kCard) tf else Typeface.DEFAULT
            } else tf
            val cs = if (cal > 0) calSize(cal) else 0f
            val base0 = if (cs > 0f) cs else b * (if (ts > 0f) ts else 0.06f)
            p.textSize = base0 * (if (cal == 0 && kind == kBar) 1f else fontScale) * (if (cal > 0 && label.length == 1 && label[0].isLetter()) 1.14f else 1f)
            p.color = labelColor()
            val caretW = if (kind == kOutline) r.height() * 0.32f else 0f
            val maxW = r.width() * 0.90f - caretW
            val wd = p.measureText(label)
            if (wd > maxW && wd > 0f) p.textSize = p.textSize * maxW / wd
            val tw = p.measureText(label)
            val cx = r.centerX() + caretW / 2f
            val cy = (r.top + r.bottom) / 2f
            val y = when (cal) {
                1, 2 -> cy + 25.5f * u
                3 -> cy + 26.3f * u
                4 -> cy + 27.8f * u
                5 -> emojiBaseline(cy)
                else -> cy - (p.descent() + p.ascent()) / 2f
            }
            if (kind == kBar && active && label.isNotEmpty() && label != "ع") {
                // توهج سماوي حول النص النشط
                p.setShadowLayer(b * 0.012f, 0f, 0f, withA(cAccent, 230))
            } else if (Pal.glass) {
                p.setShadowLayer(b * 0.004f, 0f, b * 0.002f, Color.argb(120, 0, 0, 0))
            }
            c.drawText(label, cx, y, p)
            p.clearShadowLayer()
            if (kind == kOutline) {
                val ax = cx - tw / 2f - caretW * 0.6f
                val aw = r.height() * 0.09f
                path.reset()
                path.moveTo(ax - aw, r.centerY() - aw * 0.5f)
                path.lineTo(ax + aw, r.centerY() - aw * 0.5f)
                path.lineTo(ax, r.centerY() + aw * 0.7f)
                path.close()
                c.drawPath(path, p)
            }
            p.typeface = Typeface.DEFAULT
        }

        // يضع صورة الإيموجي بحيث يكون مركز حبرها قرب مركز الخلية (+4.5 بكسل كما في المرجع)
        private fun emojiBaseline(cy: Float): Float {
            val rb = Rect()
            p.getTextBounds(label, 0, label.length, rb)
            val u = base() / 1080f
            return if (rb.height() > 0) cy + 4.5f * u - (rb.top + rb.bottom) / 2f
            else cy + 4.5f * u - (p.descent() + p.ascent()) / 2f
        }

        private fun drawHints(c: Canvas, b: Float) {
            if (hint == null && hintLeft == null) return
            val u = b / 1080f
            p.style = Paint.Style.FILL
            p.typeface = Typeface.DEFAULT
            p.textSize = b * 0.0257f * fontScale
            val ty = r.top + r.height() * 0.226f
            if (icon == icMic && hint != null) {
                p.color = cAccent
                p.textAlign = Paint.Align.LEFT
                p.textSize = 24.6f * u * fontScale
                c.drawText(hint, r.centerX() + 12.5f * u, r.centerY() - 8.3f * u, p)
                return
            }
            if (hint != null && hint.endsWith("☺")) {
                // وجه مبتسم صغير مرسوم (يطابق المرجع) مع بقية الإشارة نصًّا
                val cxs = r.centerX() + 38.7f * u
                val cys = r.centerY() - 54.75f * u
                BarIcons.draw(c, "smileHint", cxs, cys, u, cAccent, iconBg())
                val rest = hint.dropLast(1)
                if (rest.isNotEmpty()) {
                    p.color = cAccent
                    p.textAlign = Paint.Align.RIGHT
                    c.drawText(rest, cxs - 20f * u, ty, p)
                }
            } else if (hint != null) {
                p.color = if (kind == kLetter && hint != "@") cHintTeal else cAccent
                if (kind == kFn || kind == kPill) p.color = cAccent
                if (hintCenter) {
                    p.textAlign = Paint.Align.CENTER
                    c.drawText(hint, r.centerX(), ty, p)
                } else {
                    p.textAlign = Paint.Align.RIGHT
                    c.drawText(hint, r.right - 7f * u, ty, p)
                }
            }
            if (hintLeft != null) {
                p.color = cAccent
                p.textAlign = Paint.Align.LEFT
                c.drawText(hintLeft, r.left + 9f * u, ty, p)
            }
        }

        // ---------- الأيقونات ----------

        private fun iconName(): String? = when (icon) {
            icGear -> if (kind == kBar) "gear" else "gearFill"
            icCalc -> "calc"
            icGif -> "gif"
            icSmile, icSmileOutline -> "smile"
            icTrans -> "trans"
            icTrActive -> "transOn"
            icClip -> "clip"
            icKeyboard -> "kb"
            icTrash -> "trash"
            icLock -> "lock"
            icUnlock -> "unlock"
            icPlus -> "plus"
            icDots -> "dots"
            icPin -> "pinFill"
            icPinOff -> "pinOutline"
            icClock -> "clock"
            icClockFill -> "clockFill"
            icShift -> "shift"
            icShiftOn -> "shiftOn"
            icBack -> "backspace"
            icBackFill -> "backFill"
            icSearch -> "search"
            icMic -> "mic"
            icCloseFill -> "closeFill"
            icMagnify -> "magnify"
            icHeart -> "heart"
            icFace -> "face"
            icBall -> "ball"
            icFlag -> "flag"
            icBulb -> "bulb"
            icBurger -> "burger"
            icFlower -> "flower"
            icSparkFace -> "sparkFace"
            icEmoOn -> "emoOn"
            icEmoOff -> "emoOff"
            icTabEmo -> "tabEmo"
            icTabKao -> "tabKao"
            icTabGreet -> "tabGreet"
            icTabCombo -> "tabCombo"
            icTabHello -> "tabHello"
            icAi -> "ai"
            icStop -> "stop"
            icGrowUp -> "growUp"
            icGrowDown -> "growDown"
            else -> null
        }

        private fun iconColor(): Int = when {
            tint != 0 -> tint
            kind == kBar -> if (icon == icCloseFill) cAccent
                else if (active) (if (Pal.light) cAccent else if (Pal.glass) Color.WHITE else Color.rgb(203, 238, 244)) else Pal.toolIcon
            kind == kCat || kind == kEmoTab -> cCatIcon
            kind == kPlain || kind == kOutline || kind == kGray -> Pal.toolIcon
            kind == kCalc -> cCalcText
            kind == kPill && icon == icSpace -> cText
            else -> cAccent
        }

        private fun iconBg(): Int = when (kind) {
            kBar -> cBar
            kCat -> if (active) cCatSel else cCatBar
            kEmoTab -> if (active) cEmoBg else cCatBar
            kPlain -> if (tint != 0 && tint == cTealIcon) cTeal else cBg
            kGray -> cGrayBtn
            kEnter -> cEnterTop
            else -> cKeyTop
        }

        // إزاحة الأيقونة عن مركز الزر كما في المرجع (بكسل عند عرض 1080)
        private fun iconDx(): Float = when (icon) {
            icMic -> -8.3f
            icSearch -> -4f
            else -> 0f
        }

        private fun iconDy(): Float = when (icon) {
            icShift, icShiftOn -> 6.3f
            icBack -> 5.3f
            icSearch -> 5.3f
            icMic -> 0.5f
            else -> 0f
        }

        private fun drawIcon(c: Canvas, b: Float) {
            val u = b / 1080f
            val name = iconName()
            if (name != null) {
                val sc = u * iu * (if (kind == kCat && icon == icGear) 0.88f else if (icon == icBack) 1.14f else if (icon == icSmile || icon == icSmileOutline) 0.78f else 1f)
                val ix = r.centerX() + iconDx() * u
                val iy = r.centerY() + iconDy() * u
                if (kind == kBar && active && icon == icGear && !Pal.light) {
                    if (BarIcons.drawGlow(c, name, ix, iy, sc, iconColor(), iconBg(), cAccent)) return
                }
                if (BarIcons.draw(c, name, ix, iy, sc, iconColor(), iconBg())) return
            }
            drawIconOld(c)
        }

        private fun drawIconOld(c: Canvas) {
            val cx = r.centerX()
            val cy = r.centerY()
            val s = min(r.width(), r.height())
            p.style = Paint.Style.STROKE
            p.strokeWidth = dpf(1.6f)
            p.strokeCap = Paint.Cap.ROUND
            p.strokeJoin = Paint.Join.ROUND
            p.color = when {
                tint != 0 -> tint
                kind == kBar -> if (active) cAccent else cText
                kind == kPlain || kind == kOutline -> cText
                kind == kCalc -> cCalcText
                kind == kPill && icon == icSpace -> cText
                kind == kGray -> cText
                kind == kCat -> cCatIcon
                else -> cAccent
            }
            path.reset()
            when (icon) {
                icGear -> {
                    val ro = s * 0.30f
                    val ri = s * 0.23f
                    val n = 8
                    for (k in 0 until n * 4) {
                        val a = (k * 2 * PI / (n * 4) - PI / (n * 4)).toFloat()
                        val rr = if ((k / 2) % 2 == 0) ro else ri
                        val x = cx + rr * cos(a)
                        val y = cy + rr * sin(a)
                        if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    path.close()
                    c.drawPath(path, p)
                    c.drawCircle(cx, cy, s * 0.10f, p)
                }
                icCalc -> {
                    val w = s * 0.27f
                    c.drawRoundRect(RectF(cx - w, cy - w, cx + w, cy + w), dpf(4f), dpf(4f), p)
                    val q = w * 0.5f
                    val l = w * 0.22f
                    c.drawLine(cx - q - l, cy - q, cx - q + l, cy - q, p)
                    c.drawLine(cx - q, cy - q - l, cx - q, cy - q + l, p)
                    c.drawLine(cx + q - l, cy - q, cx + q + l, cy - q, p)
                    c.drawLine(cx - q - l * 0.8f, cy + q - l * 0.8f, cx - q + l * 0.8f, cy + q + l * 0.8f, p)
                    c.drawLine(cx - q - l * 0.8f, cy + q + l * 0.8f, cx - q + l * 0.8f, cy + q - l * 0.8f, p)
                    c.drawLine(cx + q - l, cy + q - l * 0.45f, cx + q + l, cy + q - l * 0.45f, p)
                    c.drawLine(cx + q - l, cy + q + l * 0.45f, cx + q + l, cy + q + l * 0.45f, p)
                }
                icGif -> {
                    val w = s * 0.30f
                    val h = s * 0.17f
                    val box = RectF(cx - w - s * 0.06f, cy - h, cx + w - s * 0.14f, cy + h)
                    c.drawRoundRect(box, dpf(3f), dpf(3f), p)
                    path.moveTo(box.right + s * 0.03f, cy - h * 0.25f)
                    path.lineTo(box.right + s * 0.15f, cy - h * 0.75f)
                    path.lineTo(box.right + s * 0.15f, cy + h * 0.75f)
                    path.lineTo(box.right + s * 0.03f, cy + h * 0.25f)
                    path.close()
                    c.drawPath(path, p)
                    p.style = Paint.Style.FILL
                    p.textAlign = Paint.Align.CENTER
                    p.textSize = h * 1.25f
                    c.drawText("GIF", box.centerX(), cy - (p.descent() + p.ascent()) / 2f, p)
                }
                icSmile -> {
                    val rr = s * 0.29f
                    c.drawCircle(cx, cy, rr, p)
                    val ey = cy - rr * 0.18f
                    val ex = rr * 0.38f
                    val ew = rr * 0.17f
                    c.drawArc(RectF(cx - ex - ew, ey - ew, cx - ex + ew, ey + ew), 200f, 140f, false, p)
                    c.drawArc(RectF(cx + ex - ew, ey - ew, cx + ex + ew, ey + ew), 200f, 140f, false, p)
                    c.drawArc(RectF(cx - rr * 0.5f, cy - rr * 0.2f, cx + rr * 0.5f, cy + rr * 0.55f), 20f, 140f, false, p)
                }
                icClip -> {
                    val w = s * 0.21f
                    val h = s * 0.29f
                    c.drawRoundRect(RectF(cx - w, cy - h, cx + w, cy + h), dpf(3f), dpf(3f), p)
                    c.drawRoundRect(RectF(cx - w * 0.45f, cy - h - s * 0.04f, cx + w * 0.45f, cy - h + s * 0.05f), dpf(2f), dpf(2f), p)
                    val by = cy + h * 0.45f
                    val cr = s * 0.05f
                    c.drawCircle(cx - w * 0.42f, by, cr, p)
                    c.drawCircle(cx + w * 0.42f, by, cr, p)
                    c.drawLine(cx - w * 0.35f, by - cr, cx + w * 0.45f, cy - h * 0.45f, p)
                    c.drawLine(cx + w * 0.35f, by - cr, cx - w * 0.45f, cy - h * 0.45f, p)
                }
                icTrActive -> {
                    val w = s * 0.42f
                    val h = s * 0.25f
                    p.strokeWidth = dpf(1.8f)
                    c.drawRoundRect(RectF(cx - w, cy - h, cx + w, cy + h), dpf(4f), dpf(4f), p)
                    p.style = Paint.Style.FILL
                    p.textAlign = Paint.Align.CENTER
                    p.textSize = s * 0.27f
                    c.drawText("a→أ", cx, cy - (p.descent() + p.ascent()) / 2f, p)
                    val bx = cx + w * 0.85f
                    val by = cy + h * 0.95f
                    val br = s * 0.11f
                    p.color = cBar
                    c.drawCircle(bx, by, br, p)
                    p.style = Paint.Style.STROKE
                    p.color = cAccent
                    c.drawCircle(bx, by, br, p)
                    c.drawLine(bx - br * 0.5f, by, bx - br * 0.1f, by + br * 0.4f, p)
                    c.drawLine(bx - br * 0.1f, by + br * 0.4f, bx + br * 0.55f, by - br * 0.4f, p)
                }
                icMic -> {
                    val w = s * 0.08f
                    val h = s * 0.15f
                    val top = cy - h - s * 0.05f
                    p.style = Paint.Style.FILL
                    c.drawRoundRect(RectF(cx - w, top, cx + w, top + h * 1.6f), w, w, p)
                    p.style = Paint.Style.STROKE
                    p.strokeWidth = dpf(2f)
                    c.drawArc(RectF(cx - w * 2f, top + h * 0.4f, cx + w * 2f, top + h * 2.1f), 0f, 180f, false, p)
                    c.drawLine(cx, top + h * 2.1f, cx, top + h * 2.5f, p)
                    c.drawLine(cx - w * 3f, top + h * 2.7f, cx + w * 3f, top + h * 2.7f, p)
                }
                icEnter -> {
                    p.strokeWidth = dpf(2.4f)
                    val w = s * 0.24f
                    val h = s * 0.14f
                    path.moveTo(cx - w, cy - h)
                    path.lineTo(cx - w, cy + h * 0.6f)
                    path.lineTo(cx + w, cy + h * 0.6f)
                    c.drawPath(path, p)
                    c.drawLine(cx + w, cy + h * 0.6f, cx + w - s * 0.1f, cy + h * 0.6f - s * 0.1f, p)
                    c.drawLine(cx + w, cy + h * 0.6f, cx + w - s * 0.1f, cy + h * 0.6f + s * 0.1f, p)
                }
                icBack -> {
                    p.strokeWidth = dpf(2f)
                    val w = s * 0.25f
                    val h = s * 0.16f
                    path.moveTo(cx - w, cy)
                    path.lineTo(cx - w * 0.45f, cy - h)
                    path.lineTo(cx + w, cy - h)
                    path.lineTo(cx + w, cy + h)
                    path.lineTo(cx - w * 0.45f, cy + h)
                    path.close()
                    c.drawPath(path, p)
                    val xc = cx + w * 0.22f
                    val d = h * 0.45f
                    c.drawLine(xc - d, cy - d, xc + d, cy + d, p)
                    c.drawLine(xc - d, cy + d, xc + d, cy - d, p)
                }
                icBackFill -> {
                    p.style = Paint.Style.FILL
                    val w = s * 0.18f
                    val h = s * 0.12f
                    path.moveTo(cx - w, cy)
                    path.lineTo(cx - w * 0.45f, cy - h)
                    path.lineTo(cx + w, cy - h)
                    path.lineTo(cx + w, cy + h)
                    path.lineTo(cx - w * 0.45f, cy + h)
                    path.close()
                    c.drawPath(path, p)
                    p.style = Paint.Style.STROKE
                    p.strokeWidth = dpf(2.2f)
                    p.color = if (kind == kCat) (if (active) cCatSel else cCatBar) else cKeyBot
                    val xc = cx + w * 0.22f
                    val d = h * 0.45f
                    c.drawLine(xc - d, cy - d, xc + d, cy + d, p)
                    c.drawLine(xc - d, cy + d, xc + d, cy - d, p)
                }
                icShift, icShiftOn -> {
                    p.strokeWidth = dpf(2f)
                    val w = s * 0.2f
                    path.moveTo(cx, cy - w * 1.15f)
                    path.lineTo(cx + w * 1.05f, cy)
                    path.lineTo(cx + w * 0.45f, cy)
                    path.lineTo(cx + w * 0.45f, cy + w * 0.75f)
                    path.lineTo(cx - w * 0.45f, cy + w * 0.75f)
                    path.lineTo(cx - w * 0.45f, cy)
                    path.lineTo(cx - w * 1.05f, cy)
                    path.close()
                    if (icon == icShiftOn) p.style = Paint.Style.FILL
                    c.drawPath(path, p)
                    p.style = Paint.Style.STROKE
                    c.drawLine(cx - w * 0.45f, cy + w * 1.05f, cx + w * 0.45f, cy + w * 1.05f, p)
                }
                icSearch -> {
                    p.strokeWidth = dpf(2.4f)
                    c.drawCircle(cx - s * 0.04f, cy - s * 0.04f, s * 0.13f, p)
                    c.drawLine(cx + s * 0.06f, cy + s * 0.06f, cx + s * 0.17f, cy + s * 0.17f, p)
                }
                icCheck -> {
                    p.strokeWidth = dpf(2.8f)
                    path.moveTo(cx - s * 0.17f, cy)
                    path.lineTo(cx - s * 0.05f, cy + s * 0.12f)
                    path.lineTo(cx + s * 0.18f, cy - s * 0.13f)
                    c.drawPath(path, p)
                }
                icSpace -> {
                    p.strokeWidth = dpf(2.4f)
                    val h = r.height()
                    val w = h * 0.30f
                    val hh = h * 0.07f
                    path.moveTo(cx - w, cy - hh)
                    path.lineTo(cx - w, cy + hh)
                    path.lineTo(cx + w, cy + hh)
                    path.lineTo(cx + w, cy - hh)
                    c.drawPath(path, p)
                }
                icReturn -> {
                    p.strokeWidth = dpf(3.2f)
                    path.moveTo(cx + s * 0.18f, cy + s * 0.15f)
                    path.cubicTo(cx + s * 0.18f, cy - s * 0.06f, cx + s * 0.02f, cy - s * 0.1f, cx - s * 0.08f, cy - s * 0.1f)
                    c.drawPath(path, p)
                    p.style = Paint.Style.FILL
                    path.reset()
                    path.moveTo(cx - s * 0.22f, cy - s * 0.1f)
                    path.lineTo(cx - s * 0.06f, cy - s * 0.23f)
                    path.lineTo(cx - s * 0.06f, cy + s * 0.03f)
                    path.close()
                    c.drawPath(path, p)
                }
                icTab -> {
                    p.strokeWidth = dpf(2f)
                    c.drawLine(cx - s * 0.18f, cy - s * 0.12f, cx - s * 0.18f, cy + s * 0.12f, p)
                    c.drawLine(cx - s * 0.13f, cy, cx + s * 0.18f, cy, p)
                    c.drawLine(cx - s * 0.13f, cy, cx - s * 0.04f, cy - s * 0.09f, p)
                    c.drawLine(cx - s * 0.13f, cy, cx - s * 0.04f, cy + s * 0.09f, p)
                }
                icTrash -> {
                    p.style = Paint.Style.FILL
                    c.drawRect(cx - s * 0.15f, cy - s * 0.17f, cx + s * 0.15f, cy - s * 0.12f, p)
                    c.drawRect(cx - s * 0.05f, cy - s * 0.21f, cx + s * 0.05f, cy - s * 0.17f, p)
                    c.drawRoundRect(RectF(cx - s * 0.12f, cy - s * 0.09f, cx + s * 0.12f, cy + s * 0.2f), dpf(2f), dpf(2f), p)
                    p.style = Paint.Style.STROKE
                    p.strokeWidth = dpf(1.6f)
                    p.color = cTeal
                    c.drawLine(cx - s * 0.05f, cy - s * 0.04f, cx - s * 0.05f, cy + s * 0.15f, p)
                    c.drawLine(cx + s * 0.05f, cy - s * 0.04f, cx + s * 0.05f, cy + s * 0.15f, p)
                }
                icLock, icUnlock -> {
                    p.strokeWidth = dpf(2.4f)
                    val sx = if (icon == icUnlock) s * 0.09f else 0f
                    val sy = if (icon == icUnlock) s * 0.05f else 0f
                    c.drawArc(RectF(cx - s * 0.09f + sx, cy - s * 0.2f - sy, cx + s * 0.09f + sx, cy - s * 0.02f - sy), 180f, 180f, false, p)
                    c.drawLine(cx - s * 0.09f + sx, cy - s * 0.11f - sy, cx - s * 0.09f + sx, cy - sy, p)
                    if (icon == icLock) c.drawLine(cx + s * 0.09f, cy - s * 0.11f, cx + s * 0.09f, cy, p)
                    p.style = Paint.Style.FILL
                    c.drawRoundRect(RectF(cx - s * 0.14f, cy - s * 0.02f, cx + s * 0.14f, cy + s * 0.2f), dpf(3f), dpf(3f), p)
                    p.color = cTeal
                    c.drawCircle(cx, cy + s * 0.08f, s * 0.03f, p)
                }
                icPlus -> {
                    p.strokeWidth = dpf(2.6f)
                    c.drawLine(cx - s * 0.17f, cy, cx + s * 0.17f, cy, p)
                    c.drawLine(cx, cy - s * 0.17f, cx, cy + s * 0.17f, p)
                }
                icPin, icPinOff -> {
                    c.save()
                    if (icon == icPinOff) c.rotate(40f, cx, cy)
                    p.style = if (icon == icPin) Paint.Style.FILL else Paint.Style.STROKE
                    p.strokeWidth = dpf(1.6f)
                    c.drawRect(cx - s * 0.11f, cy - s * 0.22f, cx + s * 0.11f, cy - s * 0.17f, p)
                    path.moveTo(cx - s * 0.06f, cy - s * 0.17f)
                    path.lineTo(cx + s * 0.06f, cy - s * 0.17f)
                    path.lineTo(cx + s * 0.07f, cy - s * 0.04f)
                    path.lineTo(cx + s * 0.13f, cy + s * 0.04f)
                    path.lineTo(cx - s * 0.13f, cy + s * 0.04f)
                    path.lineTo(cx - s * 0.07f, cy - s * 0.04f)
                    path.close()
                    c.drawPath(path, p)
                    p.style = Paint.Style.STROKE
                    p.strokeWidth = dpf(2f)
                    c.drawLine(cx, cy + s * 0.04f, cx, cy + s * 0.22f, p)
                    c.restore()
                }
                icDots -> {
                    p.style = Paint.Style.FILL
                    val rr = s * 0.04f
                    c.drawCircle(cx, cy - s * 0.13f, rr, p)
                    c.drawCircle(cx, cy, rr, p)
                    c.drawCircle(cx, cy + s * 0.13f, rr, p)
                }
                icClock -> {
                    p.color = cHint
                    p.strokeWidth = dpf(1.4f)
                    val ccy = r.top + s * 0.25f
                    c.drawCircle(cx, ccy, s * 0.11f, p)
                    c.drawLine(cx, ccy, cx, ccy - s * 0.06f, p)
                    c.drawLine(cx, ccy, cx + s * 0.05f, ccy, p)
                }
                icClose -> {
                    p.strokeWidth = dpf(2f)
                    val d = s * 0.15f
                    c.drawLine(cx - d, cy - d, cx + d, cy + d, p)
                    c.drawLine(cx - d, cy + d, cx + d, cy - d, p)
                }
                icFace, icRecent -> {
                    val small = icon == icRecent
                    val rr = s * (if (small) 0.19f else 0.22f)
                    val fx = if (small) cx + s * 0.03f else cx
                    val fy = if (small) cy + s * 0.05f else cy
                    val hole = if (active) cCatSel else cCatBar
                    p.style = Paint.Style.FILL
                    c.drawCircle(fx, fy, rr, p)
                    p.color = hole
                    c.drawCircle(fx - rr * 0.38f, fy - rr * 0.2f, rr * 0.12f, p)
                    c.drawCircle(fx + rr * 0.38f, fy - rr * 0.2f, rr * 0.12f, p)
                    p.style = Paint.Style.STROKE
                    p.strokeWidth = dpf(2f)
                    c.drawArc(RectF(fx - rr * 0.5f, fy - rr * 0.15f, fx + rr * 0.5f, fy + rr * 0.55f), 20f, 140f, false, p)
                    if (small) {
                        p.color = cCatIcon
                        p.style = Paint.Style.FILL
                        val sx = cx - s * 0.2f
                        val sy = cy - s * 0.2f
                        val a = s * 0.07f
                        path.moveTo(sx, sy - a)
                        path.lineTo(sx + a * 0.3f, sy - a * 0.3f)
                        path.lineTo(sx + a, sy)
                        path.lineTo(sx + a * 0.3f, sy + a * 0.3f)
                        path.lineTo(sx, sy + a)
                        path.lineTo(sx - a * 0.3f, sy + a * 0.3f)
                        path.lineTo(sx - a, sy)
                        path.lineTo(sx - a * 0.3f, sy - a * 0.3f)
                        path.close()
                        c.drawPath(path, p)
                    }
                }
                icHeart -> {
                    p.style = Paint.Style.FILL
                    val w = s * 0.22f
                    path.moveTo(cx, cy + w * 0.95f)
                    path.cubicTo(cx - w * 1.6f, cy - w * 0.1f, cx - w * 0.9f, cy - w * 1.3f, cx, cy - w * 0.45f)
                    path.cubicTo(cx + w * 0.9f, cy - w * 1.3f, cx + w * 1.6f, cy - w * 0.1f, cx, cy + w * 0.95f)
                    path.close()
                    c.drawPath(path, p)
                }
                icBall -> {
                    p.style = Paint.Style.FILL
                    val rr = s * 0.21f
                    c.drawCircle(cx, cy, rr, p)
                    p.color = if (active) cCatSel else cCatBar
                    for (k in 0 until 5) {
                        val a = (k * 2 * PI / 5 - PI / 2).toFloat()
                        val x = cx + rr * 0.42f * cos(a)
                        val y = cy + rr * 0.42f * sin(a)
                        if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    path.close()
                    c.drawPath(path, p)
                    p.style = Paint.Style.STROKE
                    p.strokeWidth = dpf(1.4f)
                    for (k in 0 until 5) {
                        val a = (k * 2 * PI / 5 - PI / 2).toFloat()
                        c.drawLine(cx + rr * 0.42f * cos(a), cy + rr * 0.42f * sin(a), cx + rr * cos(a), cy + rr * sin(a), p)
                    }
                }
                icFlag -> {
                    p.strokeWidth = dpf(2.4f)
                    c.drawLine(cx - s * 0.15f, cy - s * 0.2f, cx - s * 0.15f, cy + s * 0.22f, p)
                    p.style = Paint.Style.FILL
                    path.moveTo(cx - s * 0.15f, cy - s * 0.2f)
                    path.quadTo(cx, cy - s * 0.26f, cx + s * 0.18f, cy - s * 0.18f)
                    path.lineTo(cx + s * 0.18f, cy + s * 0.04f)
                    path.quadTo(cx, cy - s * 0.04f, cx - s * 0.15f, cy + s * 0.02f)
                    path.close()
                    c.drawPath(path, p)
                }
                icBulb -> {
                    p.style = Paint.Style.FILL
                    c.drawCircle(cx, cy - s * 0.06f, s * 0.15f, p)
                    c.drawRect(cx - s * 0.07f, cy + s * 0.04f, cx + s * 0.07f, cy + s * 0.13f, p)
                    c.drawRoundRect(RectF(cx - s * 0.06f, cy + s * 0.15f, cx + s * 0.06f, cy + s * 0.2f), dpf(2f), dpf(2f), p)
                }
                icBurger -> {
                    p.style = Paint.Style.FILL
                    val w = s * 0.2f
                    c.drawArc(RectF(cx - w, cy - s * 0.2f, cx + w, cy + s * 0.04f), 180f, 180f, true, p)
                    c.drawRoundRect(RectF(cx - w * 1.05f, cy - s * 0.04f, cx + w * 1.05f, cy + s * 0.02f), dpf(2f), dpf(2f), p)
                    c.drawRoundRect(RectF(cx - w, cy + s * 0.05f, cx + w, cy + s * 0.1f), dpf(2f), dpf(2f), p)
                    c.drawRoundRect(RectF(cx - w, cy + s * 0.12f, cx + w, cy + s * 0.19f), dpf(4f), dpf(4f), p)
                }
                icFlower -> {
                    p.style = Paint.Style.FILL
                    val pr = s * 0.065f
                    val fx = cx - s * 0.06f
                    val fy = cy - s * 0.04f
                    for (k in 0 until 5) {
                        val a = (k * 2 * PI / 5).toFloat()
                        c.drawCircle(fx + pr * 1.3f * cos(a), fy + pr * 1.3f * sin(a), pr, p)
                    }
                    for (k in 0 until 5) {
                        val a = (k * 2 * PI / 5).toFloat()
                        c.drawCircle(cx + s * 0.13f + pr * 0.9f * cos(a), cy + s * 0.04f + pr * 0.9f * sin(a), pr * 0.7f, p)
                    }
                    p.style = Paint.Style.STROKE
                    p.strokeWidth = dpf(1.8f)
                    c.drawLine(fx, fy + pr * 1.5f, fx, cy + s * 0.22f, p)
                    c.drawLine(cx + s * 0.13f, cy + s * 0.12f, cx + s * 0.1f, cy + s * 0.22f, p)
                }
                icBubble -> {
                    p.style = Paint.Style.FILL
                    c.drawRoundRect(RectF(cx - s * 0.2f, cy - s * 0.16f, cx + s * 0.2f, cy + s * 0.1f), dpf(6f), dpf(6f), p)
                    path.moveTo(cx - s * 0.1f, cy + s * 0.08f)
                    path.lineTo(cx - s * 0.12f, cy + s * 0.2f)
                    path.lineTo(cx + s * 0.02f, cy + s * 0.08f)
                    path.close()
                    c.drawPath(path, p)
                }
                icCloseFill -> {
                    p.style = Paint.Style.FILL
                    p.color = cAccent
                    c.drawCircle(cx, cy, s * 0.2f, p)
                    p.style = Paint.Style.STROKE
                    p.strokeWidth = dpf(2.6f)
                    p.color = cBar
                    val d = s * 0.08f
                    c.drawLine(cx - d, cy - d, cx + d, cy + d, p)
                    c.drawLine(cx - d, cy + d, cx + d, cy - d, p)
                }
                icSmileOutline -> {
                    p.color = cText
                    val rr = s * 0.24f
                    c.drawCircle(cx, cy, rr, p)
                    val ey = cy - rr * 0.18f
                    val ex = rr * 0.38f
                    val ew = rr * 0.17f
                    c.drawArc(RectF(cx - ex - ew, ey - ew, cx - ex + ew, ey + ew), 200f, 140f, false, p)
                    c.drawArc(RectF(cx + ex - ew, ey - ew, cx + ex + ew, ey + ew), 200f, 140f, false, p)
                    c.drawArc(RectF(cx - rr * 0.5f, cy - rr * 0.2f, cx + rr * 0.5f, cy + rr * 0.55f), 20f, 140f, false, p)
                }
                icArrowLeft -> {
                    p.strokeWidth = dpf(2f)
                    c.drawLine(cx + s * 0.16f, cy, cx - s * 0.16f, cy, p)
                    c.drawLine(cx - s * 0.16f, cy, cx - s * 0.06f, cy - s * 0.1f, p)
                    c.drawLine(cx - s * 0.16f, cy, cx - s * 0.06f, cy + s * 0.1f, p)
                }
            }
        }

        override fun onTouchEvent(e: MotionEvent): Boolean {
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    // إصبع جديد: نثبّت الحرف السابق المضغوط أولاً حتى لا تتشابك الحروف
                    pendingKey?.let { if (it !== this) it.flush() }
                    pendingKey = if (repeat) null else this
                    down = true
                    longDone = false
                    lastX = e.x
                    invalidate()
                    feedback(this, icon == icMic)
                    if (repeat) {
                        onTap()
                        postDelayed(repeatRun, 280)
                    } else if (alts.isNotEmpty() || onLong != null) {
                        postDelayed(longRun, longMs)
                    } else if (kind == kLetter && cal > 0 && dragStep == null && !swipeOn) {
                        // حساسية أسرع: الحرف العادي يُكتب لحظة اللمس لا عند رفع الإصبع
                        longDone = true
                        if (pendingKey === this) pendingKey = null
                        val tv = onTapV
                        if (tv != null) tv(this) else onTap()
                    }
                }
                MotionEvent.ACTION_MOVE -> {
                    val ds = dragStep
                    if (ds != null) {
                        val stepPx = dpf(dragPx)
                        val n = ((e.x - lastX) / stepPx).toInt()
                        if (n != 0) {
                            removeCallbacks(longRun)
                            removeCallbacks(repeatRun)
                            longDone = true
                            lastX += n * stepPx
                            ds(n)
                        }
                    }
                }
                MotionEvent.ACTION_UP -> {
                    stop()
                    if (pendingKey === this) pendingKey = null
                    if (!repeat && !longDone) {
                        val tv = onTapV
                        if (tv != null) tv(this) else onTap()
                    }
                }
                MotionEvent.ACTION_CANCEL -> stop()
            }
            return true
        }

        fun flush() {
            removeCallbacks(longRun)
            if (!longDone) {
                longDone = true
                val tv = onTapV
                if (tv != null) tv(this) else onTap()
            }
            down = false
            invalidate()
        }

        private fun stop() {
            down = false
            removeCallbacks(longRun)
            removeCallbacks(repeatRun)
            invalidate()
        }
    }

    // ================= قائمة الإعدادات والأدوات (الترس) =================

    private fun buildSettings() {
        val b = base()
        val sv = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, (b * KeyboardTheme.TILE_TOP).toInt(), 0, dp(10))
        }
        val cellH = (b * KeyboardTheme.TILE_CELL_H).toInt()
        val lblPx = labelPx()
        var i = 0
        while (i < shownTools.size) {
            col.addView(settingsToolRow(i, cellH, lblPx, b),
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, cellH))
            i += 4
        }
        sv.addView(col, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        settingsSv = sv
        sv.setOnScrollChangeListener { _, _, y, _, _ -> settingsScroll = y }
        sv.post { sv.scrollTo(0, settingsScroll) }
        content.addView(sv, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, rowPx() * 4))
    }

    private fun settingsToolRow(startIndex: Int, cellH: Int, lblPx: Float, b: Float): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            // ترتيب القراءة من اليمين: الأداة الأولى في أقصى اليمين
            for (k in 3 downTo 0) {
                if (startIndex + k >= shownTools.size) {
                    addView(View(this@MyKeyboardService), LinearLayout.LayoutParams(0, cellH, 1f))
                    continue
                }
                val t = shownTools[startIndex + k]
                addView(ToolTile(this@MyKeyboardService, b, t.id, t.label.split("\n"), lblPx) { openTool(t.id) },
                    LinearLayout.LayoutParams(0, cellH, 1f))
            }
        }

    private fun openTool(id: String) {
        when (id) {
            "clip" -> { clipTab = 0; go(Mode.CLIP) }
            "calc" -> go(Mode.CALC)
            "translate" -> openTranslate()
            "switchime" -> try { (getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager).showInputMethodPicker() } catch (e: Throwable) {}
            else -> {
                page = id
                pageScroll = 0
                go(Mode.PAGE)
            }
        }
    }

    private fun pageTitle(id: String): String =
        (tools.firstOrNull { it.id == id }?.label ?: "").replace("\n", " ")

    private inner class PageHeader(val title: String, val onBack: () -> Unit) : View(this@MyKeyboardService) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private val path = Path()
        private var down = false

        override fun onDraw(c: Canvas) {
            val u = base() / 1080f
            val w = width.toFloat()
            val h = height.toFloat()
            p.style = Paint.Style.FILL
            p.color = if (down) cKeyDown else cBar
            c.drawRect(0f, 0f, w, h, p)
            p.color = cDivider
            c.drawRect(0f, h - 2f * u, w, h, p)
            p.style = Paint.Style.STROKE
            p.strokeWidth = 4.2f * u
            p.strokeCap = Paint.Cap.ROUND
            p.strokeJoin = Paint.Join.ROUND
            p.color = cAccent
            val cx = w - 62f * u
            val cy = h / 2f
            path.reset()
            path.moveTo(cx - 9f * u, cy - 17f * u)
            path.lineTo(cx + 9f * u, cy)
            path.lineTo(cx - 9f * u, cy + 17f * u)
            c.drawPath(path, p)
            p.style = Paint.Style.FILL
            p.textAlign = Paint.Align.CENTER
            p.typeface = Typeface.DEFAULT_BOLD
            p.textSize = fs(0.046f)
            p.color = cText
            val maxW = w * 0.70f
            val tw = p.measureText(title)
            if (tw > maxW && tw > 0f) p.textSize = p.textSize * maxW / tw
            c.drawText(title, w / 2f, cy - (p.descent() + p.ascent()) / 2f, p)
            p.typeface = Typeface.DEFAULT
        }

        override fun onTouchEvent(e: MotionEvent): Boolean {
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    down = true
                    invalidate()
                }
                MotionEvent.ACTION_UP -> {
                    down = false
                    invalidate()
                    onBack()
                }
                MotionEvent.ACTION_CANCEL -> {
                    down = false
                    invalidate()
                }
            }
            return true
        }
    }

    private fun buildPage(id: String) {
        val b = base()
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        wrap.addView(PageHeader(pageTitle(id)) { go(Mode.SETTINGS) },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, (b * 0.115f).toInt()))
        wrap.addView(pageScrollContainer(id),
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        content.addView(wrap, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, rowPx() * 4))
    }

    private fun pageScrollContainer(id: String): ScrollView = ScrollView(this).apply {
        isVerticalScrollBarEnabled = false
        overScrollMode = View.OVER_SCROLL_NEVER
        val col = LinearLayout(this@MyKeyboardService).apply { orientation = LinearLayout.VERTICAL }
        fillPage(id, col)
        col.addView(View(this@MyKeyboardService), LinearLayout.LayoutParams(1, dp(12)))
        addView(col, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        pageSv = this
        setOnScrollChangeListener { _, _, y, _, _ -> pageScroll = y }
        post { scrollTo(0, pageScroll) }
    }

    // ---------- أدوات بناء الصفحات ----------

    private fun pageRow(col: LinearLayout, v: View, h: Int) {
        col.addView(v, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, h))
    }

    private fun optSwitch(col: LinearLayout, title: String, key: String, def: Boolean, sub: String? = null, after: (Boolean) -> Unit = {}) {
        val on = prefs.getBoolean(key, def)
        val r = OptRow(this, base(), title, OptRow.SWITCH, on, sub, null, null) {
            prefs.edit().putBoolean(key, !on).apply()
            after(!on)
            render()
        }
        pageRow(col, r, r.rowH())
    }

    private fun optRadio(
        col: LinearLayout, title: String, checked: Boolean, sub: String? = null,
        face: Typeface? = null, swatch: IntArray? = null, onTap: () -> Unit
    ) {
        val r = OptRow(this, base(), title, OptRow.RADIO, checked, sub, face, swatch) {
            onTap()
            render()
        }
        pageRow(col, r, r.rowH())
    }

    private fun optCheck(col: LinearLayout, title: String, checked: Boolean, sub: String? = null, onTap: () -> Unit) {
        val r = OptRow(this, base(), title, OptRow.CHECK, checked, sub, null, null) {
            onTap()
            render()
        }
        pageRow(col, r, r.rowH())
    }

    private fun optAction(col: LinearLayout, title: String, sub: String? = null, onTap: () -> Unit) {
        val r = OptRow(this, base(), title, OptRow.ACTION, false, sub, null, null) { onTap() }
        pageRow(col, r, r.rowH())
    }

    private fun optSlider(col: LinearLayout, title: String, key: String, lo: Int, hi: Int, def: Int, suffix: String) {
        val s = SliderRow(this, base(), title, lo, hi, prefs.getInt(key, def), suffix, { v ->
            prefs.edit().putInt(key, v).apply()
        }, { v ->
            prefs.edit().putInt(key, v).apply()
            render()
        })
        pageRow(col, s, s.rowH())
    }

    private fun optNote(col: LinearLayout, text: String) {
        val b = base()
        val t = TextView(this).apply {
            this.text = text
            setTextColor(cHint)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, fs(0.033f))
            gravity = Gravity.RIGHT or Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding((b * 0.045f).toInt(), (b * 0.022f).toInt(), (b * 0.045f).toInt(), (b * 0.022f).toInt())
        }
        col.addView(t, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
    }

    private fun saveHidden(s: Set<String>) {
        prefs.edit().putString("toolHidden", s.joinToString(",")).apply()
    }

    // ---------- أدوات مساعدة للنص والمؤشر ----------

    private fun moveCursor(dx: Int, dy: Int) {
        if (aiActive()) return
        val ic = currentInputConnection ?: return
        var meta = 0
        if (selMode) meta = meta or KeyEvent.META_SHIFT_ON
        if (wordMode) meta = meta or KeyEvent.META_CTRL_ON
        fun key(code: Int, n: Int) {
            for (k in 0 until abs(n)) {
                val t = SystemClock.uptimeMillis()
                ic.sendKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_DOWN, code, 0, meta))
                ic.sendKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_UP, code, 0, meta))
            }
        }
        if (dx != 0) key(if (dx > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT, dx)
        if (dy != 0) key(if (dy > 0) KeyEvent.KEYCODE_DPAD_DOWN else KeyEvent.KEYCODE_DPAD_UP, dy)
    }

    private fun deletePrevWord() {
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(80, 0)?.toString() ?: return
        var i = before.length
        while (i > 0 && before[i - 1].isWhitespace()) i--
        while (i > 0 && !before[i - 1].isWhitespace()) i--
        val n = before.length - i
        if (n > 0) ic.deleteSurroundingText(n, 0)
    }

    private fun cursorTo(end: Boolean) {
        val ic = currentInputConnection ?: return
        if (!end) {
            ic.setSelection(0, 0)
            return
        }
        // النص الكامل من الحقل نفسه (قراءة 5000 حرف حول المؤشر لا تكفي للنصوص الطويلة)
        val et = try { ic.getExtractedText(ExtractedTextRequest(), 0) } catch (e: Throwable) { null }
        if (et != null) {
            val full = et.text
            if (full != null) {
                val n = et.startOffset + full.length
                ic.setSelection(n, n)
                return
            }
        }
        val (bf, af) = textAround()
        val n = bf.length + af.length
        ic.setSelection(n, n)
    }

    private fun contextAction(id: Int) {
        currentInputConnection?.performContextMenuAction(id)
    }

    // نص الزخرفة: المحدد، وإلا آخر سطر قبل المؤشر
    private fun decorSource(): Triple<String, Int, Boolean> {
        val ic = currentInputConnection ?: return Triple("", 0, false)
        val sel = ic.getSelectedText(0)?.toString()
        if (!sel.isNullOrEmpty()) return Triple(sel, 0, true)
        val before = ic.getTextBeforeCursor(80, 0)?.toString() ?: ""
        val raw = before.substringAfterLast('\n')
        return Triple(raw.trim(), raw.length, false)
    }

    private fun optVar(col: LinearLayout, title: String, on: Boolean, sub: String? = null, set: (Boolean) -> Unit) {
        val r = OptRow(this, base(), title, OptRow.SWITCH, on, sub, null, null) {
            set(!on)
            render()
        }
        pageRow(col, r, r.rowH())
    }

    private fun applyDecor(text: String, rawLen: Int, isSel: Boolean, sample: Boolean) {
        val ic = currentInputConnection ?: return
        ic.beginBatchEdit()
        if (!isSel && !sample && rawLen > 0) ic.deleteSurroundingText(rawLen, 0)
        ic.commitText(text, 1)
        ic.endBatchEdit()
        go(Mode.LETTERS)
    }

    // ================= محتوى صفحات الأدوات =================

    private fun fillPage(id: String, col: LinearLayout) {
        when (id) {
            "shape" -> {
                optNote(col, "تصاميم جاهزة (خلفيات وزخارف)")
                for (g in Designs.groups.indices) {
                    if (g in Designs.hiddenGroups) continue
                    optNote(col, Designs.groups[g])
                    for (dsg in Designs.all) {
                        if (dsg.group != g) continue
                        val dt = dsg.theme
                        val ti = Designs.themeIndex(dsg)
                        optRadio(col, dt.name, ti == themeIdx,
                            swatch = intArrayOf(dt.bg, if (dt.bg2 != 0) dt.bg2 else dt.bg, dt.accent)) {
                            Designs.apply(prefs, dsg, false)
                        }
                    }
                }
                optNote(col, "ألوان اللوحة")
                for ((i, t) in KeyboardTheme.themes.withIndex()) {
                    if (i >= KeyboardTheme.CLASSIC) break
                    optRadio(col, t.name, i == themeIdx, swatch = intArrayOf(t.bg, t.keyTop, t.accent)) {
                        prefs.edit().putInt("theme", i).apply()
                    }
                }
                if (Pal.glass) {
                    optNote(col, "خلفية الزجاج")
                    val gStyles = listOf("أسود", "رمادي")
                    for ((i, n) in gStyles.withIndex()) {
                        optRadio(col, n, Pal.glassStyle == i) { prefs.edit().putInt("glassStyle", i).apply() }
                    }
                }
                optNote(col, "شكل الأزرار")
                val shapes = listOf("مربّعة (الأصلي)", "زوايا مستديرة", "دائرية")
                for ((i, s) in shapes.withIndex()) {
                    optRadio(col, s, keyShape == i) { prefs.edit().putInt("keyShape", i).apply() }
                }
            }
            "font" -> {
                optNote(col, "اختر خط الأزرار والنصوص")
                for ((i, f) in fonts.withIndex()) {
                    if (f.second.startsWith("asset:") && f.second.removePrefix("asset:") !in assetSet) continue
                    optRadio(col, f.first, i == fontIdx, face = makeTypeface(i)) {
                        prefs.edit().putInt("font", i).apply()
                    }
                }
            }
            "float" -> {
                optSwitch(col, "تفعيل الكيبورد المتحرك", "floating", false,
                    "اسحب المقبض الأزرق أعلى اللوحة لتحريكها يمينًا ويسارًا")
                optSlider(col, "عرض اللوحة المتحركة", "floatW", 50, 95, 80, "%")
            }
            "langs" -> {
                optNote(col, "لغة الكتابة عند الفتح")
                optRadio(col, "العربية", isAr) {
                    isAr = true
                    prefs.edit().putBoolean("ar", true).apply()
                }
                optRadio(col, "English", !isAr) {
                    isAr = false
                    prefs.edit().putBoolean("ar", false).apply()
                }
                optSwitch(col, "أرقام عربية (١٢٣) في لوحة الأرقام", "numAr", false) { numAr = it }
                optNote(col, "لوحة الإنجليزية/الفرنسية من أداة «لوحة مفاتيح إنجليزية/ فرنسية»")
            }
            "sound" -> {
                optSwitch(col, "صوت الضغط", "sound", false, "يتبع إعداد أصوات اللمس في الهاتف")
                optSlider(col, "مستوى الصوت", "soundVol", 5, 100, 60, "%")
                optSwitch(col, "الاهتزاز عند الضغط", "vib", true) { vibOn = it }
            }
            "light" -> {
                optSlider(col, "إضاءة اللوحة", "light", 50, 160, 100, "%")
                optSwitch(col, "توهّج الزر عند الضغط", "glow", false)
                optSwitch(col, "حواف مضيئة للأزرار", "edgeGlow", false)
            }
            "size" -> {
                optSlider(col, "ارتفاع اللوحة", "scale", 70, 130, 100, "%")
                optSlider(col, "حجم الشريط العلوي", "barSize", 0, 2, 1, "")
                optSlider(col, "هامش سفلي", "bottomPad", 0, 40, 0, " dp")
            }
            "numrow" -> {
                optSwitch(col, "صف الأرقام في الإنجليزية", "numRow", false)
                optSwitch(col, "صف الأرقام في العربية", "numRowAr", false)
                optNote(col, "يظهر الصف فوق صف الأحرف الأول")
            }
            "cursor" -> {
                val b = base()
                pageRow(col, PadView(this, b, "حرّك إصبعك هنا لتحريك المؤشر") { dx, dy -> moveCursor(dx, dy) },
                    (b * 0.30f).toInt())
                optVar(col, "تحديد النص أثناء التحريك", selMode) { selMode = it }
                optVar(col, "التنقّل بالكلمة", wordMode) { wordMode = it }
            }
            "custom" -> {
                optNote(col, "اختر الأدوات التي تظهر في شريط الأدوات")
                val items = listOf("calc" to "الحاسبة", "gif" to "GIF", "emoji" to "الرموز التعبيرية",
                    "trans" to "الترجمة", "clip" to "الحافظة", "ai" to "الذكاء الاصطناعي")
                for ((k, name) in items) {
                    val hidden = k in toolHidden
                    optCheck(col, name, !hidden) {
                        val s = toolHidden.toMutableSet()
                        if (hidden) s.remove(k) else s.add(k)
                        saveHidden(s)
                    }
                }
            }
            "toolbar" -> {
                optSwitch(col, "إظهار شريط الأدوات", "toolbarOn", true,
                    "عند الإيقاف يظهر شريط صغير بالترس واللغة فقط")
                optNote(col, "حجم الشريط")
                val sizes = listOf("صغير", "عادي", "كبير")
                for ((i, s) in sizes.withIndex()) {
                    optRadio(col, s, barSize == i) { prefs.edit().putInt("barSize", i).apply() }
                }
            }
            "correct" -> {
                optSwitch(col, "الكلمات المرشحة وتكملة الكلمة", "sugOn", true)
                optSwitch(col, "ترشيح الرموز التعبيرية", "emojiSugOn", true)
                optSwitch(col, "تعلّم كلماتي", "learnOn", true,
                    "يحفظ الكلمات التي تكتبها لاقتراحها لاحقًا (ولا يحفظ كلمات المرور)")
                optSwitch(col, "الوضع الخفي", "incognito", false,
                    "لا يحفظ الكلمات ولا المنسوخات أثناء تفعيله، ويعمل تلقائيًا في التبويب الخفي")
                optAction(col, "مسح الكلمات المتعلَّمة", "" + learned.size + " كلمة محفوظة") {
                    learned.clear()
                    bigrams.clear()
                    bigIdx.clear()
                    swipeAlts = emptyList()
                    swipeLast = ""
                    prefs.edit().remove("words").remove("bigrams").apply()
                    showStatus("تم مسح الكلمات المتعلَّمة")
                    render()
                }
            }
            "onehand" -> {
                optRadio(col, "معطّلة", handMode == 0) { prefs.edit().putInt("handMode", 0).apply() }
                optRadio(col, "اليد اليمنى", handMode == 1) { prefs.edit().putInt("handMode", 1).apply() }
                optRadio(col, "اليد اليسرى", handMode == 2) { prefs.edit().putInt("handMode", 2).apply() }
                optSlider(col, "عرض اللوحة", "handW", 60, 90, 80, "%")
            }
            "copytr" -> {
                optSwitch(col, "فتح الترجمة عند النسخ", "autoTr", false,
                    "عند نسخ نص يظهر زر «ترجمة» في شريط اللوحة، يفتح نافذة الترجمة")
                optAction(col, "السماح بالظهور فوق التطبيقات",
                    if (canOverlay()) "مفعّل ✓" else "مطلوب لظهور نافذة الترجمة، اضغط للتفعيل") { openOverlaySettings() }
                optNote(col, "اضغط على النص الأصلي أو على الترجمة داخل النافذة لتعديله، وتُترجم النصوص الطويلة كاملة")
            }
            "swipe" -> {
                optSwitch(col, "تفعيل الكتابة بالتمرير", "swipeOn", false,
                    "مرّر إصبعك على الحروف دون رفعه لكتابة الكلمة") { swipeOn = it }
                optSwitch(col, "إظهار أثر الإصبع", "trailOn", true)
            }
            "cursortool" -> {
                optAction(col, "تحديد الكل") { contextAction(android.R.id.selectAll) }
                optAction(col, "نسخ") { contextAction(android.R.id.copy) }
                optAction(col, "قص") { contextAction(android.R.id.cut) }
                optAction(col, "لصق") { contextAction(android.R.id.paste) }
                optAction(col, "إلى بداية النص") { cursorTo(false) }
                optAction(col, "إلى نهاية النص") { cursorTo(true) }
                optAction(col, "حذف الكلمة السابقة") { deletePrevWord() }
            }
            "decor" -> {
                val (src, rawLen, isSel) = decorSource()
                if (src.isEmpty()) {
                    optNote(col, "اكتب كلمة في الحقل أو حدّد نصًا ثم افتح «زخرفة». هذه أمثلة، اضغط أحدها لإدراجه")
                } else {
                    optNote(col, "النص: $src")
                }
                for ((name, text) in Decor.variants(src)) {
                    optAction(col, text, name) { applyDecor(text, rawLen, isSel, src.isEmpty()) }
                }
            }
            "fontsize" -> {
                optSlider(col, "حجم الخط", "fontScale", 70, 140, 100, "%")
                optNote(col, "يغيّر حجم أحرف الأزرار والنصوص")
            }
        }
    }
}
