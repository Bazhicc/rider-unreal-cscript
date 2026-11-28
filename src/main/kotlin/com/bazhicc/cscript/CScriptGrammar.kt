package com.bazhicc.cscript

import com.bazhicc.cscript.psi.CScriptArgList
import com.bazhicc.cscript.psi.CScriptClassDecl
import com.bazhicc.cscript.psi.CScriptCompoundStatement
import com.bazhicc.cscript.psi.CScriptConstructorDecl
import com.bazhicc.cscript.psi.CScriptDelegateDecl
import com.bazhicc.cscript.psi.CScriptEventDecl
import com.bazhicc.cscript.psi.CScriptFunctionDecl
import com.bazhicc.cscript.psi.CScriptInterfaceDecl
import com.bazhicc.cscript.psi.CScriptMixinDecl
import com.bazhicc.cscript.psi.CScriptNamespaceDecl
import com.bazhicc.cscript.psi.CScriptPostfixExpr
import com.bazhicc.cscript.psi.CScriptScopeRef
import com.bazhicc.cscript.psi.CScriptStructDecl
import com.bazhicc.cscript.psi.CScriptTypeArgument
import com.bazhicc.cscript.psi.CScriptTypeRef
import com.bazhicc.cscript.psi.CScriptVariableAccessExpr
import com.bazhicc.cscript.psi.CScriptVariableDecl
import com.intellij.extapi.psi.ASTWrapperPsiElement
import com.intellij.extapi.psi.PsiFileBase
import com.intellij.lang.ASTNode
import com.intellij.lang.ParserDefinition
import com.intellij.lang.PsiParser
import com.intellij.lexer.FlexAdapter
import com.intellij.lexer.Lexer
import com.intellij.openapi.fileTypes.FileType
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.TextRange
import com.intellij.openapi.progress.ProgressManager
import com.intellij.openapi.project.DumbService
import com.intellij.psi.*
import com.intellij.psi.search.FileTypeIndex
import com.intellij.psi.search.GlobalSearchScope
import com.intellij.psi.search.SearchScope
import com.intellij.psi.tree.IElementType
import com.intellij.psi.tree.IFileElementType
import com.intellij.psi.tree.TokenSet


class CScriptTokenType(debugName: String) : IElementType(debugName, CScriptLanguage.INSTANCE) {
    override fun toString(): String = "CScriptTokenType." + super.toString()
}

class CScriptElementType(debugName: String) : IElementType(debugName, CScriptLanguage.INSTANCE)

class CScriptLexerAdapter : FlexAdapter(CScriptLexer())

class CScriptFile(viewProvider: FileViewProvider) : PsiFileBase(viewProvider, CScriptLanguage.INSTANCE) {
    override fun getFileType(): FileType = CScriptFileType.INSTANCE
    override fun toString(): String = "CScript File"
}

interface CScriptTokenSets {
    companion object {
        val IDENTIFIERS: TokenSet = TokenSet.create(CScriptTypes.IDENTIFIER)
        val COMMENTS: TokenSet = TokenSet.create(CScriptTypes.COMMENT)
    }
}

internal class CScriptParserDefinition : ParserDefinition {
    override fun createLexer(project: Project?): Lexer = CScriptLexerAdapter()
    override fun getCommentTokens(): TokenSet = CScriptTokenSets.COMMENTS
    override fun getStringLiteralElements(): TokenSet = TokenSet.create(CScriptTypes.STRING_LITERAL,
        CScriptTypes.FSTRING_TEXT, CScriptTypes.FSTRING_FORMAT_TEXT)
    override fun createParser(project: Project?): PsiParser = CScriptParser()
    override fun getFileNodeType(): IFileElementType = FILE
    override fun createFile(viewProvider: FileViewProvider): PsiFile = CScriptFile(viewProvider)
    public override fun createElement(node: ASTNode?): PsiElement = CScriptTypes.Factory.createElement(node)

    companion object {
        val FILE: IFileElementType = IFileElementType(CScriptLanguage.INSTANCE)
    }
}

// ─── Named element infrastructure ────────────────────────────────────────────

interface CScriptNamedElement : PsiNameIdentifierOwner

