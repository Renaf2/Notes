package com.carnet.notes

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Contenu de l'onglet « À propos » des paramètres. */
@Composable
fun AboutContent() {
    val scheme = MaterialTheme.colorScheme
    val ctx = LocalContext.current
    val version = remember {
        runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "1.0"
    }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Image(
            painter = painterResource(R.drawable.about_logo),
            contentDescription = "Logo",
            modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(20.dp)),
            contentScale = ContentScale.Fit,
        )
        Text("Notes", fontWeight = FontWeight.Bold, fontSize = 26.sp, color = scheme.onBackground)
        Text("Version $version", fontSize = 14.sp, color = scheme.onSurfaceVariant)
        Text(
            "Application de notes 100 % hors ligne. Vos notes restent sur votre téléphone, en fichiers Markdown, sans compte ni serveur.",
            fontSize = 15.sp,
            color = scheme.onBackground,
        )
        OutlinedButton(
            onClick = {
                runCatching {
                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/Renaf2/Notes")))
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Voir le projet sur GitHub") }
    }
}
