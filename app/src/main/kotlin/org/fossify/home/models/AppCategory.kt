package org.fossify.home.models

import android.content.pm.ApplicationInfo
import org.fossify.home.R

enum class AppCategory(val label: Int, vararg val keywords: String) {
    GAMES(R.string.library_games, "game", "games", "chess", "sudoku"),
    AUDIO(R.string.library_audio, "music", "spotify", "podcast", "podcasts", "soundcloud", "audioplayer"),
    VIDEO(R.string.library_video, "video", "youtube", "netflix", "vlc", "videoplayer"),
    IMAGES(R.string.library_images, "photos", "camera", "gallery", "gallery3d"),
    SOCIAL(R.string.library_social, "whatsapp", "telegram", "signal", "messaging", "messages", "instagram",
        "facebook", "discord", "twitter", "snapchat", "messenger", "sms", "textsecure"),
    NEWS(R.string.library_news, "news", "rss", "feedly"),
    MAPS(R.string.library_maps, "maps", "navigation", "uber", "osmand"),
    WORK(R.string.library_work, "mail", "gmail", "gm", "calendar", "notes", "docs", "office", "tasks", "outlook"),
    ACCESSIBILITY(R.string.library_accessibility, "talkback"),
    WEB(R.string.library_web, "browser", "chrome", "firefox", "brave", "duckduckgo", "opera"),
    TOOLS(R.string.library_tools, "settings", "calculator", "clock", "deskclock", "files", "filemanager",
        "contacts", "phone", "dialer", "calculator2", "documentsui", "filemanagerpro", "flashlight"),
    OTHER(R.string.library_other);

    companion object {
        fun classify(category: Int, packageName: String, title: String): AppCategory = when (category) {
            ApplicationInfo.CATEGORY_GAME -> GAMES
            ApplicationInfo.CATEGORY_AUDIO -> AUDIO
            ApplicationInfo.CATEGORY_VIDEO -> VIDEO
            ApplicationInfo.CATEGORY_IMAGE -> IMAGES
            ApplicationInfo.CATEGORY_SOCIAL -> SOCIAL
            ApplicationInfo.CATEGORY_NEWS -> NEWS
            ApplicationInfo.CATEGORY_MAPS -> MAPS
            ApplicationInfo.CATEGORY_PRODUCTIVITY -> WORK
            ApplicationInfo.CATEGORY_ACCESSIBILITY -> ACCESSIBILITY
            else -> {
                val words = (packageName + " " + title).lowercase().split('.', ' ', '-', '_')
                entries.firstOrNull { it.keywords.any(words::contains) } ?: OTHER
            }
        }
    }
}

enum class DrawerMode { GRID, LIST, LIBRARY }
