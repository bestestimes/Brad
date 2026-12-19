package com.bestestimes.voxnote

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

object ShareHelper {
    private fun uriFor(context: Context, file: File) =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    fun shareSystemOrQuickShare(context: Context, file: File) {
        val uri = uriFor(context, file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "audio/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "Recorded with VoxNote Pro #Bestestimes")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share via Quick Share / Apps"))
    }

    fun shareMessenger(context: Context, file: File) {
        val uri = uriFor(context, file)
        val messengerIntent = Intent(Intent.ACTION_SEND).apply {
            type = "audio/mp4"
            setPackage("com.facebook.orca")
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "VoxNote Pro #Bestestimes")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(messengerIntent)
        } catch (_: Exception) {
            // Fallback to system share chooser if Messenger is not installed
            shareSystemOrQuickShare(context, file)
        }
    }
}
