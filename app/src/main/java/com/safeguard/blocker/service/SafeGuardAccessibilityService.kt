package com.safeguard.blocker.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.safeguard.blocker.core.KeywordRepository
import com.safeguard.blocker.core.LockManager
import com.safeguard.blocker.core.TextNormalizer
import com.safeguard.blocker.ui.BlockedActivity
import java.util.ArrayDeque

class SafeGuardAccessibilityService : AccessibilityService() {

    private lateinit var repository: KeywordRepository
    private lateinit var lockManager: LockManager

    private var lastScanTimeMs = 0L
    private var lastBlockTimeMs = 0L
    private val recentBlockTimestamps = ArrayDeque<Long>()

    companion object {
        private const val SCAN_THROTTLE_MS = 220L
        private const val BLOCK_COOLDOWN_MS = 400L
        private const val STRIKE_WINDOW_MS = 2 * 60 * 1000L
        private const val MAX_TREE_DEPTH = 12
        private const val MAX_NODES_VISITED = 130

        private val SETTINGS_PACKAGES = setOf(
            "com.android.settings",
            "com.miui.securitycenter",
            "com.google.android.packageinstaller",
            "com.android.packageinstaller"
        )

        private val TAMPER_INDICATORS = setOf(
            "حارس الشاشه",
            "safeguard",
            "امكانيه الوصول",
            "accessibility",
            "الغاء التثبيت",
            "uninstall",
            "فرض الايقاف",
            "force stop",
            "مسح البيانات",
            "clear data",
            "مسؤولو الجهاز",
            "device admin",
            "التاريخ والوقت",
            "date and time"
        )
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        repository = KeywordRepository(applicationContext)
        lockManager = LockManager(applicationContext)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (!repository.isProtectionEnabled()) return

        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) return
        if (pkg in repository.getExcludedApps()) return

        val now = SystemClock.elapsedRealtime()
        if (now - lastBlockTimeMs < BLOCK_COOLDOWN_MS) return

        val eventText = event.text?.joinToString(" ") ?: ""
        if (eventText.isNotBlank()) {
            val keywords = repository.getKeywords()
            if (TextNormalizer.containsBlockedKeyword(eventText, keywords) != null) {
                triggerBlock(reason = "keyword")
                return
            }
        }

        val isWindowSwitch = event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
        if (!isWindowSwitch && (now - lastScanTimeMs < SCAN_THROTTLE_MS)) return
        lastScanTimeMs = now

        val root = rootInActiveWindow ?: return

        if (pkg in SETTINGS_PACKAGES &&
            repository.isSettingsGuardEnabled() &&
            lockManager.isSettingsLocked()
        ) {
            if (containsAnyIndicator(root, TAMPER_INDICATORS)) {
                triggerBlock(reason = "settings_guard")
                return
            }
            return
        }

        val keywords = repository.getKeywords()
        if (scanNodeTreeForKeywords(root, keywords)) {
            triggerBlock(reason = "keyword")
        }
    }

    private fun scanNodeTreeForKeywords(
        root: AccessibilityNodeInfo,
        keywords: Set<String>
    ): Boolean {
        var visited = 0
        val stack = ArrayDeque<Pair<AccessibilityNodeInfo, Int>>()
        stack.addLast(root to 0)

        while (stack.isNotEmpty() && visited < MAX_NODES_VISITED) {
            val (node, depth) = stack.removeLast()
            visited++

            val nodeText = node.text?.toString()
            if (!nodeText.isNullOrBlank() &&
                TextNormalizer.containsBlockedKeyword(nodeText, keywords) != null
            ) {
                return true
            }

            val contentDesc = node.contentDescription?.toString()
            if (!contentDesc.isNullOrBlank() &&
                TextNormalizer.containsBlockedKeyword(contentDesc, keywords) != null
            ) {
                return true
            }

            if (depth < MAX_TREE_DEPTH) {
                for (i in 0 until node.childCount) {
                    val child = node.getChild(i) ?: continue
                    stack.addLast(child to (depth + 1))
                }
            }
        }
        return false
    }

    private fun containsAnyIndicator(
        root: AccessibilityNodeInfo,
        indicators: Set<String>
    ): Boolean {
        var visited = 0
        val stack = ArrayDeque<Pair<AccessibilityNodeInfo, Int>>()
        stack.addLast(root to 0)

        while (stack.isNotEmpty() && visited < MAX_NODES_VISITED) {
            val (node, depth) = stack.removeLast()
            visited++

            val normalized = TextNormalizer.normalize(
                "${node.text ?: ""} ${node.contentDescription ?: ""}"
            )
            if (normalized.isNotBlank()) {
                for (indicator in indicators) {
                    if (normalized.contains(indicator)) return true
                }
            }

            if (depth < MAX_TREE_DEPTH) {
                for (i in 0 until node.childCount) {
                    val child = node.getChild(i) ?: continue
                    stack.addLast(child to (depth + 1))
                }
            }
        }
        return false
    }

    private fun triggerBlock(reason: String) {
        val now = SystemClock.elapsedRealtime()
        lastBlockTimeMs = now

        while (recentBlockTimestamps.isNotEmpty() &&
            now - recentBlockTimestamps.first() > STRIKE_WINDOW_MS
        ) {
            recentBlockTimestamps.removeFirst()
        }
        recentBlockTimestamps.addLast(now)
        val cooldownSeconds = if (recentBlockTimestamps.size >= 3) 30 else 0

        performGlobalAction(GLOBAL_ACTION_BACK)
        performGlobalAction(GLOBAL_ACTION_HOME)

        val intent = Intent(this, BlockedActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(BlockedActivity.EXTRA_REASON, reason)
            putExtra(BlockedActivity.EXTRA_COOLDOWN_SEC, cooldownSeconds)
        }
        startActivity(intent)
    }

    override fun onInterrupt() {}
}
