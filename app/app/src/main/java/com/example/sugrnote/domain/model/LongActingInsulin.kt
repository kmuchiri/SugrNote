package com.example.sugrnote.domain.model

enum class LongActingInsulin(val displayLabel: String) {
    LANTUS("Lantus"),
    TRESIBA("Tresiba");

    companion object {
        fun fromStoredName(name: String?): LongActingInsulin? =
            name?.let { entries.firstOrNull { entry -> entry.name == it } }
    }
}
