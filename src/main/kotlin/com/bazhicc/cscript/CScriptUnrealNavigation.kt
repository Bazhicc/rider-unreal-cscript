package com.bazhicc.cscript

import com.intellij.openapi.application.ApplicationManager
import com.intellij.platform.lsp.api.LspServer
import com.intellij.platform.lsp.api.LspServerState
import com.intellij.psi.PsiElement
import com.intellij.psi.NavigatablePsiElement
import com.intellij.psi.impl.FakePsiElement
import org.eclipse.lsp4j.ImplementationParams
import org.eclipse.lsp4j.TextDocumentPositionParams
import org.eclipse.lsp4j.jsonrpc.services.JsonRequest
import org.eclipse.lsp4j.services.LanguageServer
import java.util.concurrent.CompletableFuture

/** Resolve native ownership without asking UE to open an editor during Ctrl+hover. */
interface CScriptLanguageServer : LanguageServer {
    @JsonRequest("cscript/cppSymbol")
    fun cppSymbol(params: TextDocumentPositionParams): CompletableFuture<CScriptCppSymbol?>
    @JsonRequest("cscript/navigation")
    fun navigation(params: TextDocumentPositionParams): CompletableFuture<CScriptNavigationResponse?>
    @JsonRequest("cscript/nativeReferences")
    fun nativeReferences(params: CScriptNativeReferencesParams): CompletableFuture<List<CScriptNativeReference>?>
}

data class CScriptNavigationResponse(val definitions: List<org.eclipse.lsp4j.Location>, val symbol: CScriptCppSymbol?)
data class CScriptNativeReferencesParams(val names: List<String>, val cppName: String)
data class CScriptNativeReference(val location: org.eclipse.lsp4j.Location, val symbol: CScriptCppSymbol, val text: String)

data class CScriptCppSymbol(
    val typeName: String,
    val symbolName: String,
    val cppName: String,
    val kind: String,
    val canNavigateViaUnreal: Boolean,
    val alternatives: List<CScriptCppSymbol>? = null,
    val sourceOnly: Boolean = false,
    val receiver: CScriptNativeReceiver? = null,
    val parameterTypes: List<String>? = null,
)

/** Source-derived receiver operations whose return types are supplied by native binding signatures. */
data class CScriptNativeReceiver(val typeName: String, val steps: List<CScriptReceiverStep>)
data class CScriptReceiverStep(val kind: String, val name: String = "")

/** UE owns the binding-to-UFunction mapping and invokes its configured source-code accessor. */
internal class CScriptUnrealTarget(
    private val source: PsiElement,
    private val symbol: CScriptCppSymbol,
    private val open: () -> Unit,
) : FakePsiElement(), NavigatablePsiElement {
    override fun getParent(): PsiElement = source
    override fun getName(): String = "${symbol.typeName}::${symbol.symbolName}"
    override fun canNavigate() = source.isValid
    override fun canNavigateToSource() = canNavigate()
    override fun navigate(requestFocus: Boolean) = open()

    companion object {
        fun create(source: PsiElement, symbol: CScriptCppSymbol, server: LspServer,
                   params: TextDocumentPositionParams): CScriptUnrealTarget =
            CScriptUnrealTarget(source, symbol) {
                ApplicationManager.getApplication().executeOnPooledThread {
                    if (!source.project.isDisposed && server.state == LspServerState.Running) {
                        server.sendRequestSync(3000) {
                            it.textDocumentService.implementation(ImplementationParams(params.textDocument, params.position))
                        }
                    }
                }
            }
    }
}
