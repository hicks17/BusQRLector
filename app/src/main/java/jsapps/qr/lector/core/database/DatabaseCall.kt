package jsapps.qr.lector.core.database

import android.database.SQLException
import android.database.sqlite.SQLiteException
import jsapps.qr.lector.core.common.AppResult
import jsapps.qr.lector.core.common.DataError
import kotlinx.coroutines.CancellationException

/** Frontera de errores de Room: un fallo de disco o de restricción llega como [DataError.Storage]. */
suspend fun <T> dbCall(block: suspend () -> T): AppResult<T> = try {
    AppResult.Success(block())
} catch (e: CancellationException) {
    throw e
} catch (_: SQLiteException) {
    AppResult.Failure(DataError.Storage)
} catch (_: SQLException) {
    AppResult.Failure(DataError.Storage)
} catch (_: IllegalStateException) {
    AppResult.Failure(DataError.Storage)
}
