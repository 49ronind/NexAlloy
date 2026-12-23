package io.github.nexalloy.hxreborn.morphe.terabox

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.widget.Toast
import de.robv.android.xposed.XC_MethodReplacement
import io.github.nexalloy.callMethod
import io.github.nexalloy.getObjectFieldOrNull
import io.github.nexalloy.patch
import io.github.nexalloy.scopedHook
import java.util.WeakHashMap
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener

private const val PREMIUM_HOME_CARD_TYPE = 6

private val DEFAULT_HIDDEN_SHORTCUT_TYPES = setOf("drama", "hotlist", "ai_translate")

private const val AI_BRIDGE_NAME = "hxAiGeneratedDownload"
private const val AI_AGENT_PATH = "/wap/ai/agent"
private const val AI_PREVIEW_PATH = "/wap/ai/filepreview"
private const val AI_SOURCE_PATH = "/tera-server-manager/ai/agent/generated/src/"

private const val AI_DOWNLOAD_SCRIPT = """
(() => {
  if (window.__hxAiDownloadInstalled) return;
  window.__hxAiDownloadInstalled = true;
  let selectedCard = null;
  const isPreview = () => location.pathname.startsWith('/wap/ai/filepreview');
  const pendingKey = 'hxAiGeneratedDownloadPending';
  const pendingMaxAgeMs = 15000;
  async function downloadPreview() {
    try {
      const docId = new URL(location.href).searchParams.get('doc_id');
      if (!docId) throw Error('Missing document ID');
      const detail = '/ai/proxy/file/detail?need_detail=true&doc_id=' + encodeURIComponent(docId);
      const response = await fetch(detail, {credentials: 'include'});
      const result = await response.json();
      const item = result.data && result.data.item;
      const pages = item && item.detail && item.detail.page_detail;
      const source = pages && pages.length === 1 && pages[0].data;
      if (result.errno !== 0 || !source) throw Error('Missing source file');
      const sourceUrl = new URL(source);
      if (sourceUrl.host !== 'storage.googleapis.com' ||
          !sourceUrl.pathname.startsWith('/tera-server-manager/ai/agent/generated/src/')) {
        throw Error('Unexpected source file');
      }
      const extension = String(item.file_type || sourceUrl.pathname.split('.').pop()).replace(/^\./, '');
      const baseName = String(item.title || 'Generated file');
      const filename = baseName.toLowerCase().endsWith('.' + extension.toLowerCase())
        ? baseName : baseName + '.' + extension;
      window.hxAiGeneratedDownload.enqueue(source, filename);
    } catch (error) {
      window.hxAiGeneratedDownload.failed();
    }
  }
  document.addEventListener('click', event => {
    if (!(event.target instanceof Element)) return;
    const more = event.target.closest('.file-more');
    if (more) {
      selectedCard = more.closest('.file-card');
      return;
    }
    const option = event.target.closest('.menu-item');
    if (!option || !option.querySelector('img[src*="download-"]')) return;
    const preview = isPreview();
    if (!preview && !selectedCard) return;
    event.preventDefault();
    event.stopImmediatePropagation();
    if (preview) {
      downloadPreview();
    } else {
      localStorage.setItem(pendingKey, String(Date.now()));
      selectedCard.querySelector('.file-info').click();
    }
  }, true);
  if (isPreview()) {
    const pending = Number(localStorage.getItem(pendingKey) || 0);
    localStorage.removeItem(pendingKey);
    if (pending && Date.now() - pending < pendingMaxAgeMs) downloadPreview();
  }
})();
"""

val HidePromotions = patch(
    name = "Hide promotions",
    description = "Removes Premium/sale offers, prize and campaign cards, speed-up prompts, floating invites, and coupon popups.",
) {
    listOf(
        VipStatusSectionFingerprint,
        CreditsUnlockDividerFingerprint,
        OperationCardFingerprint,
        ActivityPopupFingerprint,
        DiscountPopupFingerprint,
        CouponPopupFingerprint,
        VipGuidePopupFingerprint,
        NewUserGiftPopupFingerprint,
        VideoPlayerUpsellFingerprint,
        AccelerateToastFingerprint,
        AccelerateTrialToastFingerprint,
        WebPlayerStutterGuideFingerprint,
        FloatWindowUpdateFingerprint,
    ).forEach { fp ->
        runCatching { fp.hookMethod(XC_MethodReplacement.DO_NOTHING) }
    }

    runCatching { PremiumPopupLimitFingerprint.hookMethod(XC_MethodReplacement.returnConstant(false)) }
    runCatching { SearchOperationEntryFingerprint.hookMethod(XC_MethodReplacement.returnConstant(null)) }

    runCatching {
        HomeCardVisibilityFingerprint.hookMethod {
            before { param ->
                if (param.args.getOrNull(1) == PREMIUM_HOME_CARD_TYPE) {
                    param.result = false
                }
            }
        }
    }

    runCatching {
        val getter = ::speedUpSheetAutoShowGetterMethod.method
        SpeedUpSheetAutoShowFingerprint.hookMethod(
            scopedHook(getter) {
                after { param ->
                    if (param.args.getOrNull(0) == "na_sniffer_dialog_auto_show") {
                        param.result = 0L
                    }
                }
            },
        )
    }
}

private fun hideRecentViews(root: View?) {
    if (root == null) return
    val res = root.resources ?: return
    val pkg = root.context?.packageName ?: return
    for (name in listOf("shortcut_tab", "shortcut_bottom_scroll")) {
        val id = res.getIdentifier(name, "id", pkg)
        if (id != 0) {
            root.findViewById<View>(id)?.visibility = View.GONE
        }
    }
}

