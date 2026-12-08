package io.github.nexalloy

import io.github.nexalloy.hoodles.morphe.alltrails.AllTrailsPatches
import io.github.nexalloy.v4n1x.morphe.soundcloud.SoundCloudPatches
import io.github.nexalloy.morphe.music.YTMusicPatches
import io.github.nexalloy.morphe.reddit.RedditPatches
import io.github.nexalloy.morphe.newx.NewXPatches
import io.github.nexalloy.morphe.youtube.YouTubePatches
import io.github.nexalloy.revanced.googlephotos.GooglePhotosPatches
import io.github.nexalloy.revanced.meta.MetaPatches
import io.github.nexalloy.okish.morphe.moviebox.MovieBoxPatches
import io.github.nexalloy.rushiranpise.morphe.dramabox.DramaBoxPatches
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

class AppPatchInfo(
    val appName: String,
    val packageName: String,
    val patches: Array<Patch>,
)

val appPatchConfigurations: List<AppPatchInfo> = listOf(
    AppPatchInfo("MovieBox", "com.community.oneroom", MovieBoxPatches),
    AppPatchInfo("DramaBox", "com.storymatrix.drama", DramaBoxPatches),
    AppPatchInfo("AdGuard", "com.adguard.android", AdGuardPatches),
    AppPatchInfo("SD Maid SE", "eu.darken.sdmse", SdMaidSePatches),
    AppPatchInfo("MANGA Plus", "jp.co.shueisha.mangaplus", MangaPlusPatches),
    AppPatchInfo("TikTok", "com.zhiliaoapp.musically", TikTokPatches),
    AppPatchInfo("YouTube", "com.google.android.youtube", YouTubePatches),
    AppPatchInfo("YT Music", "com.google.android.apps.youtube.music", YTMusicPatches),
    AppPatchInfo("Reddit", "com.reddit.frontpage", RedditPatches),
    AppPatchInfo("Google Photos", "com.google.android.apps.photos", GooglePhotosPatches),
    AppPatchInfo("Photomath", "com.microblink.photomath", PhotomathPatches),
    AppPatchInfo("Instagram", "com.instagram.android", MetaPatches),
    AppPatchInfo("Threads", "com.instagram.barcelona", MetaPatches),
    AppPatchInfo("Strava", "com.strava", StravaPatches),
    AppPatchInfo("AllTrails", "com.alltrails.alltrails", AllTrailsPatches),
    AppPatchInfo("SoundCloud", SOUNDCLOUD_PACKAGE_NAME, SoundCloudPatches),
    AppPatchInfo("X (12.48.1-prod.01)", "com.twitter.android", NewXPatches),
    AppPatchInfo("Halo Reels Pro", "com.halo.reels.movie.fast.pro", HaloReelsProPatches),
    AppPatchInfo("FreeReels", "com.freereels.app", FreeReelsPatches),
    AppPatchInfo("CapCut", "com.lemon.lvoverseas", CapCutPatches),
)

val patchesByPackage: Map<String, Array<Patch>> = appPatchConfigurations.associate { it.packageName to it.patches }
