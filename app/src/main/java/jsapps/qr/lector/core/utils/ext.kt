package jsapps.qr.lector.core.utils

import android.content.Context
import android.widget.Toast
import androidx.annotation.StringRes
import com.google.firebase.Timestamp
import jsapps.qr.lector.data.model.ServiceDetailDto
import jsapps.qr.lector.data.model.ServicesDto
import jsapps.qr.lector.domain.mapper.toDomain
import jsapps.qr.lector.domain.model.Service
import jsapps.qr.lector.presentation.screens.services.ServiceCardModel
import java.text.SimpleDateFormat
import java.util.Locale


fun Timestamp.toFormattedString(): String {
    val sdf = SimpleDateFormat("dd MMM yyyy · hh:mm a", Locale.getDefault())
    return sdf.format(this.toDate())
}

fun Context.showToast(message: String, duration: Int = Toast.LENGTH_SHORT) {
    Toast.makeText(this, message, duration).show()
}

// Variante con resource id, útil si manejas strings.xml
fun Context.showToast(@StringRes messageRes: Int, duration: Int = Toast.LENGTH_SHORT) {
    Toast.makeText(this, messageRes, duration).show()
}