abstract class CScriptNamedElementImpl(node: ASTNode) : ASTWrapperPsiElement(node), CScriptNamedElement {
    override fun getNameIdentifier(): PsiElement? =
        node.findChildByType(CScriptTypes.IDENTIFIER)?.psi
            ?: (node.findChildByType(CScriptTypes.FUNCTION_DECL)?.psi as? CScriptNamedElement)?.nameIdentifier

    override fun getName(): String? {
        if (this is CScriptNamespaceDecl) return CScriptPsiImplUtil.getName(this)
        val text = nameIdentifier?.text ?: return null
        if (this !is CScriptFunctionDecl || !text.startsWith("operator")) return text
        val suffix = text.removePrefix("operator").filterNot(Char::isWhitespace)
        return "operator" + (if (suffix.firstOrNull()?.isLetter() == true) " " else "") + suffix
    }

    override fun setName(newName: String): PsiElement {
        val nameId = nameIdentifier ?: return this
        val newId = CScriptElementFactory.createIdentifier(project, newName)
        nameId.replace(newId)
        return this
    }

    override fun getTextOffset(): Int = nameIdentifier?.textOffset ?: super.getTextOffset()

    override fun getUseScope(): SearchScope =
        GlobalSearchScope.getScopeRestrictedByFileTypes(
            GlobalSearchScope.projectScope(project),
            CScriptFileType.INSTANCE
        )
}

// ─── Element factory ─────────────────────────────────────────────────────────

object CScriptElementFactory {
    /** Creates a fresh IDENTIFIER leaf with the given [name]. */
    fun createIdentifier(project: Project, name: String): PsiElement {
        val file = createFile(project, "int $name;")
        return file.firstChild          // VariableDecl
            .node.getChildren(null)
            .first { it.elementType == CScriptTypes.IDENTIFIER }
            .psi
    }

    private fun createFile(project: Project, text: String): CScriptFile =
        PsiFileFactory.getInstance(project)
            .createFileFromText("dummy.as", CScriptFileType.INSTANCE, text)
            as CScriptFile
}

// ─── PsiImplUtil helpers (for rules that can't use the base class directly) ───

object CScriptPsiImplUtil {

    @JvmStatic
    fun getName(element: CScriptVariableAccessExpr): String? =
        element.node.findChildByType(CScriptTypes.IDENTIFIER)?.text

    // EventDecl / DelegateDecl / MixinDecl — delegate to the inner FunctionDecl

    @JvmStatic fun getName(element: CScriptEventDecl): String? = element.functionDecl.name
    @JvmStatic fun getNameIdentifier(element: CScriptEventDecl): PsiElement? = element.functionDecl.nameIdentifier

    @JvmStatic fun getName(element: CScriptDelegateDecl): String? = element.functionDecl.name
    @JvmStatic fun getNameIdentifier(element: CScriptDelegateDecl): PsiElement? = element.functionDecl.nameIdentifier

    @JvmStatic fun getName(element: CScriptMixinDecl): String? = element.functionDecl.name
    @JvmStatic fun getNameIdentifier(element: CScriptMixinDecl): PsiElement? = element.functionDecl.nameIdentifier

    // NamespaceDecl — NamespacePath is a private rule; its IDENTIFIER/COLONCOLON tokens
    // are flat children of NamespaceDecl between NAMESPACE_KW and LBRACE.

    @JvmStatic
    fun getName(element: CScriptNamespaceDecl): String? {
        val sb = StringBuilder()
        for (child in element.node.getChildren(null)) {
            when (child.elementType) {
                CScriptTypes.IDENTIFIER -> sb.append(child.text)
                CScriptTypes.COLONCOLON -> sb.append("::")
                CScriptTypes.LBRACE    -> break
            }
        }
        return if (sb.isEmpty()) null else sb.toString()
    }

    @JvmStatic
    fun getNameIdentifier(element: CScriptNamespaceDecl): PsiElement? =
        element.node.getChildren(null)
            .firstOrNull { it.elementType == CScriptTypes.IDENTIFIER }
            ?.psi
}

// ─── Reference ───────────────────────────────────────────────────────────────



