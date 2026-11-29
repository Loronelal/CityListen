package com.citylisten.data.text

/**
 * Minimal Russian-to-Latin transliteration for English UI text.
 *
 * OSM and Nominatim often have no English name for a street or a small
 * monument. Showing Cyrillic in an otherwise English screen is a visible
 * language leak, so English mode transliterates the remaining proper names.
 * This is not a translation: it only makes them readable in Latin letters.
 */
fun String.hasCyrillic(): Boolean = any { it in '\u0400'..'\u04FF' }

fun String.transliterateCyrillic(): String {
    if (!hasCyrillic()) return this
    val result = StringBuilder(length)
    for (char in this) {
        result.append(
            when (char) {
                'а' -> "a"
                'б' -> "b"
                'в' -> "v"
                'г' -> "g"
                'д' -> "d"
                'е' -> "e"
                'ё' -> "e"
                'ж' -> "zh"
                'з' -> "z"
                'и' -> "i"
                'й' -> "y"
                'к' -> "k"
                'л' -> "l"
                'м' -> "m"
                'н' -> "n"
                'о' -> "o"
                'п' -> "p"
                'р' -> "r"
                'с' -> "s"
                'т' -> "t"
                'у' -> "u"
                'ф' -> "f"
                'х' -> "kh"
                'ц' -> "ts"
                'ч' -> "ch"
                'ш' -> "sh"
                'щ' -> "shch"
                'ъ' -> ""
                'ы' -> "y"
                'ь' -> ""
                'э' -> "e"
                'ю' -> "yu"
                'я' -> "ya"
                'А' -> "A"
                'Б' -> "B"
                'В' -> "V"
                'Г' -> "G"
                'Д' -> "D"
                'Е' -> "E"
                'Ё' -> "E"
                'Ж' -> "Zh"
                'З' -> "Z"
                'И' -> "I"
                'Й' -> "Y"
                'К' -> "K"
                'Л' -> "L"
                'М' -> "M"
                'Н' -> "N"
                'О' -> "O"
                'П' -> "P"
                'Р' -> "R"
                'С' -> "S"
                'Т' -> "T"
                'У' -> "U"
                'Ф' -> "F"
                'Х' -> "Kh"
                'Ц' -> "Ts"
                'Ч' -> "Ch"
                'Ш' -> "Sh"
                'Щ' -> "Shch"
                'Ъ' -> ""
                'Ы' -> "Y"
                'Ь' -> ""
                'Э' -> "E"
                'Ю' -> "Yu"
                'Я' -> "Ya"
                'і' -> "i"
                'ї' -> "yi"
                'є' -> "ye"
                'ґ' -> "g"
                'І' -> "I"
                'Ї' -> "Yi"
                'Є' -> "Ye"
                'Ґ' -> "G"
                else -> char.toString()
            }
        )
    }
    return result.toString()
}
