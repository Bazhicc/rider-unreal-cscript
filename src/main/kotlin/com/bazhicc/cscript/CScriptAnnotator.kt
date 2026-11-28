package com.bazhicc.cscript

import com.bazhicc.cscript.psi.CScriptArgList
import com.bazhicc.cscript.psi.CScriptClassDecl
import com.bazhicc.cscript.psi.CScriptConstructorDecl
import com.bazhicc.cscript.psi.CScriptEnumDecl
import com.bazhicc.cscript.psi.CScriptFunctionDecl
import com.bazhicc.cscript.psi.CScriptParameterDecl
import com.bazhicc.cscript.psi.CScriptPostfixExpr
import com.bazhicc.cscript.psi.CScriptScopeRef
import com.bazhicc.cscript.psi.CScriptStructDecl
import com.bazhicc.cscript.psi.CScriptTypeArgument
import com.bazhicc.cscript.psi.CScriptTypeRef
import com.bazhicc.cscript.psi.CScriptVariableAccessExpr
import com.bazhicc.cscript.psi.CScriptVariableDecl
import com.bazhicc.cscript.psi.CScriptEnumVariant
import com.bazhicc.cscript.psi.CScriptForeachStatement
import com.bazhicc.cscript.psi.CScriptInterfaceDecl
import com.bazhicc.cscript.psi.CScriptNamespaceDecl
import com.bazhicc.cscript.psi.CScriptUClassDecl
import com.bazhicc.cscript.psi.CScriptUFunctionDecl
import com.bazhicc.cscript.psi.CScriptUPropertyDecl
import com.bazhicc.cscript.psi.CScriptUStructDecl
import com.bazhicc.cscript.psi.CScriptUEnumDecl
import com.bazhicc.cscript.psi.CScriptUInterfaceDecl
import com.bazhicc.cscript.psi.CScriptTypedefDecl
import com.bazhicc.cscript.psi.CScriptAssetDecl
import com.bazhicc.cscript.psi.CScriptArgument
import com.bazhicc.cscript.psi.CScriptDelegateDecl
import com.bazhicc.cscript.psi.CScriptEventDecl
import com.intellij.lang.annotation.AnnotationHolder
import com.intellij.lang.annotation.Annotator
import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.openapi.editor.colors.TextAttributesKey
import com.intellij.psi.PsiElement
import com.intellij.psi.TokenType
import com.intellij.psi.PsiRecursiveElementWalkingVisitor
import com.intellij.psi.util.PsiTreeUtil

class CScriptAnnotator : Annotator {
    override fun annotate(element: PsiElement, holder: AnnotationHolder) {
        // Metadata values have their own syntax; do not recolor their identifiers
        // as ordinary variable accesses on a later annotator visit.
        if (generateSequence(element.parent) { it.parent }.any { isMetadata(it) }) return
        when (element) {
            is CScriptFunctionDecl       -> annotateFunctionDecl(element, holder)
            is CScriptConstructorDecl    -> highlight(element.identifier, holder, CScriptSyntaxHighlighter.MEMBER_FUNCTION_KEY)
            is CScriptClassDecl          -> annotateNamedDecl(element, holder)
            is CScriptStructDecl         -> annotateNamedDecl(element, holder)
            is CScriptEnumDecl           -> annotateNamedDecl(element, holder)
            is CScriptInterfaceDecl      -> annotateNamedDecl(element, holder)
            is CScriptTypedefDecl        -> annotateNamedDecl(element, holder)
            is CScriptAssetDecl          -> highlight(element.identifier, holder, CScriptSyntaxHighlighter.GLOBAL_VARIABLE_KEY)
            is CScriptArgument           -> element.identifier?.let { highlight(it, holder, CScriptSyntaxHighlighter.PARAMETER_KEY) }
            is CScriptEnumVariant        -> highlight(element.identifier, holder, CScriptSyntaxHighlighter.ENUM_CONSTANT_KEY)
            is CScriptForeachStatement   -> highlight(element.identifier, holder, CScriptSyntaxHighlighter.LOCAL_VARIABLE_KEY)
            is CScriptNamespaceDecl      -> element.node.getChildren(null)
                .takeWhile { it.elementType != CScriptTypes.LBRACE }
                .filter { it.elementType == CScriptTypes.IDENTIFIER }
                .forEach { highlight(it.psi, holder, CScriptSyntaxHighlighter.NAMESPACE_KEY) }
            is CScriptUClassDecl, is CScriptUFunctionDecl, is CScriptUPropertyDecl,
            is CScriptUStructDecl, is CScriptUEnumDecl, is CScriptUInterfaceDecl -> annotateMetadata(element, holder)
            is CScriptParameterDecl      -> element.identifier?.let { highlight(it, holder, CScriptSyntaxHighlighter.PARAMETER_KEY) }
            is CScriptVariableDecl       -> annotateVariableDecl(element, holder)
            is CScriptTypeRef            -> annotateTypeRef(element, holder)
            is CScriptScopeRef           -> annotateScopeRef(element, holder)
            is CScriptVariableAccessExpr -> annotateVariableAccessExpr(element, holder)
            is CScriptPostfixExpr        -> annotatePostfixExpr(element, holder)
        }
    }

