package com.example.nexora.termux

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import com.example.nexora.core.SystemUtils

enum class CommandRisk { SAFE, REVIEW, HIGH_RISK }

data class CommandValidation(
    val risk: CommandRisk,
    val reason: String
)

data class TermuxTemplate(
    val title: String,
    val category: String,
    val command: String,
    val description: String
)

object TermuxBridge {
    const val TERMUX_PACKAGE = "com.termux"

    val templates = listOf(
        TermuxTemplate(
            title = "Start FastAPI Server",
            category = "FastAPI",
            command = "uvicorn app.main:app --host 127.0.0.1 --port 8000 --reload",
            description = "Runs optional Bhabona Ai local backend on localhost:8000."
        ),
        TermuxTemplate(
            title = "Git Status & Log",
            category = "Git",
            command = "git status -sb && git log --oneline -5",
            description = "Shows repository changes and latest commits."
        ),
        TermuxTemplate(
            title = "Clone GitHub Repo",
            category = "Git",
            command = "git clone https://github.com/USERNAME/REPO.git",
            description = "Clones a public or authorized repository into Termux."
        ),
        TermuxTemplate(
            title = "Python Environment Check",
            category = "Python",
            command = "python3 --version && pip list --outdated",
            description = "Checks installed Python version and outdated packages."
        ),
        TermuxTemplate(
            title = "Install FastAPI Deps",
            category = "Python",
            command = "pip install fastapi uvicorn pydantic httpx",
            description = "Installs lightweight backend packages (rootless)."
        ),
        TermuxTemplate(
            title = "Project Disk Check",
            category = "Shell",
            command = "ls -la && du -sh *",
            description = "Inspects project folder contents and sizes."
        )
    )

    private val highRiskPatterns = listOf(
        Regex("\\brm\\s+-[a-zA-Z]*r[a-zA-Z]*f?\\b"),
        Regex("\\brm\\s+-rf\\b"),
        Regex("\\bmkfs\\b"),
        Regex("\\bdd\\s+if="),
        Regex("\\bsudo\\b"),
        Regex("\\bsu\\b"),
        Regex(":\\(\\)\\{"),
        Regex(">\\s*/dev/"),
        Regex("\\bchmod\\s+777\\b"),
        Regex("\\bshutdown\\b|\\breboot\\b")
    )

    private val reviewPatterns = listOf(
        Regex("\\brm\\b"),
        Regex("\\bmv\\b"),
        Regex("\\bpip\\s+uninstall\\b"),
        Regex("\\bgit\\s+push\\s+--force\\b|\\bgit\\s+reset\\s+--hard\\b"),
        Regex("\\bcurl\\b.*\\|\\s*(sh|bash)"),
        Regex("\\bwget\\b.*\\|\\s*(sh|bash)"),
        Regex("\\bchmod\\b|\\bchown\\b")
    )

    fun validateCommand(command: String): CommandValidation {
        val trimmed = command.trim()
        if (trimmed.isEmpty()) {
            return CommandValidation(CommandRisk.REVIEW, "Command is empty.")
        }
        if (highRiskPatterns.any { it.containsMatchIn(trimmed) }) {
            return CommandValidation(
                CommandRisk.HIGH_RISK,
                "Potentially destructive or privileged command detected. Bhabona Ai will never auto-execute this without explicit approval."
            )
        }
        if (reviewPatterns.any { it.containsMatchIn(trimmed) }) {
            return CommandValidation(
                CommandRisk.REVIEW,
                "Modifies files, git history, or pipes network input. Review carefully before running in Termux."
            )
        }
        return CommandValidation(CommandRisk.SAFE, "Read-only or standard rootless development command.")
    }

    fun isTermuxInstalled(context: Context): Boolean {
        return context.packageManager.getLaunchIntentForPackage(TERMUX_PACKAGE) != null
    }

    fun copyToClipboard(context: Context, command: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Bhabona Ai Termux Command", command))
    }

    fun openTermux(context: Context, commandToShare: String? = null): Result<String> {
        if (!commandToShare.isNullOrBlank()) {
            copyToClipboard(context, commandToShare)
        }
        return if (SystemUtils.launchAppByPackage(context, TERMUX_PACKAGE)) {
            Result.success(
                if (commandToShare.isNullOrBlank()) "Termux opened."
                else "Command copied & Termux opened. Paste to run rootlessly."
            )
        } else {
            if (!commandToShare.isNullOrBlank()) {
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, commandToShare)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(Intent.createChooser(share, "Send command to terminal").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            Result.failure(
                IllegalStateException("Termux is not installed. Command was copied to your clipboard.")
            )
        }
    }
}
