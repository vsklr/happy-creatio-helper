package com.github.vsklr.happycreatiohelper.services

import com.intellij.openapi.application.WriteAction
import com.intellij.openapi.components.Service
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import java.io.IOException

@Service(Service.Level.PROJECT)
class DescriptorUpdateService(@Suppress("UNUSED_PARAMETER") private val project: Project) {

    fun updateDescriptorIfNeeded(file: VirtualFile) {
        if (file.name == "descriptor.json") {
            return
        }

        if (!isInCreatioPackageStructure(file)) {
            return
        }

        val directory = file.parent ?: return

        when {
            isInResourcesFolder(file) -> updateDescriptorForResource(file)
            isInSchemasOrDataFolder(file) -> {
                val descriptorFile = directory.findChild("descriptor.json") ?: return
                updateDescriptorTimestamp(descriptorFile)
            }
        }
    }

    private fun isInResourcesFolder(file: VirtualFile): Boolean {
        val path = file.path
        return path.contains("/Resources/") || path.contains("\\Resources\\")
    }

    private fun isInSchemasOrDataFolder(file: VirtualFile): Boolean {
        val path = file.path
        return path.contains("/Schemas/") || path.contains("\\Schemas\\") ||
               path.contains("/Data/") || path.contains("\\Data\\")
    }

    private fun updateDescriptorForResource(file: VirtualFile) {
        // Get the resource folder name (e.g., "Account.Entity")
        val resourceFolderName = file.parent?.name ?: return

        // Extract schema name before first dot (e.g., "Account.Entity" -> "Account")
        val schemaName = resourceFolderName.substringBefore('.')

        // Find the Schemas folder in the same package
        val pkgFolder = findPkgFolder(file) ?: return
        val schemasFolder = pkgFolder.findChild("Schemas") ?: return
        val schemaFolder = schemasFolder.findChild(schemaName) ?: return
        val descriptorFile = schemaFolder.findChild("descriptor.json") ?: return

        updateDescriptorTimestamp(descriptorFile)
    }

    private fun findPkgFolder(file: VirtualFile): VirtualFile? {
        var current: VirtualFile? = file.parent

        while (current != null) {
            // Check if current folder is inside Pkg
            val parent = current.parent
            if (parent?.name == "Pkg") {
                // current is a package folder (e.g., "Mds.Complience.Main")
                return current
            }
            current = parent
        }

        return null
    }

    private fun isInCreatioPackageStructure(file: VirtualFile): Boolean {
        val path = file.path
        return path.contains("/Pkg/") || path.contains("\\Pkg\\")
    }

    private fun updateDescriptorTimestamp(descriptorFile: VirtualFile) {
        try {
            val content = String(descriptorFile.contentsToByteArray(), Charsets.UTF_8)
            val currentTimeMillis = System.currentTimeMillis()
            val newModifiedDate = "\\\\/Date($currentTimeMillis)\\\\/"
            val pattern = """"ModifiedOnUtc"\s*:\s*"\\/Date\(\d+\)\\/"""".toRegex()

            if (!pattern.containsMatchIn(content)) {
                return
            }

            val updatedContent = pattern.replace(content, """"ModifiedOnUtc": "$newModifiedDate"""")

            WriteAction.run<IOException> {
                descriptorFile.setBinaryContent(updatedContent.toByteArray(Charsets.UTF_8))
            }
        } catch (_: Exception) {
            // Silently ignore errors
        }
    }
}