internal class CScriptReference(
    element: PsiElement,
    textRange: TextRange,
    private val name: String,
) : PsiPolyVariantReferenceBase<PsiElement>(element, textRange) {

    override fun multiResolve(incompleteCode: Boolean): Array<ResolveResult> {
        // Local/field resolution first — innermost scope wins, no project scan needed
        val local = if (myElement.node.findChildByType(CScriptTypes.SCOPE_REF) == null) resolveLocally() else emptyList()
        if (local.isNotEmpty()) return local.toTypedArray()

        val project = myElement.project

        // CScript-wide global scan
        val results = mutableListOf<ResolveResult>()
        collectMatchingDeclarations(myElement.containingFile, results)
        if (results.isNotEmpty()) return results.toTypedArray()
        if (DumbService.isDumb(project)) return emptyArray()
        val scope = GlobalSearchScope.projectScope(project)
        val allFiles = FileTypeIndex.getFiles(CScriptFileType.INSTANCE, scope)
        for (vFile in allFiles) {
            ProgressManager.checkCanceled()
            if (vFile == myElement.containingFile.virtualFile) continue
            val psiFile = PsiManager.getInstance(project).findFile(vFile) ?: continue
            collectMatchingDeclarations(psiFile, results)
        }
        if (results.isNotEmpty()) return results.toTypedArray()

        // Fall back to C++ header search (only if enabled in settings)
        val settings = CScriptSettings.getInstance()
        if (settings.cppHeaderResolutionEnabled) {
            val kind = cppSearchKind()
            if (kind != CppSearchKind.NONE) return CScriptCppNavigation.resolveDeclarations(project, name, kind)
                .map { PsiElementResolveResult(it) }.toTypedArray()
        }
        return emptyArray()
    }

    private fun collectMatchingDeclarations(file: PsiFile, results: MutableList<ResolveResult>) {
        val candidates = mutableListOf<ResolveResult>()
        collectDeclarations(file, name, candidates)
        val scopeRef = myElement.node.findChildByType(CScriptTypes.SCOPE_REF)?.text
            ?.replace(Regex("\\s+"), "")?.removeSuffix("::")
        if (scopeRef == null) {
            results.addAll(candidates)
            return
        }
        results.addAll(candidates.filter { result ->
            val containers = generateSequence(result.element?.parent) { it.parent }
                .filter { it is CScriptNamespaceDecl || it is CScriptClassDecl || it is CScriptStructDecl || it is CScriptInterfaceDecl }
                .mapNotNull { (it as? CScriptNamedElement)?.name }.toList().asReversed().joinToString("::")
            val expected = scopeRef.removePrefix("::")
            containers == expected || (!scopeRef.startsWith("::") && containers.endsWith("::$expected"))
        })
    }

    private fun cppSearchKind(): CppSearchKind = when (myElement) {
        is CScriptTypeRef -> {
            if (CScriptPsiUtil.isUnrealEnumName(name)) CppSearchKind.ENUM
            else if (CScriptPsiUtil.isUnrealTypeName(name)) CppSearchKind.CLASS
            else CppSearchKind.NONE
        }
        is CScriptVariableAccessExpr -> {
            if (CScriptPsiUtil.isCallPosition(myElement as CScriptVariableAccessExpr)) CppSearchKind.FUNCTION
            else if (CScriptPsiUtil.isUnrealEnumName(name)) CppSearchKind.ENUM
            else if (CScriptPsiUtil.isUnrealTypeName(name)) CppSearchKind.CLASS
            else CppSearchKind.NONE
        }
        else -> CppSearchKind.NONE
    }

    private fun resolveLocally(): List<ResolveResult> {
        val results = mutableListOf<ResolveResult>()
        val refOffset = myElement.textOffset
        var node: PsiElement? = myElement.parent
        while (node != null && node !is PsiFile) {
            when (node) {
                is CScriptCompoundStatement -> {
                    // Only locals declared textually before the reference are visible
                    node.variableDeclList
                        .filter { it.name == name && it.textOffset < refOffset }
                        .forEach { results.add(PsiElementResolveResult(it)) }
                }
                is CScriptFunctionDecl -> {
                    node.parameterList.parameterDeclList
                        .filter { it.name == name }
                        .forEach { results.add(PsiElementResolveResult(it)) }
                }
                is CScriptConstructorDecl -> {
                    node.parameterList.parameterDeclList
                        .filter { it.name == name }
                        .forEach { results.add(PsiElementResolveResult(it)) }
                }
                is CScriptClassDecl -> {
                    node.variableDeclList
                        .filter { it.name == name }
                        .forEach { results.add(PsiElementResolveResult(it)) }
                }
                is CScriptStructDecl -> {
                    node.variableDeclList
                        .filter { it.name == name }
                        .forEach { results.add(PsiElementResolveResult(it)) }
                }
                is CScriptInterfaceDecl -> {
                    node.variableDeclList
                        .filter { it.name == name }
                        .forEach { results.add(PsiElementResolveResult(it)) }
                }
            }
            if (results.isNotEmpty()) return results
            node = node.parent
        }
        return results
    }

    override fun getVariants(): Array<Any> = emptyArray()

    override fun handleElementRename(newName: String): PsiElement {
        val nameLeaf = myElement.node.findChildByType(CScriptTypes.IDENTIFIER)?.psi
            ?: return myElement
        val newId = CScriptElementFactory.createIdentifier(myElement.project, newName)
        nameLeaf.replace(newId)
        return myElement
    }

    companion object {
        fun collectDeclarations(scope: PsiElement, name: String, results: MutableList<ResolveResult>) {
            for (child in scope.children) {
                if (child is CScriptNamedElement && child.name == name) {
                    results.add(PsiElementResolveResult(child))
                }
                // Recurse into containers
                if (child is CScriptNamespaceDecl ||
                    child is CScriptClassDecl ||
                    child is CScriptStructDecl ||
                    child is CScriptInterfaceDecl) {
                    collectDeclarations(child, name, results)
                }
            }
        }
    }
}

