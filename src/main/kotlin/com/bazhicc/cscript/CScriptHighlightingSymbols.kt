package com.bazhicc.cscript

import com.bazhicc.cscript.psi.*
import com.intellij.lang.annotation.AnnotationSession
import com.intellij.openapi.editor.colors.TextAttributesKey
import com.intellij.openapi.util.Key
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.psi.PsiRecursiveElementWalkingVisitor
import com.intellij.psi.util.PsiTreeUtil

/** File-local fallback only: highlighting must never trigger project/C++ navigation scans.
 * Build once per annotation pass so every reference does not rescan the file.
 */
internal class CScriptHighlightingSymbols private constructor(file: PsiFile) {
    private data class Binding(val identifier: PsiElement, val key: TextAttributesKey, val ordered: Boolean)
    private val scopes = HashMap<PsiElement, MutableMap<String, MutableList<Binding>>>()
    private val qualified = HashMap<String, MutableList<Binding>>()

    init {
        file.accept(object : PsiRecursiveElementWalkingVisitor() {
            override fun visitElement(element: PsiElement) {
                when (element) {
                    is CScriptVariableDecl -> {
                        val key = variableKey(element)
                        for (identifier in variableNames(element)) add(element, identifier, key, key == CScriptSyntaxHighlighter.LOCAL_VARIABLE_KEY)
                    }
                    is CScriptParameterDecl -> element.identifier?.let { add(element, it, CScriptSyntaxHighlighter.PARAMETER_KEY) }
                    is CScriptForeachStatement -> add(element, element.identifier, CScriptSyntaxHighlighter.LOCAL_VARIABLE_KEY, true, element)
                    is CScriptEnumVariant -> add(element, element.identifier, CScriptSyntaxHighlighter.ENUM_CONSTANT_KEY)
                    is CScriptAssetDecl -> add(element, element.identifier, CScriptSyntaxHighlighter.GLOBAL_VARIABLE_KEY)
                    is CScriptFunctionDecl -> if (element.parent !is CScriptDelegateDecl && element.parent !is CScriptEventDecl) {
                        add(element, element.identifier, if (isMemberDeclaration(element))
                            CScriptCppColors.METHOD else CScriptCppColors.FUNCTION)
                    }
                    is CScriptClassDecl, is CScriptStructDecl, is CScriptEnumDecl,
                    is CScriptInterfaceDecl, is CScriptTypedefDecl,
                    is CScriptDelegateDecl, is CScriptEventDecl -> element.nameIdentifier?.let {
                        add(element, it, declarationTypeKey(element))
                    }
                }
                super.visitElement(element)
            }
        })
    }

    private fun add(declaration: PsiElement, identifier: PsiElement, key: TextAttributesKey,
                    ordered: Boolean = false, owner: PsiElement = scopeOf(declaration)) {
        val binding = Binding(identifier, key, ordered)
        scopes.getOrPut(owner) { HashMap() }.getOrPut(identifier.text) { ArrayList() }.add(binding)
        if (owner is PsiFile || owner is CScriptNamespaceDecl || owner is CScriptEnumDecl) {
            qualified.getOrPut(qualifiedName(owner, identifier.text)) { ArrayList() }.add(binding)
        }
    }

    fun keyFor(expr: CScriptVariableAccessExpr): TextAttributesKey? = bindingFor(expr, expr.identifier.text, expr.scopeRef)?.key

    fun memberFieldKey(receiver: CScriptVariableAccessExpr, precedingMembers: List<String>): TextAttributesKey {
        val declaration = bindingFor(receiver, receiver.identifier.text, receiver.scopeRef)?.identifier?.parent
        fun declaredType(declaration: PsiElement?): CScriptTypeRef? = when (declaration) {
            is CScriptVariableDecl -> declaration.typeRef
            is CScriptParameterDecl -> declaration.typeRef
            is CScriptFunctionDecl -> declaration.typeRef
            else -> null
        }
        fun typeDeclaration(type: CScriptTypeRef?): PsiElement? = type?.identifier?.let {
            bindingFor(type, it.text, type.scopeRef)?.identifier?.parent
        }
        var type = declaredType(declaration)
        var owner = if (receiver.identifier.text == "this") generateSequence(receiver.parent) { it.parent }
            .firstOrNull { it is CScriptClassDecl || it is CScriptStructDecl } else typeDeclaration(type)
        for (name in precedingMembers) {
            val member = scopes[owner]?.get(name)?.lastOrNull()?.identifier?.parent
            type = declaredType(member)
            owner = typeDeclaration(type)
        }
        val isStruct = owner is CScriptStructDecl || type?.let { keyFor(it) == CScriptCppColors.STRUCT } == true
        return if (isStruct) CScriptCppColors.STRUCT_FIELD else CScriptCppColors.FIELD
    }

