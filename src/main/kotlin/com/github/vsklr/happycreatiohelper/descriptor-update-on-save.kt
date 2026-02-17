package com.github.vsklr.happycreatiohelper

import com.github.vsklr.happycreatiohelper.services.DescriptorUpdateService
import com.intellij.openapi.components.service
import com.intellij.openapi.project.ProjectLocator
import com.intellij.openapi.vfs.newvfs.BulkFileListener
import com.intellij.openapi.vfs.newvfs.events.VFileEvent

class DescriptorUpdateOnSaveListener : BulkFileListener {

    override fun after(events: List<VFileEvent>) {
        events.forEach { event ->
            if (!event.isFromSave) {
                return@forEach
            }

            val file = event.file ?: return@forEach
            val project = ProjectLocator.getInstance().guessProjectForFile(file) ?: return@forEach

            project.service<DescriptorUpdateService>().updateDescriptorIfNeeded(file)
        }
    }
}