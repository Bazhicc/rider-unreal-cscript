package com.bazhicc.cscript

import com.intellij.icons.AllIcons
import com.intellij.lang.Language
import com.intellij.openapi.fileTypes.LanguageFileType
import com.intellij.openapi.util.NlsContexts
import com.intellij.openapi.util.NlsSafe
import org.jetbrains.annotations.NonNls
import javax.swing.Icon

class CScriptLanguage : Language("CScript") {

    companion object {
        val INSTANCE: CScriptLanguage = CScriptLanguage()
    }
}

// Keep file recognition, highlighting and language services on native CScript PSI.
class CScriptFileType : LanguageFileType(CScriptLanguage.INSTANCE) {
    override fun getName(): @NonNls String {
        return "CScript"
    }

    override fun getDescription(): @NlsContexts.Label String {
        return "CScript file"
    }

    override fun getDefaultExtension(): @NlsSafe String {
        return "as"
    }

    override fun getIcon(): Icon {
        return AllIcons.FileTypes.AS
    }

    companion object {
        val INSTANCE: CScriptFileType = CScriptFileType()
    }
}