    private fun isMetadata(element: PsiElement) = element is CScriptUClassDecl ||
        element is CScriptUFunctionDecl || element is CScriptUPropertyDecl ||
        element is CScriptUStructDecl || element is CScriptUEnumDecl || element is CScriptUInterfaceDecl

    private fun highlight(element: PsiElement, holder: AnnotationHolder, key: TextAttributesKey) {
        holder.newSilentAnnotation(HighlightSeverity.INFORMATION)
            .range(element.textRange)
            .textAttributes(key)
            .create()
    }

    private fun annotateFunctionDecl(decl: CScriptFunctionDecl, holder: AnnotationHolder) {
        val key = if (decl.parent is CScriptDelegateDecl || decl.parent is CScriptEventDecl)
            CScriptCppColors.TYPEDEF
        else if (CScriptHighlightingSymbols.isMemberDeclaration(decl)) CScriptSyntaxHighlighter.MEMBER_FUNCTION_KEY
        else CScriptSyntaxHighlighter.FUNCTION_DECLARATION_KEY
        highlight(decl.identifier, holder, key)
    }

    // ClassDecl / StructDecl: highlight the class/struct name token
    private fun annotateNamedDecl(element: PsiElement, holder: AnnotationHolder) {
        val nameNode = element.node.findChildByType(CScriptTypes.IDENTIFIER) ?: return
        highlight(nameNode.psi, holder, CScriptHighlightingSymbols.declarationTypeKey(element))
    }

    private fun annotateVariableDecl(decl: CScriptVariableDecl, holder: AnnotationHolder) {
        val key = CScriptHighlightingSymbols.variableKey(decl)
        CScriptHighlightingSymbols.variableNames(decl).forEach { highlight(it, holder, key) }
        for (child in decl.node.getChildren(null).dropWhile { it.elementType != CScriptTypes.LBRACE }) {
            if (child.elementType == CScriptTypes.IDENTIFIER && child.text in setOf("get", "set"))
                highlight(child.psi, holder, CScriptSyntaxHighlighter.TOKEN_KEYS.getValue(CScriptTypes.PROPERTY_KW).single())
        }
    }

    private fun annotateMetadata(element: PsiElement, holder: AnnotationHolder) {
        element.accept(object : PsiRecursiveElementWalkingVisitor() {
            override fun visitElement(element: PsiElement) {
                if (element.node.elementType == CScriptTypes.IDENTIFIER)
                    highlight(element, holder, CScriptSyntaxHighlighter.METADATA_SPECIFIER_KEY)
                super.visitElement(element)
            }
        })
    }

    private fun annotateTypeRef(typeRef: CScriptTypeRef, holder: AnnotationHolder) {
        // DataType is a private rule — its content is inlined as flat ASTNode children of TypeRef.
        // Must use node.getChildren() to see leaf tokens; .children only returns composite PSI nodes
        // and would miss the IDENTIFIER leaf entirely.
        // Walk past any leading CONST token and ScopeRef composite, then check the DataType slot.
        for (child in typeRef.node.getChildren(null)) {
            val type = child.elementType
            if (type == CScriptTypes.CONST || type == TokenType.WHITE_SPACE) continue
            if (child.psi is CScriptScopeRef) continue
            if (type == CScriptTypes.IDENTIFIER) {
                val key = CScriptHighlightingSymbols.forSession(holder.currentAnnotationSession).keyFor(typeRef)
                    ?: typeKeyFor(child.text)
                highlight(child.psi, holder, key)
            }
            // PrimitiveType keyword, '?', 'auto', or TypeArgument — stop either way
            break
        }
    }

