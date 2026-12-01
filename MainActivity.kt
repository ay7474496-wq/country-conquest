package com.countryconquest.game   // apne package name se badal lo

import android.annotation.SuppressLint
import android.app.Activity
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.widget.FrameLayout
import android.widget.Toast
import android.widget.LinearLayout
import com.unity3d.ads.IUnityAdsInitializationListener
import com.unity3d.ads.IUnityAdsLoadListener
import com.unity3d.ads.IUnityAdsShowListener
import com.unity3d.ads.UnityAds
import com.unity3d.ads.UnityAdsShowOptions
import com.unity3d.services.banners.BannerErrorInfo
import com.unity3d.services.banners.BannerView
import com.unity3d.services.banners.UnityBannerSize

class MainActivity : Activity() {

    private val GAME_ID = "800463513"
    private val TEST_MODE = true            // release se pehle false kar dena
    private val BANNER = "BP_Banner_Android"
    private val REWARDED = "BP_Rewarded_Android"
    private val INTERSTITIAL = "BP_Interstitial_Android"

    private lateinit var web: WebView
    private lateinit var bannerBox: FrameLayout
    private var rewardedReady = false
    private var interstitialReady = false

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true          // localStorage ke liye
            settings.mediaPlaybackRequiresUserGesture = false
            addJavascriptInterface(AdBridge(), "AndroidAds")
            loadUrl("file:///android_asset/index.html")
        }
        bannerBox = FrameLayout(this)

        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(web, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        root.addView(bannerBox, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        setContentView(root)

        UnityAds.initialize(applicationContext, GAME_ID, TEST_MODE, object : IUnityAdsInitializationListener {
            override fun onInitializationComplete() {
                toast("Unity Ads init OK")
                loadRewarded(); loadInterstitial(); loadBanner()
            }
            override fun onInitializationFailed(error: UnityAds.UnityAdsInitializationError?, message: String?) { toast("Init fail: $error | $message") }
        })
    }

    private fun loadRewarded() {
        UnityAds.load(REWARDED, object : IUnityAdsLoadListener {
            override fun onUnityAdsAdLoaded(p: String?) { rewardedReady = true }
            override fun onUnityAdsFailedToLoad(p: String?, e: UnityAds.UnityAdsLoadError?, m: String?) { rewardedReady = false; toast("Rewarded load fail: $e | $m") }
        })
    }

    private fun loadInterstitial() {
        UnityAds.load(INTERSTITIAL, object : IUnityAdsLoadListener {
            override fun onUnityAdsAdLoaded(p: String?) { interstitialReady = true }
            override fun onUnityAdsFailedToLoad(p: String?, e: UnityAds.UnityAdsLoadError?, m: String?) { interstitialReady = false; toast("Interstitial load fail: $e | $m") }
        })
    }

    private fun loadBanner() {
        val banner = BannerView(this, BANNER, UnityBannerSize(320, 50))
        banner.listener = object : BannerView.IListener {
            override fun onBannerLoaded(b: BannerView?) {}
            override fun onBannerShown(b: BannerView?) {}
            override fun onBannerClick(b: BannerView?) {}
            override fun onBannerFailedToLoad(b: BannerView?, e: BannerErrorInfo?) { toast("Banner fail: ${e?.errorMessage}") }
            override fun onBannerLeftApplication(b: BannerView?) {}
        }
        bannerBox.addView(banner, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, android.view.Gravity.CENTER_HORIZONTAL))
        banner.load()
    }

    private fun toast(t: String) = runOnUiThread { Toast.makeText(this, t, Toast.LENGTH_LONG).show() }

    private fun js(code: String) = runOnUiThread { web.evaluateJavascript(code, null) }

    inner class AdBridge {
        @JavascriptInterface
        fun showRewarded() = runOnUiThread {
            if (!rewardedReady) { js("window.onAdFailed&&window.onAdFailed()"); loadRewarded(); return@runOnUiThread }
            rewardedReady = false
            UnityAds.show(this@MainActivity, REWARDED, UnityAdsShowOptions(), object : IUnityAdsShowListener {
                override fun onUnityAdsShowFailure(p: String?, e: UnityAds.UnityAdsShowError?, m: String?) {
                    js("window.onAdFailed&&window.onAdFailed()"); loadRewarded()
                }
                override fun onUnityAdsShowStart(p: String?) {}
                override fun onUnityAdsShowClick(p: String?) {}
                override fun onUnityAdsShowComplete(p: String?, s: UnityAds.UnityAdsShowCompletionState?) {
                    if (s == UnityAds.UnityAdsShowCompletionState.COMPLETED) js("window.onAdRewarded&&window.onAdRewarded()")
                    else js("window.onAdFailed&&window.onAdFailed()")
                    loadRewarded()
                }
            })
        }

        @JavascriptInterface
        fun showInterstitial() = runOnUiThread {
            if (!interstitialReady) { loadInterstitial(); return@runOnUiThread }
            interstitialReady = false
            UnityAds.show(this@MainActivity, INTERSTITIAL, UnityAdsShowOptions(), object : IUnityAdsShowListener {
                override fun onUnityAdsShowFailure(p: String?, e: UnityAds.UnityAdsShowError?, m: String?) { loadInterstitial() }
                override fun onUnityAdsShowStart(p: String?) {}
                override fun onUnityAdsShowClick(p: String?) {}
                override fun onUnityAdsShowComplete(p: String?, s: UnityAds.UnityAdsShowCompletionState?) { loadInterstitial() }
            })
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { if (web.canGoBack()) web.goBack() else super.onBackPressed() }
}