// ─── Reference mixins ────────────────────────────────────────────────────────

abstract class CScriptVariableAccessExprMixin(node: ASTNode)
    : ASTWrapperPsiElement(node), CScriptVariableAccessExpr {

    override fun getReference(): PsiReference? {
        val identNode = node.findChildByType(CScriptTypes.IDENTIFIER) ?: return null
        val name = identNode.text
        val range = TextRange.from(identNode.startOffsetInParent, identNode.textLength)
        return CScriptReference(this, range, name)
    }
}

abstract class CScriptTypeRefMixin(node: ASTNode)
    : ASTWrapperPsiElement(node), CScriptTypeRef {

    override fun getReference(): PsiReference? {
        // Walk past CONST token and ScopeRef child to reach the DataType IDENTIFIER
        val identNode = node.getChildren(null).firstOrNull { child ->
            child.elementType != CScriptTypes.CONST &&
            child.elementType != TokenType.WHITE_SPACE &&
            child.psi !is CScriptScopeRef &&
            child.elementType == CScriptTypes.IDENTIFIER
        } ?: return null
        val name = identNode.text
        val range = TextRange.from(identNode.startOffsetInParent, identNode.textLength)
        return CScriptReference(this, range, name)
    }
}

// ─── PSI Utilities ────────────────────────────────────────────────────────────

object CScriptPsiUtil {

    /** Returns true if [name] matches the Unreal Engine type naming convention
     *  (one of U/A/F/E/T followed by an uppercase letter). */
    fun isUnrealTypeName(name: String): Boolean =
        name.length >= 2 && name[1].isUpperCase() && name[0] in "UAFETI"

    /** Returns true if [name] matches the Unreal Engine enum naming convention (E + uppercase). */
    fun isUnrealEnumName(name: String): Boolean =
        name.length >= 2 && name[0] == 'E' && name[1].isUpperCase()

    /** Returns true if [expr] is in function-call position, i.e. the immediately
     *  following PostfixPart is a CallSuffix (ArgList or TypeArgument + ArgList). */
    fun isCallPosition(expr: CScriptVariableAccessExpr): Boolean {
        val postfix = expr.parent as? CScriptPostfixExpr ?: return false
        var seenPrimary = false
        for (child in postfix.node.getChildren(null)) {
            if (!seenPrimary) {
                if (child.psi === expr) seenPrimary = true
                continue
            }
            if (child.elementType == TokenType.WHITE_SPACE) continue
            if (child.psi is CScriptTypeArgument) return true
            if (child.psi is CScriptArgList) return true
            return false
        }
        return false
    }
}
