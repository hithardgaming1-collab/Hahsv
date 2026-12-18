package com.example.nova

import android.content.Intent
import com.example.nova.shield.ShieldActivity

/**
 * Voice commands for Dragon Shield. Nova opens the scanner; the scan itself runs on screen, because
 * it needs a link or file and asks before it uploads anything.
 */
object ShieldSkill : Skill {
    override fun handle(q: String, a: AssistantContext): Reply? {
        val clipboard = q.has(
            "scan the link i copied", "scan the link", "scan this link", "scan the copied link",
            "scan my clipboard", "scan the clipboard", "check the link i copied", "scan the download"
        )
        if (clipboard) {
            val ok = a.launch(Intent(a.app, ShieldActivity::class.java).putExtra(ShieldActivity.EXTRA_CLIPBOARD, true))
            return Reply(if (ok) "Opening Dragon Shield. I'll scan the link you copied." else "I couldn't open Dragon Shield.")
        }
        val open = q.has(
            "open dragon shield", "dragon shield", "open shield", "scan an apk", "scan apk", "scan an app",
            "scan for viruses", "virus scan", "check an app for viruses", "scan a file"
        )
        if (open) {
            val ok = a.launch(Intent(a.app, ShieldActivity::class.java))
            return Reply(if (ok) "Opening Dragon Shield." else "I couldn't open Dragon Shield.")
        }
        return null
    }
}
