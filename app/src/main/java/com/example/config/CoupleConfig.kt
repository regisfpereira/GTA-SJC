package com.example.config

import java.util.Locale

object CoupleConfig {
    const val EMAIL_A = "regisfpereira@yahoo.com.br"
    const val EMAIL_B = "xeniainara@gmail.com"
    const val DEFAULT_NAME_A = "Régis"
    const val DEFAULT_NAME_B = "Inara"

    fun resolveSlot(email: String?, isEmailVerified: Boolean = true): String? {
        if (!isEmailVerified) return null
        return when (email?.trim()?.lowercase(Locale.ROOT)) {
            EMAIL_A -> "a"
            EMAIL_B -> "b"
            else -> null
        }
    }

    fun defaultNameFor(slot: String): String =
        if (slot == "a") DEFAULT_NAME_A else DEFAULT_NAME_B
}
