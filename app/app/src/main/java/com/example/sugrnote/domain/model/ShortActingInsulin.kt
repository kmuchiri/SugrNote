package com.example.sugrnote.domain.model

enum class ShortActingInsulin(val displayLabel: String) {
    NOVORAPID("NovoRapid"),
    FIASP("Fiasp"),
    HUMALOG("Humalog");

    companion object {
        fun fromStoredName(name: String?): ShortActingInsulin? =
            name?.let { entries.firstOrNull { entry -> entry.name == it } }
    }
}
