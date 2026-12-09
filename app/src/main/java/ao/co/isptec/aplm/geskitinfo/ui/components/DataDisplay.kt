package ao.co.isptec.aplm.geskitinfo.ui.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import ao.co.isptec.aplm.geskitinfo.data.model.*
import ao.co.isptec.aplm.geskitinfo.ui.theme.*

@Composable
fun EquipmentThumb(type: EquipmentType, modifier: Modifier = Modifier, size: Dp = 40.dp) {
    // TODO: trocar por painterResource(R.drawable.img_*) quando tiveres as imagens
    Box(modifier.size(size).background(IsptecSurface2, GesKitShapes.Image), contentAlignment = Alignment.Center) {
        Icon(
            imageVector = when (type) {
                EquipmentType.PORTATIL -> Icons.Outlined.Laptop
                EquipmentType.PROJECTOR -> Icons.Outlined.Videocam
                EquipmentType.CABO -> Icons.Outlined.Cable
                EquipmentType.ADAPTADOR -> Icons.Outlined.Usb
                EquipmentType.EXTENSAO -> Icons.Outlined.Bolt
            },
            contentDescription = null, tint = IsptecTextSecondary, modifier = Modifier.size(size * 0.5f),
        )
    }
}