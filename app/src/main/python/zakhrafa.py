"""محرك الزخرفة لنص المستخدم.

بايثون خالص يعمل داخل التطبيق على الجهاز:
لا إنترنت، لا API خارجي، لا مكتبات خارجية.
كل دالة ترجع نصاً جاهزاً للنسخ واللصق في أي مكان.
"""

import json

TATWEEL = "\u0640"

# حروف عربية لا تتصل بالحرف الذي بعدها
_NO_FORWARD = set("اأإآدذرزوؤءةى")

_SMALL_CAPS = {
    "a": "\u1d00", "b": "\u0299", "c": "\u1d04", "d": "\u1d05", "e": "\u1d07",
    "f": "\ua730", "g": "\u0262", "h": "\u029c", "i": "\u026a", "j": "\u1d0a",
    "k": "\u1d0b", "l": "\u029f", "m": "\u1d0d", "n": "\u0274", "o": "\u1d0f",
    "p": "\u1d18", "q": "\u01eb", "r": "\u0280", "s": "\ua731", "t": "\u1d1b",
    "u": "\u1d1c", "v": "\u1d20", "w": "\u1d21", "x": "x", "y": "\u028f",
    "z": "\u1d22",
}

_UPSIDE_DOWN = {
    "a": "\u0250", "b": "q", "c": "\u0254", "d": "p", "e": "\u01dd", "f": "\u025f",
    "g": "\u0183", "h": "\u0265", "i": "\u1d09", "j": "\u027e", "k": "\u029e",
    "l": "l", "m": "\u026f", "n": "u", "o": "o", "p": "d", "q": "b", "r": "\u0279",
    "s": "s", "t": "\u0287", "u": "n", "v": "\u028c", "w": "\u028d", "x": "x",
    "y": "\u028e", "z": "z",
    "A": "\u2200", "B": "B", "C": "\u0186", "D": "D", "E": "\u018e", "F": "\u2132",
    "G": "\u05e4", "H": "H", "I": "I", "J": "\u017f", "K": "\u029e", "L": "\u05df",
    "M": "W", "N": "N", "O": "O", "P": "\u0500", "Q": "Q", "R": "R", "S": "S",
    "T": "T", "U": "\u2229", "V": "\u039b", "W": "M", "X": "X", "Y": "\u2144", "Z": "Z",
    "0": "0", "1": "\u01d6", "2": "\u1105", "3": "\u0190", "4": "\u3123", "5": "\u03db",
    "6": "9", "7": "\u3125", "8": "8", "9": "6",
    ".": "\u02d9", ",": "'", "?": "\u00bf", "!": "\u00a1", "(": ")", ")": "(",
    "[": "]", "]": "[", "{": "}", "}": "{", "<": ">", ">": "<", "'": ",", '"': "\u201e",
}

_ARABIC = "\u0600\u06ff"


def _is_arabic(ch):
    return "\u0600" <= ch <= "\u06ff"


def _is_latin(ch):
    return ("a" <= ch <= "z") or ("A" <= ch <= "Z")


def _map(text, table, allow=None):
    out = []
    for ch in text:
        low = ch.lower()
        if low in table and (allow is None or allow(ch)):
            out.append(table[low])
        else:
            out.append(ch)
    return "".join(out)


def _math_alnum(text, lower_base, upper_base, digit_base):
    out = []
    for ch in text:
        o = ord(ch)
        if "a" <= ch <= "z":
            out.append(chr(lower_base + o - ord("a")))
        elif "A" <= ch <= "Z":
            out.append(chr(upper_base + o - ord("A")))
        elif digit_base and "0" <= ch <= "9":
            out.append(chr(digit_base + o - ord("0")))
        else:
            out.append(ch)
    return "".join(out)


def _circled(text, filled):
    out = []
    for ch in text:
        o = ord(ch)
        if "a" <= ch <= "z":
            out.append(chr((0x24B6 if filled else 0x24D0) + o - ord("a")))
        elif "A" <= ch <= "Z":
            out.append(chr(0x24B6 + o - ord("A")))
        elif "1" <= ch <= "9":
            out.append(chr(0x2460 + o - ord("1")))
        elif ch == "0":
            out.append("\u24ea")
        else:
            out.append(ch)
    return "".join(out)


def _squared(text):
    out = []
    for ch in text:
        if "a" <= ch <= "z":
            out.append(chr(0x1F130 + ord(ch) - ord("a")))
        elif "A" <= ch <= "Z":
            out.append(chr(0x1F130 + ord(ch) - ord("A")))
        else:
            out.append(ch)
    return "".join(out)


def _fullwidth(text):
    if not any(0x21 <= ord(ch) <= 0x7E for ch in text):
        return text
    out = []
    for ch in text:
        o = ord(ch)
        if 0x21 <= o <= 0x7E:
            out.append(chr(o + 0xFEE0))
        elif ch == " ":
            out.append("\u3000")
        else:
            out.append(ch)
    return "".join(out)


def _has_arabic(text):
    return any(_is_arabic(ch) for ch in text)


def _is_mark(ch):
    return "\u064b" <= ch <= "\u065f" or ch == "\u0670" or "\u06d6" <= ch <= "\u06ed"


def _combine(text, mark):
    """يضع علامة مركبة بعد الحروف اللاتينية والأرقام فقط (العربية تتكسر بها)."""
    out = []
    for ch in text:
        out.append(ch)
        if _is_latin(ch) or ch.isdigit():
            out.append(mark)
    return "".join(out)


