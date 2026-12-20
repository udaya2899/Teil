package app.teil.ui.components

import androidx.annotation.DrawableRes
import app.teil.R
import app.teil.domain.ChorePictogram

/**
 * Single-source Munich '72 pictogram resolution module shared by both
 * Compose screens and Glance home-screen widgets.
 */
@DrawableRes
fun ChorePictogram.drawableRes(): Int = when (this) {
  ChorePictogram.KETTLE -> R.drawable.picto_kettle
  ChorePictogram.DENTIST -> R.drawable.picto_dentist
  ChorePictogram.PLANTS -> R.drawable.picto_plants
  ChorePictogram.DISHES -> R.drawable.picto_dishes
  ChorePictogram.LAUNDRY -> R.drawable.picto_laundry
  ChorePictogram.KEEP_TIDY -> R.drawable.picto_keep_tidy
  ChorePictogram.MAIL -> R.drawable.picto_mail
  ChorePictogram.GROCERIES -> R.drawable.picto_groceries
  ChorePictogram.FLOOR -> R.drawable.picto_floor
  ChorePictogram.BIN -> R.drawable.picto_bin
  ChorePictogram.PHYSICAL_DEFAULT -> R.drawable.picto_physical_default
  ChorePictogram.COGNITIVE_DEFAULT -> R.drawable.picto_cognitive_default
}
