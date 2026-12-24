package io.beldex.bchat.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.beldex.libbchat.avatars.AvatarHelper
import com.beldex.libbchat.avatars.ProfileContactPhoto
import com.beldex.libbchat.utilities.Address
import com.beldex.libbchat.utilities.recipients.Recipient
import io.beldex.bchat.R
import io.beldex.bchat.compose_utils.NotchedAvatarShape
import io.beldex.bchat.compose_utils.OpenSans
import io.beldex.bchat.compose_utils.RobotoMono
import io.beldex.bchat.compose_utils.appColors
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import com.beldex.libbchat.utilities.TextSecurePreferences
import io.beldex.bchat.compose_utils.BnsVerifiedBadge
import java.io.File
import coil.request.ImageRequest
import coil.request.CachePolicy
import coil.compose.rememberAsyncImagePainter
import coil.compose.AsyncImagePainter
import androidx.compose.ui.layout.ContentScale

@Composable
fun HomeHeader(
    publicKey: String,
    displayName: String,
    showConnectivityWarning: Boolean,
    archiveCount: Int,
    onProfileClick: () -> Unit,
    onArchiveClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(29.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onProfileClick
                    )
            ) {
                SelfAvatarPlaceholder(displayName = displayName)
                selfPhotoFile(publicKey, rememberResumeCount())?.let { file ->
                    val painter = rememberAsyncImagePainter(
                        ImageRequest.Builder(LocalContext.current)
                            .data(file)
                            .memoryCacheKey("${file.path}:${file.lastModified()}")
                            .diskCachePolicy(CachePolicy.DISABLED)
                            .build()
                    )
                    val loaded = painter.state is AsyncImagePainter.State.Success
                    Image(
                        painter = painter,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(29.dp)
                            .clip(NotchedAvatarShape)
                            .then(
                                if (loaded) Modifier
                                    .background(MaterialTheme.appColors.backgroundColor)
                                    .border(0.5.dp, selfAvatarStrokeBrush(), NotchedAvatarShape)
                                else Modifier
                            )
                    )
                }
                if (!TextSecurePreferences.getIsBNSHolder(LocalContext.current).isNullOrEmpty()) {
                    BnsVerifiedBadge(
                        containerSize = 29.dp,
                        small = true,
                        modifier = Modifier.align(Alignment.BottomEnd)
                    )
                }
            }

            Text(
                text = stringResource(R.string.activity_chat_settings_title),
                color = MaterialTheme.appColors.editTextColor,
                fontFamily = OpenSans,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
                modifier = Modifier.padding(start = 8.dp)
            )

            // Self-contained onion-routing path status dot (own broadcast receivers/coloring
            // logic) — reused as-is rather than re-derived, matching Figma's small status dot
            // next to the title.
            AndroidView(
                factory = { ctx -> PathStatusView(ctx) },
                modifier = Modifier
                    .padding(start = 6.dp)
                    .size(6.dp)
            )

            Spacer(modifier = Modifier.weight(1f))

            // Figma: archived chats open from the archive icon at the top right, with the count on a badge.
            // The icon only shows while at least one chat is archived.
            if (archiveCount > 0) Box(
                modifier = Modifier
                    .size(32.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onArchiveClick
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_home_archive),
                    contentDescription = stringResource(R.string.archive_chat),
                    tint = MaterialTheme.appColors.dialogNegativeButtonText,
                    modifier = Modifier.size(19.5.dp)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset(x = 8.dp, y = -7.5.dp)
                        .defaultMinSize(minWidth = 16.dp, minHeight = 16.dp)
                        .background(MaterialTheme.appColors.cameraBadgeBackground, CircleShape)
                        .padding(horizontal = 3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (archiveCount > 99) "99+" else archiveCount.toString(),
                        color = MaterialTheme.appColors.userDetailsConfirmBackground,
                        fontFamily = OpenSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        lineHeight = 14.sp
                    )
                }
            }
        }

        AnimatedVisibility(visible = showConnectivityWarning) {
            // Figma: red "danger" triangle left of the message, text directly on the page.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_warning_no_internet),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.hop_connection_error_message),
                    color = MaterialTheme.appColors.dialogNegativeButtonText,
                    fontFamily = RobotoMono,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(start = 14.dp)
                )
            }
        }
    }
}


/** Increments each time the screen resumes, so a photo set or removed elsewhere is picked up on return. */
@Composable
private fun rememberResumeCount(): Int {
    val lifecycleOwner = LocalLifecycleOwner.current
    var count by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) count++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return count
}

@Composable
private fun selfPhotoFile(publicKey: String, refreshKey: Int): File? {
    val context = LocalContext.current
    return remember(publicKey, refreshKey) {
        runCatching {
            val address = Address.fromSerialized(publicKey)
            val photo = Recipient.from(context, address, false).contactPhoto
            val avatar = (photo as? ProfileContactPhoto)?.avatarObject
            if (photo == null || avatar == "0" || avatar == "") null
            else AvatarHelper.getAvatarFile(context, address).takeIf { it.exists() && it.length() > 0 }
        }.getOrNull()
    }
}

@Composable
private fun isWhiteTheme(): Boolean = MaterialTheme.appColors.backgroundColor.luminance() > 0.5f

@Composable
private fun selfAvatarStrokeBrush(): Brush =
    if (isWhiteTheme()) SolidColor(Color(0xFF078720))
    else Brush.linearGradient(listOf(Color(0xFF00D239), Color(0xFF003A00)))

@Composable
private fun SelfAvatarPlaceholder(displayName: String) {
    val white = isWhiteTheme()
    val fill = if (white) {
        Brush.horizontalGradient(
            0f to Color(0xFFFFFFFF), 0.38f to Color(0xFF078720), 1f to Color(0xFFFFFFFF)
        )
    } else {
        Brush.horizontalGradient(
            0f to Color(0xFF031203), 0.38f to Color(0xFF002400), 1f to Color(0xFF000E00)
        )
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(29.dp)
            .clip(NotchedAvatarShape)
            .background(if (white) Color.Transparent else Color.Black)
            .background(fill, NotchedAvatarShape, alpha = 0.5f)
            .border(if (white) 0.5.dp else 1.dp, selfAvatarStrokeBrush(), NotchedAvatarShape)
    ) {
        Text(
            text = selfInitials(displayName),
            color = if (white) Color(0xFF078720) else Color(0xFF00BC33),
            fontFamily = OpenSans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.sp,
            maxLines = 1
        )
    }
}

/** Same rules as AvatarPlaceholderGenerator.extractLabel (kept local so it doesn't depend on that file). */
private fun selfInitials(name: String): String {
    val t = name.trim()
    if (t.isEmpty()) return "0"
    return if (t.length > 2 && t.startsWith("bd")) {
        t[2].toString()
    } else {
        val words = t.split(Regex("\\W")).filter { it.isNotEmpty() }
        if (words.size < 2) t.take(2) else words.take(2).joinToString("") { it.first().toString() }
    }.uppercase()
}
