package app.teil.ui.sheets

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.teil.R
import app.teil.domain.InviteLinkCodec
import app.teil.ui.theme.MunichDeepNavy
import app.teil.ui.theme.MunichWhite
import app.teil.ui.theme.TeilTheme
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

@Composable
fun InvitePartnerSheetContent(
  householdId: String,
  inviteCode: String,
  onRotateCode: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val colors = TeilTheme.colors
  val inviteUri = remember(householdId, inviteCode) {
    InviteLinkCodec.encode(householdId, inviteCode)
  }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 20.dp)
      .navigationBarsPadding()
      .padding(bottom = 24.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Text(
      text = stringResource(R.string.invite_sheet_title),
      style = MaterialTheme.typography.headlineMedium,
      color = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(6.dp))
    Text(
      text = stringResource(R.string.invite_sheet_body),
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.fillMaxWidth(),
    )

    Spacer(Modifier.height(20.dp))

    Box(
      modifier = Modifier
        .background(MunichWhite, RoundedCornerShape(12.dp))
        .border(1.5.dp, colors.hairline, RoundedCornerShape(12.dp))
        .padding(16.dp),
    ) {
      MunichQrCode(content = inviteUri, size = 216.dp)
    }

    Spacer(Modifier.height(14.dp))
    Text(
      text = inviteCode,
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )

    Spacer(Modifier.height(20.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Button(
        onClick = {
          val share = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, inviteUri)
          }
          context.startActivity(Intent.createChooser(share, context.getString(R.string.invite_sheet_share)))
        },
        modifier = Modifier.weight(1f).heightIn(min = 52.dp),
        shape = RoundedCornerShape(26.dp),
      ) {
        Text(stringResource(R.string.invite_sheet_share))
      }
      OutlinedButton(
        onClick = onRotateCode,
        modifier = Modifier.heightIn(min = 52.dp),
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
      ) {
        Text(stringResource(R.string.invite_sheet_rotate))
      }
    }
  }
}

@Composable
private fun MunichQrCode(
  content: String,
  size: Dp,
) {
  val matrix = remember(content) {
    runCatching {
      QRCodeWriter().encode(
        content,
        BarcodeFormat.QR_CODE,
        0,
        0,
        mapOf(EncodeHintType.MARGIN to 1),
      )
    }.getOrNull()
  }

  Canvas(modifier = Modifier.size(size)) {
    drawRect(color = MunichWhite)
    val m = matrix ?: return@Canvas
    val cols = m.width
    val rows = m.height
    if (cols == 0 || rows == 0) return@Canvas
    val cellW = this.size.width / cols
    val cellH = this.size.height / rows
    for (y in 0 until rows) {
      for (x in 0 until cols) {
        if (m.get(x, y)) {
          drawRect(
            color = MunichDeepNavy,
            topLeft = Offset(x * cellW, y * cellH),
            size = Size(cellW + 0.5f, cellH + 0.5f),
          )
        }
      }
    }
  }
}
