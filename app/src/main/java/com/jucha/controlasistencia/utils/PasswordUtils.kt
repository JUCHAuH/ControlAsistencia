package com.jucha.controlasistencia.utils

import java.security.MessageDigest

object PasswordUtils {
    fun sha256(text: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val bytes = md.digest(text.toByteArray())
        return bytes.joinToString(separator = "") { b -> "%02x".format(b) }
    }
}
