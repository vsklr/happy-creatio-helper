package com.github.vsklr.happycreatiohelper

import com.intellij.openapi.application.WriteAction
import com.intellij.openapi.project.Project
import com.intellij.openapi.project.ProjectLocator
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.openapi.vfs.newvfs.BulkFileListener
import com.intellij.openapi.vfs.newvfs.events.VFileEvent
import java.io.IOException

class DescriptorUpdateOnSaveListener : BulkFileListener {

    override fun after(events: List<VFileEvent>) {
        events.forEach { event ->
            val file = event.file ?: return@forEach
            val project = ProjectLocator.getInstance().guessProjectForFile(file) ?: return@forEach
            updateCreatioDescriptor(project, file)
        }
    }

    @Suppress("UNUSED_PARAMETER")
    private fun updateCreatioDescriptor(project: Project, file: VirtualFile) {
        if (file.name == "descriptor.json") {
            return
        }

        val directory = file.parent ?: return
        val descriptorFile = directory.findChild("descriptor.json") ?: return

        try {
            val content = String(descriptorFile.contentsToByteArray(), Charsets.UTF_8)
            val currentTimeMillis = System.currentTimeMillis()
            val newModifiedDate = "\\/Date($currentTimeMillis)\\/"
            val pattern = """"ModifiedOnUtc"\s*:\s*"\\/Date\(\d+\)\\/"""".toRegex()

            if (!pattern.containsMatchIn(content)) {
                return
            }

            val updatedContent = pattern.replace(content, """"ModifiedOnUtc": "$newModifiedDate"""")

            WriteAction.run<IOException> {
                descriptorFile.setBinaryContent(updatedContent.toByteArray(Charsets.UTF_8))
            }
        } catch (e: Exception) {
            // Silently ignore errors
        }
    }
}