def tatweel(text):
    """تطويل: كشط الحروف العربية بخط الكشيدة حيث تتصل."""
    out = []
    n = len(text)
    for i, ch in enumerate(text):
        out.append(ch)
        if _is_arabic(ch) and ch not in _NO_FORWARD and ch != TATWEEL:
            nxt = text[i + 1] if i + 1 < n else ""
            if nxt and (_is_arabic(nxt) or nxt == TATWEEL) and not _is_mark(nxt):
                out.append(TATWEEL * 2)
    return "".join(out)


def _spaced(text):
    return " ".join(ch for ch in text if ch != " ")


def _reverse(text):
    if _has_arabic(text):
        return text
    return text[::-1]


def _upside(text):
    if _has_arabic(text):
        return text
    mapped = "".join(_UPSIDE_DOWN.get(ch, ch) for ch in text)
    return mapped[::-1]


def _frame(prefix, suffix):
    return lambda text: prefix + text + suffix


STYLES = [
    # ---- عربي ----
    ("tatweel", "تطويل", "ar", tatweel),
    ("tatweel_frame", "تطويل بإطار", "ar",
     lambda t: "\ufd3f" + tatweel(t) + "\ufd3e"),
    ("ar_classic", "إطار كلاسيكي", "ar", _frame("\ufd3f", "\ufd3e")),
    ("ar_classic_rev", "إطار معكوس", "ar", _frame("\ufd3e", "\ufd3f")),
    ("ar_star", "نجمة عربية", "ar", _frame("\u06de ", " \u06de")),
    ("ar_ornate", "زخرفة فاخرة", "ar", _frame("\ufd3f\u06de ", " \u06de\ufd3e")),
    ("ar_quran", "زخرفة مصحفية", "ar", _frame("\u06e9 ", " \u06e9")),
    ("ar_flower", "زهرة عربية", "ar", _frame("\u2740 ", " \u2740")),
    # ---- إنجليزي ----
    ("small_caps", "حروف صغيرة", "en",
     lambda t: "".join(_SMALL_CAPS.get(ch.lower(), ch) for ch in t)),
    ("circled", "دوائر", "en", lambda t: _circled(t, False)),
    ("circled_fill", "دوائر ممتلئة", "en", lambda t: _circled(t, True)),
    ("squared", "مربعات", "en", _squared),
    ("bold_sans", "خط عريض", "en",
     lambda t: _math_alnum(t, 0x1D5EE, 0x1D5D4, 0x1D7EC)),
    ("bold_serif", "عريض كلاسيكي", "en",
     lambda t: _math_alnum(t, 0x1D41A, 0x1D400, 0x1D7CE)),
    ("mono", "آلة كاتبة", "en",
     lambda t: _math_alnum(t, 0x1D68A, 0x1D670, 0x1D7F6)),
    ("bold_italic", "عريض مائل", "en",
     lambda t: _math_alnum(t, 0x1D482, 0x1D468, 0)),
    ("fullwidth", "حروف واسعة", "en", _fullwidth),
    ("upside", "مقلوب", "en", _upside),
    ("reversed", "معكوس", "en", _reverse),
    ("strike", "مشطوب", "en", lambda t: _combine(t, "\u0336")),
    ("underline", "تحته خط", "en", lambda t: _combine(t, "\u0332")),
    ("slash", "مشطوب مائل", "en", lambda t: _combine(t, "\u0338")),
    ("spaced", "متباعد", "en", _spaced),
    # ---- رموز ----
    ("sym_star4", "نجوم", "sym", _frame("\u2726 ", " \u2726")),
    ("sym_star_out", "نجوم مفرغة", "sym", _frame("\u2727 ", " \u2727")),
    ("sym_star_mix", "نجمة وقوس", "sym", _frame("\u2605\u5f61 ", " \u5f61\u2605")),
    ("sym_corner", "أقواس يابانية", "sym", _frame("\u300c", "\u300d")),
    ("sym_black", "أقواس سوداء", "sym", _frame("\u3010", "\u3011")),
    ("sym_tibetan", "زخرفة تبتية", "sym", _frame("\u0f3a ", " \u0f3b")),
    ("sym_wave", "موجة مزخرفة", "sym", _frame("\ua9c1 ", " \ua9c2")),
    ("sym_stars_arms", "أذرع النجمة", "sym", _frame("\u2570\u2606 ", " \u2606\u256e")),
    ("sym_flower", "زهور", "sym", _frame("\u273f ", " \u273f")),
    ("sym_diamond", "معينات", "sym", _frame("\u2748 ", " \u2748")),
    ("sym_guillemet", "أقواس فرنسية", "sym", _frame("\u00ab ", " \u00bb")),
    ("sym_sparkle", "لمعة", "sym", _frame("\u2727\uff65\uff9f ", " \uff9f\uff65\u2727")),
    ("sym_heart", "قلب", "sym", _frame("\u2661 ", " \u2661")),
    ("sym_blocks", "مربعات جانبية", "sym", _frame("\u2591 ", " \u2591")),
    ("sym_arrow", "أسهم", "sym", _frame("\u25b8 ", " \u25c2")),
]


def decorate(text):
    """يرجع JSON: قائمة الأشكال التي تغيّر النص فعلاً."""
    text = (text or "").strip()
    if not text:
        return json.dumps([], ensure_ascii=False)
    out = []
    seen = set()
    for sid, label, cat, fn in STYLES:
        try:
            value = fn(text)
        except Exception:
            continue
        if not value or value == text or value in seen:
            continue
        seen.add(value)
        out.append({"id": sid, "label": label, "cat": cat, "text": value})
    return json.dumps(out, ensure_ascii=False)


def count():
    return json.dumps(len(STYLES))