val RemoveRecentPanel = patch(
    name = "Remove recent panel",
    description = "Removes Recent, Starred, and Offline tabs from Home.",
) {
    runCatching {
        HomeCardViewCreatedFingerprint.hookMethod {
            after { param ->
                hideRecentViews(param.args.getOrNull(0) as? View)
            }
        }
    }

    runCatching {
        HomeCardResumeFingerprint.hookMethod {
            after { param ->
                val view = param.thisObject?.let {
                    runCatching { it.callMethod("getView") as? View }.getOrNull()
                }
                hideRecentViews(view)
            }
        }
    }
}

private fun removeShortcutEntries(entries: JSONArray, removedTypes: Set<String>): JSONArray {
    val kept = JSONArray()
    for (i in 0 until entries.length()) {
        val entry = entries.optJSONObject(i)
        if (entry == null || entry.optString("type") !in removedTypes) {
            kept.put(entries.get(i))
        }
    }
    return kept
}

private fun filterShortcutConfig(config: String?, removedTypes: Set<String>): String? {
    if (config.isNullOrEmpty()) return config
    return runCatching {
        val root = JSONTokener(config).nextValue()
        when (root) {
            is JSONObject -> {
                root.optJSONArray("items")?.let {
                    root.put("items", removeShortcutEntries(it, removedTypes))
                }
                root.toString()
            }
            is JSONArray -> {
                for (i in 0 until root.length()) {
                    val group = root.optJSONObject(i) ?: continue
                    group.optJSONArray("items")?.let {
                        group.put("items", removeShortcutEntries(it, removedTypes))
                    }
                }
                removeShortcutEntries(root, removedTypes).toString()
            }
            else -> config
        }
    }.getOrDefault(config)
}

val HideHomeShortcuts = patch(
    name = "Hide home shortcuts",
    description = "Removes Trending, Short Drama, and Translate shortcuts from Home, More, and Search.",
) {
    listOf(
        ShortcutConfigHomeFingerprint,
        ShortcutConfigMoreFingerprint,
        ShortcutConfigSearchFingerprint,
    ).forEach { fp ->
        runCatching {
            fp.hookMethod {
                after { param ->
                    val current = param.result as? String ?: return@after
                    param.result = filterShortcutConfig(current, DEFAULT_HIDDEN_SHORTCUT_TYPES)
                }
            }
        }
    }
}

private val attachedAiWebViews = WeakHashMap<WebView, Boolean>()

private class AiDownloadBridge(private val webView: WebView) {
    @JavascriptInterface
    fun enqueue(source: String, filename: String) {
        webView.post {
            val pageUrl = webView.url ?: return@post
            val page = Uri.parse(pageUrl)
            if (page.host != "www.terabox.com" || page.path != AI_PREVIEW_PATH) return@post
            val uri = Uri.parse(source)
            val path = uri.path
            if (uri.scheme != "https" ||
                uri.host != "storage.googleapis.com" ||
                path == null ||
                !path.startsWith(AI_SOURCE_PATH) ||
                uri.getQueryParameter("X-Goog-Signature") == null ||
                uri.pathSegments.isEmpty()
            ) {
                toast("Download failed")
                return@post
            }
            val safeName = filename.replace(Regex("[\\\\/:*?\"<>|\\x00-\\x1f]"), "_").trim()
            if (safeName.isEmpty() || safeName == "." || safeName == "..") {
                toast("Download failed")
                return@post
            }
            runCatching {
                val request = DownloadManager.Request(uri)
                    .setTitle(safeName)
                    .setMimeType("application/octet-stream")
                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, safeName)
                val dm = webView.context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                dm.enqueue(request)
                toast("Downloading $safeName")
            }.onFailure {
                toast("Download failed")
            }
        }
    }

    @JavascriptInterface
    fun failed() {
        webView.post { toast("Download failed") }
    }

    private fun toast(message: String) {
        Toast.makeText(webView.context, message, Toast.LENGTH_SHORT).show()
    }
}

@SuppressLint("AddJavascriptInterface")
val DownloadAiFiles = patch(
    name = "Download generated files",
    description = "Downloads files generated in TeraBox AI chat to the Downloads folder.",
) {
    runCatching {
        WebViewSetupFingerprint.hookMethod {
            after { param ->
                val webView = param.thisObject?.getObjectFieldOrNull("mWebView") as? WebView
                    ?: return@after
                val shouldAttach = synchronized(attachedAiWebViews) {
                    if (attachedAiWebViews.containsKey(webView)) {
                        false
                    } else {
                        attachedAiWebViews[webView] = true
                        true
                    }
                }
                if (shouldAttach) {
                    webView.addJavascriptInterface(AiDownloadBridge(webView), AI_BRIDGE_NAME)
                }
            }
        }
    }

    runCatching {
        WebPageFinishedFingerprint.hookMethod {
            after { param ->
                val webView = param.args.getOrNull(0) as? WebView ?: return@after
                val url = param.args.getOrNull(1) as? String ?: return@after
                val page = Uri.parse(url)
                if (page.scheme != "https" || page.host != "www.terabox.com") return@after
                val path = page.path ?: return@after
                if (path.startsWith(AI_AGENT_PATH) || path.startsWith(AI_PREVIEW_PATH)) {
                    webView.evaluateJavascript(AI_DOWNLOAD_SCRIPT, null)
                }
            }
        }
    }
}
