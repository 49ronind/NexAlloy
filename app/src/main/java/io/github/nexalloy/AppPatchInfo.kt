package io.github.nexalloy

import android.content.Context
import io.github.nexalloy.hoodles.morphe.alltrails.AllTrailsPatches
import io.github.nexalloy.morphe.music.YTMusicPatches
import io.github.nexalloy.morphe.newx.NewXPatches
import io.github.nexalloy.morphe.reddit.RedditPatches
import io.github.nexalloy.morphe.youtube.YouTubePatches
import io.github.nexalloy.revanced.googlephotos.GooglePhotosPatches
import io.github.nexalloy.revanced.meta.MetaPatches
import io.github.nexalloy.rushiranpise.morphe.sdmaidse.SdMaidSePatches
import io.github.nexalloy.rushiranpise.morphe.mangaplus.MangaPlusPatches
import io.github.nexalloy.sysadmindoc.hushfeed.tiktok.TikTokPatches
import io.github.nexalloy.revanced.photomath.PhotomathPatches
import io.github.nexalloy.revanced.strava.StravaPatches
import io.github.nexalloy.epxec.morphe.haloreelspro.HaloReelsProPatches
import io.github.nexalloy.epxec.morphe.freereels.FreeReelsPatches
import io.github.nexalloy.kveld9.morphe.capcut.CapCutPatches
import io.github.nexalloy.heval99.morphe.truecaller.TruecallerPatches
import io.github.nexalloy.rushiranpise.morphe.dramabox.DramaBoxPatches
import io.github.nexalloy.hxreborn.morphe.terabox.TeraBoxPatches
import io.github.nexalloy.mightymich.morphe.mydrama.MyDramaPatches
import io.github.nexalloy.hxreborn.morphe.tradingview.TradingViewPatches

internal const val YOUTUBE_PACKAGE_NAME = "com.google.android.youtube"

class RecommendedVersions(val stable: String, val experimental: String? = null) {
    fun format(context: Context): String {
        if (experimental == null) return stable
        return context.getString(R.string.recommended_version_pair, stable, experimental)
    }
}

// Latest non-experimental and experimental targets from each Morphe app's shared/Constants.kt.
private val youtubeVersions = RecommendedVersions(stable = "21.35.448", experimental = "21.50.524")
private val musicVersions = RecommendedVersions(stable = "9.35.54", experimental = "9.51.51")
private val redditVersions = RecommendedVersions(stable = "2026.40.0", experimental = "2026.51.0")

// Latest supported Piko NewX target.
private val xVersions = RecommendedVersions(stable = "12.54.2-prod.01")

class AppPatchInfo(
    val appName: String,
    val packageName: String,
    val patches: Array<Patch>,
    val supportedVersion: RecommendedVersions? = null,
)

val appPatchConfigurations: List<AppPatchInfo> = listOf(
    AppPatchInfo("SD Maid SE", "eu.darken.sdmse", SdMaidSePatches),
    AppPatchInfo("MANGA Plus", "jp.co.shueisha.mangaplus", MangaPlusPatches),
    AppPatchInfo("TikTok", "com.zhiliaoapp.musically", TikTokPatches),
    AppPatchInfo("TikTok (Asia)", "com.ss.android.ugc.trill", TikTokPatches),
    AppPatchInfo("YouTube", YOUTUBE_PACKAGE_NAME, YouTubePatches, youtubeVersions),
    AppPatchInfo("YT Music", "com.google.android.apps.youtube.music", YTMusicPatches, musicVersions),
    AppPatchInfo("Reddit", "com.reddit.frontpage", RedditPatches, redditVersions),
    AppPatchInfo("Google Photos", "com.google.android.apps.photos", GooglePhotosPatches),
    AppPatchInfo("Photomath", "com.microblink.photomath", PhotomathPatches),
    AppPatchInfo("Instagram", "com.instagram.android", MetaPatches),
    AppPatchInfo("Threads", "com.instagram.barcelona", MetaPatches),
    AppPatchInfo("Strava", "com.strava", StravaPatches),
    AppPatchInfo("AllTrails", "com.alltrails.alltrails", AllTrailsPatches),
    AppPatchInfo("X", "com.twitter.android", NewXPatches, xVersions),
    AppPatchInfo("Halo Reels Pro", "com.halo.reels.movie.fast.pro", HaloReelsProPatches),
    AppPatchInfo("FreeReels", "com.freereels.app", FreeReelsPatches),
    AppPatchInfo("CapCut", "com.lemon.lvoverseas", CapCutPatches),
    AppPatchInfo("Truecaller", "com.truecaller", TruecallerPatches),
    AppPatchInfo("DramaBox", "com.storymatrix.drama", DramaBoxPatches),
    AppPatchInfo("TeraBox", "com.dubox.drive", TeraBoxPatches),
    AppPatchInfo("My Drama", "com.dashdramas", MyDramaPatches),
    AppPatchInfo("TradingView", "com.tradingview.tradingviewapp", TradingViewPatches),
)

internal val appPatchesByPackage: Map<String, AppPatchInfo> =
    appPatchConfigurations.associateBy { it.packageName }
