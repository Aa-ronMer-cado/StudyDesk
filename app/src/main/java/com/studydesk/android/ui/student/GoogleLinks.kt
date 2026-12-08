package com.studydesk.android.ui.student

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.studydesk.android.R
import java.net.URI

private val meetingPath = Regex("/(?:[a-z]{3}-[a-z]{4}-[a-z]{3}|lookup/[a-zA-Z0-9_-]+)/?")

internal fun googleLink(value: String?, meet: Boolean = false): String? {
    val url = try {
        URI(value ?: return null)
    } catch (_: java.net.URISyntaxException) {
        return null
    }
    val host = if (meet) "meet.google.com" else "classroom.google.com"
    return value.takeIf {
        url.scheme.equals("https", true) && url.host.equals(host, true) &&
            url.userInfo == null && url.port in listOf(-1, 443) &&
            (!meet || meetingPath.matches(url.path.orEmpty()))
    }
}

internal fun Context.openLink(url: String) {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, R.string.no_link_handler, Toast.LENGTH_SHORT).show()
    }
}
