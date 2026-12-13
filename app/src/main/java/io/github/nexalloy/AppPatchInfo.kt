package io.github.nexalloy

import io.github.nexalloy.hoodles.morphe.alltrails.AllTrailsPatches
import io.github.nexalloy.v4n1x.morphe.soundcloud.SoundCloudPatches
import io.github.nexalloy.morphe.music.YTMusicPatches
import io.github.nexalloy.morphe.reddit.RedditPatches
import io.github.nexalloy.morphe.newx.NewXPatches
import io.github.nexalloy.morphe.youtube.YouTubePatches
import io.github.nexalloy.revanced.googlephotos.GooglePhotosPatches
import io.github.nexalloy.revanced.meta.MetaPatches
import io.github.nexalloy.rushiranpise.morphe.adguard.AdGuardPatches
import io.github.nexalloy.rushiranpise.morphe.sdmaidse.SdMaidSePatches
import io.github.nexalloy.rushiranpise.morphe.mangaplus.MangaPlusPatches
import io.github.nexalloy.sysadmindoc.hushfeed.tiktok.TikTokPatches
import io.github.nexalloy.revanced.photomath.PhotomathPatches
import io.github.nexalloy.revanced.strava.StravaPatches
import io.github.nexalloy.v4n1x.morphe.soundcloud.shared.Constants.PACKAGE_NAME as SOUNDCLOUD_PACKAGE_NAME
import io.github.nexalloy.epxec.morphe.haloreelspro.HaloReelsProPatches
import io.github.nexalloy.epxec.morphe.freereels.FreeReelsPatches
import io.github.nexalloy.kveld9.morphe.capcut.CapCutPatches
import io.github.nexalloy.heval99.morphe.truecaller.TruecallerPatches

internal const val YOUTUBE_PACKAGE_NAME = "com.google.android.youtube"

// Latest experimental Morphe targets and the latest supported Piko NewX target.
private const val YOUTUBE_SUPPORTED_VERSION = "21.49.127-SECONDARY"
private const val YOUTUBE_MUSIC_SUPPORTED_VERSION = "9.49.53"
private const val REDDIT_SUPPORTED_VERSION = "2026.50.0"
private const val X_SUPPORTED_VERSION = "12.50.0-prod.01"

class AppPatchInfo(
    val appName: String,
    val packageName: String,
    val patches: Array<Patch>,
    val supportedVersion: String? = null,
)

val appPatchConfigurations: List<AppPatchInfo> = listOf(
    AppPatchInfo("AdGuard", "com.adguard.android", AdGuardPatches),
    AppPatchInfo("SD Maid SE", "eu.darken.sdmse", SdMaidSePatches),
    AppPatchInfo("MANGA Plus", "jp.co.shueisha.mangaplus", MangaPlusPatches),
    AppPatchInfo("TikTok", "com.zhiliaoapp.musically", TikTokPatches),
    AppPatchInfo("TikTok (Asia)", "com.ss.android.ugc.trill", TikTokPatches),
    AppPatchInfo("YouTube", YOUTUBE_PACKAGE_NAME, YouTubePatches, YOUTUBE_SUPPORTED_VERSION),
    AppPatchInfo("YT Music", "com.google.android.apps.youtube.music", YTMusicPatches, YOUTUBE_MUSIC_SUPPORTED_VERSION),
    AppPatchInfo("Reddit", "com.reddit.frontpage", RedditPatches, REDDIT_SUPPORTED_VERSION),
    AppPatchInfo("Google Photos", "com.google.android.apps.photos", GooglePhotosPatches),
    AppPatchInfo("Photomath", "com.microblink.photomath", PhotomathPatches),
    AppPatchInfo("Instagram", "com.instagram.android", MetaPatches),
    AppPatchInfo("Threads", "com.instagram.barcelona", MetaPatches),
    AppPatchInfo("Strava", "com.strava", StravaPatches),
    AppPatchInfo("AllTrails", "com.alltrails.alltrails", AllTrailsPatches),
    AppPatchInfo("SoundCloud", SOUNDCLOUD_PACKAGE_NAME, SoundCloudPatches),
    AppPatchInfo("X", "com.twitter.android", NewXPatches, X_SUPPORTED_VERSION),
    AppPatchInfo("Halo Reels Pro", "com.halo.reels.movie.fast.pro", HaloReelsProPatches),
    AppPatchInfo("FreeReels", "com.freereels.app", FreeReelsPatches),
    AppPatchInfo("CapCut", "com.lemon.lvoverseas", CapCutPatches),
    AppPatchInfo("Truecaller", "com.truecaller", TruecallerPatches),
)

internal val appPatchesByPackage: Map<String, AppPatchInfo> =
    appPatchConfigurations.associateBy { it.packageName }
