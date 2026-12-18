package com.rukinpavel.wordlyapp.core.model

enum class Language(val code: String, val keyboardRows: List<String>) {
    EN("en", listOf("QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM")),
    RU("ru", listOf("ЙЦУКЕНГШЩЗХЪ", "ФЫВАПРОЛДЖЭ", "ЯЧСМИТЬБЮ")),
    UK("uk", listOf("ЙЦУКЕНГШЩЗХЇ", "ФІВАПРОЛДЖЄҐ", "ЯЧСМИТЬБЮ")),
    DE("de", listOf("QWERTZUIOPÜ", "ASDFGHJKLÖÄ", "YXCVBNM")),
    FR("fr", listOf("AZERTYUIOP", "QSDFGHJKLM", "WXCVBN")),
    ES("es", listOf("QWERTYUIOP", "ASDFGHJKLÑ", "ZXCVBNM")),
    IT("it", listOf("QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM")),
    PL("pl", listOf("QWERTYUIOP", "ASDFGHJKLŁ", "ZXCVBNM", "ĄĆĘŃÓŚŹŻ")),
    ;

    companion object {
        fun fromCode(code: String): Language = entries.find { it.code == code } ?: EN

        fun getSystemLanguage(): Language =
            fromCode(
                java.util.Locale
                    .getDefault()
                    .language,
            )
    }
}