    private fun typeKeyFor(name: String): TextAttributesKey =
        if (CScriptPsiUtil.isUnrealEnumName(name)) CScriptCppColors.ENUM
        else if (name.length > 1 && name[0] == 'F' && name[1].isUpperCase()) CScriptCppColors.STRUCT
        else CScriptSyntaxHighlighter.TYPE_REF_KEY

    private fun annotateScopeRef(scopeRef: CScriptScopeRef, holder: AnnotationHolder) {
        for (child in scopeRef.node.getChildren(null)) {
            if (child.elementType == CScriptTypes.IDENTIFIER) {
                val key = if (CScriptPsiUtil.isUnrealTypeName(child.text)) typeKeyFor(child.text)
                    else CScriptSyntaxHighlighter.NAMESPACE_KEY
                highlight(child.psi, holder, key)
            }
        }
    }

    private fun annotateVariableAccessExpr(expr: CScriptVariableAccessExpr, holder: AnnotationHolder) {
        if (expr.identifier.text in setOf("this", "Super", "Cast")) return // lexical keyword color
        val parent = expr.parent
        val resolved = CScriptHighlightingSymbols.forSession(holder.currentAnnotationSession).keyFor(expr)
        val key = if (resolved != null) resolved
        else if (parent is CScriptPostfixExpr && CScriptPsiUtil.isCallPosition(expr)) {
            CScriptSyntaxHighlighter.FUNCTION_CALL_KEY
        } else {
            val name = expr.identifier.text
            val typeKey = typeKeyFor(name)
            if (CScriptPsiUtil.isUnrealTypeName(name)) typeKey
            else CScriptSyntaxHighlighter.LOCAL_VARIABLE_KEY
        }
        highlight(expr.identifier, holder, key)
    }

    // PostfixExpr: annotate DOT+IDENTIFIER pairs as field access or method calls,
    // and COLONCOLON+IDENTIFIER pairs as namespace/scope references.
    private fun annotatePostfixExpr(expr: CScriptPostfixExpr, holder: AnnotationHolder) {
        val children = expr.node.getChildren(null)
        val precedingMembers = ArrayList<String>()
        var i = 0
        while (i < children.size) {
            val child = children[i]
            when (child.elementType) {
                CScriptTypes.DOT -> {
                    // Peek at the next non-whitespace sibling: should be IDENTIFIER
                    var j = i + 1
                    while (j < children.size && children[j].elementType == TokenType.WHITE_SPACE) j++
                    if (j >= children.size || children[j].elementType != CScriptTypes.IDENTIFIER) {
                        i = j
                        continue
                    }
                    val ident = children[j]
                    // Determine if followed by a call suffix (TypeArgument or ArgList)
                    var k = j + 1
                    while (k < children.size && children[k].elementType == TokenType.WHITE_SPACE) k++
                    val afterIdent = if (k < children.size) children[k] else null
                    val isCall = afterIdent?.psi is CScriptTypeArgument
                              || afterIdent?.psi is CScriptArgList
                    highlight(
                        ident.psi,
                        holder,
                        if (isCall) CScriptSyntaxHighlighter.MEMBER_FUNCTION_KEY
                        else PsiTreeUtil.findChildOfType(expr, CScriptVariableAccessExpr::class.java)?.let {
                            CScriptHighlightingSymbols.forSession(holder.currentAnnotationSession).memberFieldKey(it, precedingMembers)
                        } ?: CScriptSyntaxHighlighter.INSTANCE_FIELD_KEY
                    )
                    precedingMembers.add(ident.text)
                    i = j + 1
                    continue
                }
                CScriptTypes.COLONCOLON -> {
                    // ScopeSuffix: ::IDENTIFIER — highlight as a type/namespace reference
                    var j = i + 1
                    while (j < children.size && children[j].elementType == TokenType.WHITE_SPACE) j++
                    if (j < children.size && children[j].elementType == CScriptTypes.IDENTIFIER) {
                        highlight(children[j].psi, holder, CScriptSyntaxHighlighter.TYPE_REF_KEY)
                        i = j + 1
                        continue
                    }
                }
            }
            i++
        }
    }
}
