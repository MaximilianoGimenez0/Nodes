package com.maxigimenez.nodes.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent

@Composable
fun NodesAvatar(
    imageUrl: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    fallbackInitials: String? = null,
    fallbackIcon: ImageVector = Icons.Default.Person,
    fallbackIconDescription: String = contentDescription,
    fallbackIconSize: Dp = 24.dp
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center
    ) {
        val fallbackContent: @Composable () -> Unit = {
            if (!fallbackInitials.isNullOrBlank()) {
                Text(
                    text = fallbackInitials.take(1).uppercase(),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            } else {
                Icon(
                    imageVector = fallbackIcon,
                    contentDescription = fallbackIconDescription,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(fallbackIconSize)
                )
            }
        }

        if (imageUrl.isNullOrBlank()) {
            fallbackContent()
        } else {
            SubcomposeAsyncImage(
                model = imageUrl,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            ) {
                when (painter.state) {
                    is AsyncImagePainter.State.Success -> SubcomposeAsyncImageContent()
                    is AsyncImagePainter.State.Loading -> {
                        if (!fallbackInitials.isNullOrBlank()) {
                            fallbackContent()
                        } else {
                            ShimmerImageLoader(modifier = Modifier.fillMaxSize())
                        }
                    }
                    else -> fallbackContent()
                }
            }
        }
    }
}

@Composable
fun EditableAvatar(
    imageUrl: String?,
    contentDescription: String,
    emptyDescription: String,
    editDescription: String,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier,
    fallbackIcon: ImageVector = Icons.Default.Person,
    fallbackIconSize: Dp = 50.dp
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .clickable(onClick = onEditClick)
    ) {
        NodesAvatar(
            imageUrl = imageUrl,
            contentDescription = contentDescription,
            fallbackIcon = fallbackIcon,
            fallbackIconDescription = emptyDescription,
            fallbackIconSize = fallbackIconSize,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.35f)),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.5f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = editDescription,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
