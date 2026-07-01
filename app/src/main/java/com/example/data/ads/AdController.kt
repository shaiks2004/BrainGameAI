package com.example.data.ads

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object AdController {

    fun initialize(context: Context) {
        // Placeholder for MobileAds.initialize(context)
        LogAd("AdMob initialized successfully.")
    }

    fun loadInterstitialAd(context: Context, onAdLoaded: () -> Unit = {}) {
        // Placeholder for InterstitialAd.load(...)
        LogAd("Interstitial Ad started loading...")
        onAdLoaded()
    }

    fun showInterstitialAd(context: Context, onAdDismissed: () -> Unit) {
        // Simulate showing interstitial ad
        Toast.makeText(context, "🎬 Showing Interstitial Ad (Placeholder)", Toast.LENGTH_SHORT).show()
        LogAd("Showing Interstitial Ad.")
        // Dismiss after standard delay or immediately in this mock
        onAdDismissed()
    }

    fun loadRewardedAd(context: Context, onAdLoaded: () -> Unit = {}) {
        LogAd("Rewarded Ad started loading...")
        onAdLoaded()
    }

    fun showRewardedAd(context: Context, onRewardEarned: () -> Unit) {
        // Simulate showing rewarded ad
        LogAd("Showing Rewarded Ad.")
        onRewardEarned()
    }

    private fun LogAd(message: String) {
        android.util.Log.d("AdController", "[AdMob Stub] $message")
    }
}

@Composable
fun BannerAdPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .padding(horizontal = 16.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF2E3440)), // Sleek Dark Slate color for ads
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "⚡ Sponsored: Brain Test AI Banner Ad (AdMob Stub) ⚡",
            color = Color(0xFFD8DEE9),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
    }
}
