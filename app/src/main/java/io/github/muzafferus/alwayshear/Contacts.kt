package io.github.muzafferus.alwayshear

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

/** Reads what the user picked in the system contact picker. */
object Contacts {
    data class Picked(val name: String, val numbers: List<String>, val photoUri: String?)

    fun canRead(c: Context) =
        c.checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

    /** A whole contact (from PickContact). All numbers need READ_CONTACTS. */
    fun readContact(c: Context, uri: Uri): Picked? = runCatching {
        var id: String? = null
        var name = ""
        var photo: String? = null
        c.contentResolver.query(
            uri,
            arrayOf(
                ContactsContract.Contacts._ID,
                ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
                ContactsContract.Contacts.PHOTO_URI,
            ),
            null, null, null,
        )?.use { cur ->
            if (cur.moveToFirst()) {
                id = cur.getString(0)
                name = cur.getString(1).orEmpty()
                photo = cur.getString(2)
            }
        }
        val contactId = id ?: return@runCatching null
        val numbers = mutableListOf<String>()
        if (canRead(c)) {
            c.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
                arrayOf(contactId),
                null,
            )?.use { cur -> while (cur.moveToNext()) cur.getString(0)?.let(numbers::add) }
        }
        Picked(name, numbers.map { it.trim() }.distinctBy { Store.digits(it) }, if (canRead(c)) photo else null)
    }.getOrNull()

    /** One number (from the phone-number picker, which needs no permission). */
    fun readPhone(c: Context, uri: Uri): Picked? = runCatching {
        c.contentResolver.query(
            uri,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
            ),
            null, null, null,
        )?.use { cur ->
            if (cur.moveToFirst()) Picked(cur.getString(0).orEmpty(), listOfNotNull(cur.getString(1)), null) else null
        }
    }.getOrNull()

    fun loadPhoto(c: Context, uri: String): ImageBitmap? = runCatching {
        c.contentResolver.openInputStream(Uri.parse(uri))?.use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
    }.getOrNull()

    /** Picks a single phone number; works without READ_CONTACTS. */
    class PickPhone : ActivityResultContract<Unit, Uri?>() {
        override fun createIntent(context: Context, input: Unit) =
            Intent(Intent.ACTION_PICK).setType(ContactsContract.CommonDataKinds.Phone.CONTENT_TYPE)

        override fun parseResult(resultCode: Int, intent: Intent?): Uri? = intent?.data
    }
}