    fun keyFor(type: CScriptTypeRef): TextAttributesKey? = type.identifier?.let {
        bindingFor(type, it.text, type.scopeRef)?.key?.takeIf { key -> key in setOf(
            CScriptCppColors.CLASS, CScriptCppColors.STRUCT, CScriptCppColors.ENUM, CScriptCppColors.TYPEDEF) }
    }

    private fun bindingFor(expr: PsiElement, name: String, scopeRef: CScriptScopeRef?): Binding? {
        val qualifier = scopeRef?.text?.replace(Regex("\\s+"), "")
        if (qualifier != null) {
            val suffix = qualifier.removeSuffix("::").removePrefix("::")
            if (qualifier.startsWith("::")) return qualified[(if (suffix.isEmpty()) "" else "$suffix::") + name]?.singleOrNull()
            // Try the enclosing namespace before the absolute name (relative qualification).
            for (scope in generateSequence(expr.parent) { it.parent }) {
                if (scope is CScriptNamespaceDecl || scope is PsiFile) {
                    val prefix = qualifiedName(scope, "")
                    qualified["$prefix$suffix::$name"]?.singleOrNull()?.let { return it }
                }
            }
            return null
        }
        for (scope in generateSequence(expr.parent) { it.parent }) {
            val bindings = scopes[scope]?.get(name)
                ?: (if (scope is CScriptNamespaceDecl) qualified[qualifiedName(scope, name)] else null)
                ?: continue
            // A foreach variable is visible in the body, not in its collection expression.
            if (scope is CScriptForeachStatement && !PsiTreeUtil.isAncestor(scope.statement, expr, false)) continue
            val binding = bindings.lastOrNull { !it.ordered || it.identifier.textOffset < expr.textOffset }
            if (binding != null) return binding
        }
        return null
    }

    private fun qualifiedName(scope: PsiElement, name: String): String {
        val prefix = generateSequence(scope) { it.parent }
            .filter { it is CScriptNamespaceDecl || it is CScriptEnumDecl }
            .mapNotNull { (it as CScriptNamedElement).name }.toList().asReversed().joinToString("::")
        return if (prefix.isEmpty()) name else "$prefix::$name"
    }

    companion object {
        fun declarationTypeKey(element: PsiElement): TextAttributesKey = when (element) {
            is CScriptStructDecl -> CScriptCppColors.STRUCT
            is CScriptEnumDecl -> CScriptCppColors.ENUM
            is CScriptTypedefDecl, is CScriptDelegateDecl, is CScriptEventDecl -> CScriptCppColors.TYPEDEF
            else -> CScriptCppColors.CLASS
        }

        fun isMemberDeclaration(element: PsiElement) = scopeOf(element).let {
            it is CScriptClassDecl || it is CScriptStructDecl || it is CScriptInterfaceDecl
        }
        private val SESSION_KEY = Key.create<CScriptHighlightingSymbols>("cscript.highlighting.symbols")

        fun forSession(session: AnnotationSession): CScriptHighlightingSymbols =
            session.getUserData(SESSION_KEY) ?: CScriptHighlightingSymbols(session.file).also {
                session.putUserData(SESSION_KEY, it)
            }

        fun variableNames(decl: CScriptVariableDecl): List<PsiElement> =
            decl.node.getChildren(null).dropWhile { it.psi !is CScriptTypeRef }.drop(1)
                .takeWhile { it.elementType != CScriptTypes.LBRACE } // inline property get/set are not variable names
                .filter { it.elementType == CScriptTypes.IDENTIFIER }.map { it.psi }

        fun variableKey(decl: CScriptVariableDecl): TextAttributesKey = when (scopeOf(decl)) {
            is CScriptStructDecl -> CScriptCppColors.STRUCT_FIELD
            is CScriptClassDecl, is CScriptInterfaceDecl -> CScriptSyntaxHighlighter.INSTANCE_FIELD_KEY
            is CScriptNamespaceDecl, is PsiFile -> CScriptSyntaxHighlighter.GLOBAL_VARIABLE_KEY
            else -> CScriptSyntaxHighlighter.LOCAL_VARIABLE_KEY
        }

        private fun scopeOf(declaration: PsiElement): PsiElement = generateSequence(declaration.parent) { it.parent }
            .first { it is CScriptCompoundStatement || it is CScriptFunctionDecl ||
                it is CScriptConstructorDecl || it is CScriptForStatement || it is CScriptForeachStatement ||
                it is CScriptClassDecl || it is CScriptStructDecl || it is CScriptInterfaceDecl ||
                it is CScriptNamespaceDecl || it is CScriptEnumDecl || it is PsiFile }
    }
}
